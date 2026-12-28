package com.umutk.pulse.extras.lucid.ui.components

import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.umutk.pulse.R
import com.umutk.pulse.extras.lucid.data.AlarmEntity
import com.umutk.pulse.extras.lucid.data.prefs.AlarmVibrationPolicy
import com.umutk.pulse.extras.lucid.data.prefs.AlarmVibrationPreset
import com.umutk.pulse.extras.lucid.data.prefs.SettingsDataStore
import com.umutk.pulse.extras.lucid.ui.localizedName
import com.umutk.pulse.extras.lucid.ui.components.SelectionChipShape
import com.umutk.pulse.extras.lucid.ui.components.selectedChipColors
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt
import com.umutk.pulse.extras.lucid.util.ls
import com.umutk.pulse.extras.lucid.util.lt
import com.umutk.pulse.extras.lucid.util.LucidLang

private data class RepeatDay(val calendarConstant: Int)

private val REPEAT_DAYS = listOf(
    RepeatDay(Calendar.SUNDAY),
    RepeatDay(Calendar.MONDAY),
    RepeatDay(Calendar.TUESDAY),
    RepeatDay(Calendar.WEDNESDAY),
    RepeatDay(Calendar.THURSDAY),
    RepeatDay(Calendar.FRIDAY),
    RepeatDay(Calendar.SATURDAY)
)

private fun getDayLetter(calendarConstant: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_WEEK, calendarConstant)
    }
    return SimpleDateFormat("EEEEE", LucidLang.locale()).format(cal.time)
}

private val SNOOZE_INTERVAL_OPTIONS = listOf(0, 5, 10, 15, 20, 30)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlarmEditSheet(
    initialAlarm: AlarmEntity?,
    availableGroups: List<String>,
    showVolumeSlider: Boolean,
    is24Hour: Boolean,
    settingsDataStore: SettingsDataStore,
    onDismiss: () -> Unit,
    onSave: (AlarmEntity) -> Unit,
    recentAlarm: AlarmEntity? = null
) {
    // a new alarm starts at the phone's current time, not at a fixed 08:00; when another alarm was made in the last five minutes, five minutes after that one
    val nowCal = remember {
        Calendar.getInstance().also { c ->
            if (initialAlarm == null && recentAlarm != null) {
                c.set(Calendar.HOUR_OF_DAY, recentAlarm.hour.coerceIn(0, 23)); c.set(Calendar.MINUTE, recentAlarm.minute.coerceIn(0, 59))
                c.add(Calendar.MINUTE, 5)
            }
        }
    }
    var hour by remember { mutableIntStateOf(initialAlarm?.hour ?: nowCal.get(Calendar.HOUR_OF_DAY)) }
    var minute by remember { mutableIntStateOf(initialAlarm?.minute ?: nowCal.get(Calendar.MINUTE)) }
    var label by remember { mutableStateOf(initialAlarm?.label ?: "") }
    var groupName by remember { mutableStateOf(initialAlarm?.groupName ?: AlarmEntity.DEFAULT_GROUP) }
    var selectedDays by remember { mutableStateOf(initialAlarm?.daysOfWeek ?: emptySet()) }
    var pickedDate by remember { mutableStateOf(initialAlarm?.onDate?.takeIf { it > 0L && (initialAlarm.daysOfWeek.isEmpty()) } ?: 0L) }
    var every by remember { mutableIntStateOf(initialAlarm?.everyMinutes ?: 0) }
    var until by remember { mutableIntStateOf(initialAlarm?.untilMinute?.takeIf { it >= 0 } ?: (23 * 60 + 30)) }
    var speak by remember { mutableStateOf(initialAlarm?.speakLabel ?: false) }
    var weekInterval by remember { mutableIntStateOf(initialAlarm?.weekInterval ?: 1) }
    var anchorWeekStartEpochDay by remember {
        val currentMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        mutableLongStateOf(
            if (initialAlarm != null && initialAlarm.anchorWeekStartEpochDay > 0L) {
                initialAlarm.anchorWeekStartEpochDay
            } else {
                currentMonday.toEpochDay()
            }
        )
    }
    var showWeekIntervalMenu by remember { mutableStateOf(false) }
    var showCustomIntervalDialog by remember { mutableStateOf(false) }
    var customIntervalText by remember { mutableStateOf((initialAlarm?.weekInterval ?: 1).toString()) }
    val snoozeLimitOptions = listOf(
        -1 to ls(R.string.lucid_snooze_continuous),
        3 to ls(R.string.lucid_snooze_3_times),
        5 to ls(R.string.lucid_snooze_5_times)
    )

    var soundUri by remember { mutableStateOf(initialAlarm?.soundUri ?: "") }
    var soundTitle by remember { mutableStateOf(initialAlarm?.soundTitle ?: "") }
    val defaultRingtoneLabel = ls(R.string.lucid_default_ringtone)
    val defaultSoundTitle by settingsDataStore.defaultAlarmRingtoneTitleFlow.collectAsState(
        initial = "System default"
    )
    val displayedSoundTitle = when {
        soundUri.isNotBlank() -> soundTitle.ifBlank { defaultRingtoneLabel }
        defaultSoundTitle == "System default" -> defaultRingtoneLabel
        else -> "$defaultRingtoneLabel \u00B7 $defaultSoundTitle"
    }
    val alarmVibrationPolicy by settingsDataStore.alarmVibrationPolicyFlow.collectAsState(
        initial = AlarmVibrationPolicy.PER_ALARM
    )
    var vibrationEnabled by remember { mutableStateOf(initialAlarm?.vibrationEnabled ?: true) }
    var vibrationPattern by remember { mutableStateOf(initialAlarm?.vibrationPattern ?: "HEARTBEAT") }
    var volumeLevel by remember { mutableFloatStateOf(initialAlarm?.volumeLevel ?: 0.85f) }

    var snoozeEnabled by remember { mutableStateOf(initialAlarm?.snoozeEnabled ?: true) }
    var snoozeMinutes by remember { mutableIntStateOf(initialAlarm?.snoozeMinutes ?: 0) }
    var snoozeLimit by remember { mutableIntStateOf(initialAlarm?.snoozeLimit ?: -1) }

    var areYouAwakeEnabled by remember { mutableStateOf(initialAlarm?.areYouAwakeEnabled ?: false) }
    var areYouAwakeMinutes by remember { mutableIntStateOf(initialAlarm?.areYouAwakeMinutes ?: 0) }
    var upcomingNotificationEnabled by remember {
        mutableStateOf(initialAlarm?.upcomingNotificationEnabled ?: false)
    }
    var upcomingNotificationLeadMinutes by remember {
        mutableIntStateOf(initialAlarm?.upcomingNotificationLeadMinutes ?: 0)
    }
    val globalAreYouAwakeEnabled by settingsDataStore.awakeCheckEnabledFlow.collectAsState(
        initial = false
    )
    val globalUpcomingEnabled by settingsDataStore.upcomingAlarmEnabledFlow.collectAsState(
        initial = false
    )
    var hasCustomAreYouAwake by remember {
        mutableStateOf(initialAlarm?.hasCustomAreYouAwake ?: false)
    }
    var hasCustomUpcoming by remember {
        mutableStateOf(initialAlarm?.hasCustomUpcomingNotification ?: false)
    }
    val effectiveAreYouAwake =
        if (hasCustomAreYouAwake) areYouAwakeEnabled else globalAreYouAwakeEnabled
    val effectiveUpcoming =
        if (hasCustomUpcoming) upcomingNotificationEnabled else globalUpcomingEnabled
    var advancedNotificationsExpanded by remember { mutableStateOf(false) }

    var appearanceEnabled by remember { mutableStateOf(initialAlarm?.customAppearanceEnabled ?: false) }
    var appearanceUri by remember { mutableStateOf(initialAlarm?.customBackgroundUri ?: "") }
    var appearanceBackgroundStyle by remember { mutableStateOf(initialAlarm?.customBackgroundStyle ?: "") }
    var appearanceVideoUri by remember { mutableStateOf(initialAlarm?.customVideoUri ?: "") }
    var appearanceSolidColor by remember { mutableLongStateOf(initialAlarm?.customBackgroundSolidColor ?: 0L) }
    var appearanceColor by remember { mutableLongStateOf(initialAlarm?.customClockColor ?: 0L) }
    var appearanceOffsetX by remember { mutableFloatStateOf(initialAlarm?.customClockOffsetX ?: 0f) }
    var appearanceOffsetY by remember { mutableFloatStateOf(initialAlarm?.customClockOffsetY ?: 0f) }
    var appearanceBoxW by remember { mutableFloatStateOf(initialAlarm?.customBoxWidth ?: 0f) }
    var appearanceBoxH by remember { mutableFloatStateOf(initialAlarm?.customBoxHeight ?: 0f) }
    var appearanceClockBoxEnabled by remember {
        mutableStateOf(initialAlarm?.customClockBoxEnabled ?: false)
    }
    var appearanceClockBoxColor by remember {
        mutableLongStateOf(initialAlarm?.customClockBoxColor ?: 0L)
    }
    var appearanceClockBoxOpacity by remember {
        mutableFloatStateOf(initialAlarm?.customClockBoxOpacity ?: 0.35f)
    }
    var appearanceClockStyle by remember { mutableStateOf(initialAlarm?.customClockStyle ?: "") }
    var appearanceClockFont by remember { mutableStateOf(initialAlarm?.customClockFont ?: "") }
    var appearanceClockFontPath by remember { mutableStateOf(initialAlarm?.customClockFontPath ?: "") }
    var appearanceDateFont by remember { mutableStateOf(initialAlarm?.customDateFont ?: "") }
    var appearanceDateFontPath by remember { mutableStateOf(initialAlarm?.customDateFontPath ?: "") }
    var appearanceDateVisible by remember { mutableStateOf(initialAlarm?.customDateVisible ?: true) }
    var appearanceDateOffsetX by remember { mutableFloatStateOf(initialAlarm?.customDateOffsetX ?: 0f) }
    var appearanceDateOffsetY by remember { mutableFloatStateOf(initialAlarm?.customDateOffsetY ?: 0f) }
    var appearanceDateScale by remember { mutableFloatStateOf(initialAlarm?.customDateScale ?: 1f) }
    var appearanceRemoveLeadingZero by remember {
        mutableStateOf(initialAlarm?.customRemoveLeadingZero ?: false)
    }
    var appearanceBlur by remember { mutableFloatStateOf(initialAlarm?.customBlur ?: -1f) }
    var appearanceDim by remember { mutableFloatStateOf(initialAlarm?.customDim ?: -1f) }
    var appearanceClockColorEnd by remember {
        mutableLongStateOf(initialAlarm?.customClockColorEnd ?: 0L)
    }
    var appearanceClockGradient by remember {
        mutableStateOf(initialAlarm?.customClockGradient ?: false)
    }
    var appearanceClockGradientDir by remember {
        mutableStateOf(initialAlarm?.customClockGradientDir ?: "")
    }
    var appearanceDateColor by remember {
        mutableLongStateOf(initialAlarm?.customDateColor ?: 0L)
    }
    var appearanceDateColorEnd by remember {
        mutableLongStateOf(initialAlarm?.customDateColorEnd ?: 0L)
    }
    var appearanceDateGradient by remember {
        mutableStateOf(initialAlarm?.customDateGradient ?: false)
    }
    var appearanceDateGradientDir by remember {
        mutableStateOf(initialAlarm?.customDateGradientDir ?: "")
    }
    var appearanceShowAmPm by remember { mutableStateOf(initialAlarm?.customShowAmPm) }
    var appearanceAmPmFont by remember { mutableStateOf(initialAlarm?.customAmPmFont ?: "") }
    var appearanceAmPmFontPath by remember {
        mutableStateOf(initialAlarm?.customAmPmFontPath ?: "")
    }
    var appearanceAmPmColor by remember { mutableLongStateOf(initialAlarm?.customAmPmColor ?: 0L) }
    var appearanceLabelVisible by remember { mutableStateOf(initialAlarm?.customAlarmLabelVisible) }
    var appearanceLabelFont by remember {
        mutableStateOf(initialAlarm?.customAlarmLabelFont ?: "")
    }
    var appearanceLabelFontPath by remember {
        mutableStateOf(initialAlarm?.customAlarmLabelFontPath ?: "")
    }
    var appearanceLabelColor by remember {
        mutableLongStateOf(initialAlarm?.customAlarmLabelColor ?: 0L)
    }
    var appearanceSnoozeFont by remember { mutableStateOf(initialAlarm?.customSnoozeFont ?: "") }
    var appearanceSnoozeFontPath by remember {
        mutableStateOf(initialAlarm?.customSnoozeFontPath ?: "")
    }
    var appearanceSnoozeContainerColor by remember {
        mutableLongStateOf(initialAlarm?.customSnoozeContainerColor ?: 0L)
    }
    var appearanceSnoozeTextColor by remember {
        mutableLongStateOf(initialAlarm?.customSnoozeTextColor ?: 0L)
    }
    var appearanceDismissFont by remember { mutableStateOf(initialAlarm?.customDismissFont ?: "") }
    var appearanceDismissFontPath by remember {
        mutableStateOf(initialAlarm?.customDismissFontPath ?: "")
    }
    var appearanceDismissContainerColor by remember {
        mutableLongStateOf(initialAlarm?.customDismissContainerColor ?: 0L)
    }
    var appearanceDismissTextColor by remember {
        mutableLongStateOf(initialAlarm?.customDismissTextColor ?: 0L)
    }

    var groups by remember { mutableStateOf(availableGroups) }
    var showNewGroupDialog by remember { mutableStateOf(false) }
    var newGroupName by remember { mutableStateOf("") }
    var showAppearanceEditor by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { true }
    )

    val ringtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val uri: Uri? = result.data?.let { data ->
                @Suppress("DEPRECATION")
                data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (uri != null) {
                soundUri = uri.toString()
                soundTitle = RingtoneManager.getRingtone(context, uri)?.getTitle(context)
                    ?: lt("Custom Ringtone", "Özel zil sesi")
            } else {
                soundUri = ""
                soundTitle = "Default Ringtone"
            }
        }
    }

    // AMOLED: in the dark theme the sheet is pure black, the same as the screen behind it
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val sheetContentColor = MaterialTheme.colorScheme.onSurface
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = com.umutk.pulse.extras.lucid.ui.theme.popupBg(),
        contentColor = sheetContentColor,
        // AMOLED: no white bar at the top of the sheet (the sheet can still be dragged from its top edge)
        dragHandle = if (androidx.compose.foundation.isSystemInDarkTheme()) null else ({
            BottomSheetDefaults.DragHandle(
                width = 32.dp,
                height = 4.dp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
        })
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .imePadding()
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (initialAlarm == null) ls(R.string.lucid_new_alarm) else ls(R.string.lucid_edit_alarm),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                )
                VerticalWheelTimePicker(
                    initialHour = hour,
                    initialMinute = minute,
                    is24Hour = is24Hour,
                    onTimeChanged = { h, m ->
                        hour = h
                        minute = m
                    }
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                // tighter gaps, so the editor's options fit the screen with less scrolling
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(ls(R.string.lucid_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = sheetContentColor,
                        unfocusedTextColor = sheetContentColor,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = if (isLight) Color(0xFF757575) else Color(0xFFAAAAAA)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                var showDatePick by remember { mutableStateOf(false) }
                if (showDatePick) {
                    // the picker works in UTC midnights; the chosen day is kept as noon of that day in the phone's own zone
                    val utc = java.util.TimeZone.getTimeZone("UTC")
                    val startUtc = Calendar.getInstance().let { l -> Calendar.getInstance(utc).apply { clear(); set(l.get(Calendar.YEAR), l.get(Calendar.MONTH), l.get(Calendar.DAY_OF_MONTH)) }.timeInMillis }
                    val initialUtc = if (pickedDate > 0L) Calendar.getInstance().apply { timeInMillis = pickedDate }.let { l -> Calendar.getInstance(utc).apply { clear(); set(l.get(Calendar.YEAR), l.get(Calendar.MONTH), l.get(Calendar.DAY_OF_MONTH)) }.timeInMillis } else startUtc
                    val dpState = androidx.compose.material3.rememberDatePickerState(
                        initialSelectedDateMillis = initialUtc,
                        selectableDates = object : androidx.compose.material3.SelectableDates {
                            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= startUtc
                        }
                    )
                    val pickBg = com.umutk.pulse.extras.lucid.ui.theme.popupBg()
                    androidx.compose.material3.DatePickerDialog(
                        onDismissRequest = { showDatePick = false },
                        colors = androidx.compose.material3.DatePickerDefaults.colors(containerColor = pickBg),
                        confirmButton = {
                            TextButton(onClick = {
                                dpState.selectedDateMillis?.let { ms ->
                                    val u = Calendar.getInstance(utc).apply { timeInMillis = ms }
                                    pickedDate = Calendar.getInstance().apply { clear(); set(u.get(Calendar.YEAR), u.get(Calendar.MONTH), u.get(Calendar.DAY_OF_MONTH), 12, 0, 0) }.timeInMillis
                                    selectedDays = emptySet()
                                }
                                showDatePick = false
                            }) { Text(lt("OK", "Tamam")) }
                        },
                        dismissButton = { TextButton(onClick = { showDatePick = false }) { Text(ls(R.string.lucid_action_cancel)) } }
                    ) {
                        androidx.compose.material3.DatePicker(state = dpState, colors = androidx.compose.material3.DatePickerDefaults.colors(containerColor = pickBg))
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(lt("Date", "Tarih"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (pickedDate > 0L) TextButton(onClick = { pickedDate = 0L }) { Text(lt("Clear", "Temizle")) }
                    TextButton(onClick = { showDatePick = true }) {
                        Text(if (pickedDate > 0L) java.text.SimpleDateFormat("EEE, d MMM yyyy", LucidLang.locale()).format(java.util.Date(pickedDate)) else lt("Pick a day", "Gün seç"))
                    }
                }

                Column {
                    val unselectedDayBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    Text(ls(R.string.lucid_repeat), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        REPEAT_DAYS.forEach { day ->
                            val selected = selectedDays.contains(day.calendarConstant)
                            val dayBg = if (selected) MaterialTheme.colorScheme.primary else unselectedDayBg
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(CircleShape)
                                    .background(dayBg)
                                    .clickable {
                                        val newDays = if (selected) {
                                            selectedDays - day.calendarConstant
                                        } else {
                                            selectedDays + day.calendarConstant
                                        }
                                        selectedDays = newDays
                                        if (newDays.isEmpty()) weekInterval = 1 else pickedDate = 0L
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = getDayLetter(day.calendarConstant),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = selectedDays.isNotEmpty()) {
                        val currentMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                        val currentMondayEpochDay = currentMonday.toEpochDay()
                        val isStartThisWeek = anchorWeekStartEpochDay <= currentMondayEpochDay

                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showWeekIntervalMenu = true },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ls(R.string.lucid_weekly_cycle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Box {
                                    Surface(
                                        onClick = { showWeekIntervalMenu = true },
                                        shape = SelectionChipShape,
                                        color = unselectedDayBg
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            val cycleLabel = when (weekInterval) {
                                                1 -> ls(R.string.lucid_every_week)
                                                2 -> ls(R.string.lucid_every_2_weeks)
                                                3 -> ls(R.string.lucid_every_3_weeks)
                                                else -> ls(R.string.lucid_every_x_weeks, weekInterval)
                                            }
                                            Text(
                                                text = cycleLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    AppDropdownMenu(
                                        expanded = showWeekIntervalMenu,
                                        onDismissRequest = { showWeekIntervalMenu = false },
                                        items = listOf(
                                            AppMenuItem(
                                                label = ls(R.string.lucid_every_week),
                                                onClick = {
                                                    weekInterval = 1
                                                    showWeekIntervalMenu = false
                                                }
                                            ),
                                            AppMenuItem(
                                                label = ls(R.string.lucid_every_2_weeks),
                                                onClick = {
                                                    val newInterval = 2
                                                    if (anchorWeekStartEpochDay > currentMondayEpochDay) {
                                                        anchorWeekStartEpochDay = currentMonday.plusWeeks(newInterval.toLong()).toEpochDay()
                                                    }
                                                    weekInterval = newInterval
                                                    showWeekIntervalMenu = false
                                                }
                                            ),
                                            AppMenuItem(
                                                label = ls(R.string.lucid_every_3_weeks),
                                                onClick = {
                                                    val newInterval = 3
                                                    if (anchorWeekStartEpochDay > currentMondayEpochDay) {
                                                        anchorWeekStartEpochDay = currentMonday.plusWeeks(newInterval.toLong()).toEpochDay()
                                                    }
                                                    weekInterval = newInterval
                                                    showWeekIntervalMenu = false
                                                }
                                            ),
                                            AppMenuItem(
                                                label = ls(R.string.lucid_custom_ellipsis),
                                                onClick = {
                                                    showWeekIntervalMenu = false
                                                    customIntervalText = weekInterval.toString()
                                                    showCustomIntervalDialog = true
                                                }
                                            )
                                        )
                                    )
                                }
                            }
                            if (weekInterval > 1) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .background(unselectedDayBg)
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(CircleShape)
                                            .background(if (isStartThisWeek) MaterialTheme.colorScheme.primary else Color.Transparent)
                                            .clickable {
                                                anchorWeekStartEpochDay = currentMondayEpochDay
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = ls(R.string.lucid_start_this_week),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isStartThisWeek) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isStartThisWeek) MaterialTheme.colorScheme.onPrimary else sheetContentColor.copy(alpha = 0.7f)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(CircleShape)
                                            .background(if (!isStartThisWeek) MaterialTheme.colorScheme.primary else Color.Transparent)
                                            .clickable {
                                                anchorWeekStartEpochDay = currentMonday.plusWeeks(weekInterval.toLong()).toEpochDay()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = ls(R.string.lucid_start_next_time),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (!isStartThisWeek) FontWeight.Bold else FontWeight.Medium,
                                            color = if (!isStartThisWeek) MaterialTheme.colorScheme.onPrimary else sheetContentColor.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Column {
                    // a span is meant for every day unless days or a date were chosen
                    val setEvery = { m: Int ->
                        if (every == 0 && m > 0 && selectedDays.isEmpty() && pickedDate == 0L) selectedDays = REPEAT_DAYS.map { it.calendarConstant }.toSet()
                        every = m
                    }
                    var ownStep by remember { mutableStateOf(false) }
                    if (ownStep) {
                        var step by remember { mutableIntStateOf(every.takeIf { it > 0 } ?: 30) }
                        AlertDialog(
                            onDismissRequest = { ownStep = false },
                            containerColor = com.umutk.pulse.extras.lucid.ui.theme.popupBg(),
                            title = { Text(if (step > 0) everyText(step) else "\u2013") },
                            text = { VerticalWheelTimePicker(initialHour = step / 60, initialMinute = step % 60, is24Hour = true, onTimeChanged = { h, m -> step = h * 60 + m }) },
                            confirmButton = { TextButton(enabled = step > 0, onClick = { setEvery(step); ownStep = false }) { Text(lt("OK", "Tamam")) } },
                            dismissButton = { TextButton(onClick = { ownStep = false }) { Text(lt("Cancel", "İptal")) } }
                        )
                    }
                    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(lt("Ring every", "Çalma aralığı"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (every > 0) Text("${com.umutk.pulse.extras.lucid.receiver.AlarmSpan.rings(hour * 60 + minute, until, every)}×", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        (com.umutk.pulse.extras.lucid.receiver.AlarmSpan.STEPS + every).distinct().sorted().forEach { m ->
                            FilterChip(
                                selected = every == m,
                                onClick = { setEvery(m) },
                                shape = SelectionChipShape,
                                colors = selectedChipColors(),
                                label = { Text(if (m == 0) lt("Once", "Tek") else everyText(m)) }
                            )
                        }
                        FilterChip(selected = false, onClick = { ownStep = true }, shape = SelectionChipShape, colors = selectedChipColors(), label = { com.umutk.pulse.PIcon("add", MaterialTheme.colorScheme.onSurfaceVariant, 18.dp) })
                    }
                    if (every > 0) {
                        var picking by remember { mutableStateOf(false) }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(com.umutk.pulse.extras.lucid.ui.formatNotificationTime(hour, minute, is24Hour) + "  \u2013", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                            TextButton(onClick = { picking = true }) { Text(com.umutk.pulse.extras.lucid.ui.formatNotificationTime(until / 60, until % 60, is24Hour)) }
                        }
                        if (picking) {
                            var at by remember { mutableIntStateOf(until) }
                            AlertDialog(
                                onDismissRequest = { picking = false },
                                containerColor = com.umutk.pulse.extras.lucid.ui.theme.popupBg(),
                                text = { VerticalWheelTimePicker(initialHour = until / 60, initialMinute = until % 60, is24Hour = is24Hour, onTimeChanged = { h, m -> at = h * 60 + m }) },
                                confirmButton = { TextButton(onClick = { until = at; picking = false }) { Text(lt("OK", "Tamam")) } },
                                dismissButton = { TextButton(onClick = { picking = false }) { Text(lt("Cancel", "İptal")) } }
                            )
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(lt("Say the label aloud", "Başlığı sesli söyle"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(checked = speak, onCheckedChange = { speak = it })
                }

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = ls(R.string.lucid_group),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (listOf(AlarmEntity.DEFAULT_GROUP) + groups.filter { it != AlarmEntity.DEFAULT_GROUP })
                            .distinct()
                            .forEach { group ->
                                 FilterChip(
                                     selected = groupName == group,
                                     onClick = { groupName = group },
                                     shape = SelectionChipShape,
                                     border = null,
                                     colors = selectedChipColors(),
                                     label = { Text(if (group == AlarmEntity.DEFAULT_GROUP) ls(R.string.lucid_group_general) else group) }
                                 )
                            }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ls(R.string.lucid_sound), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            displayedSoundTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = {
                        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                            if (soundUri.isNotBlank()) {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(soundUri))
                            }
                        }
                        ringtoneLauncher.launch(intent)
                    }) {
                        Text(ls(R.string.lucid_action_pick))
                    }
                }

                if (alarmVibrationPolicy == AlarmVibrationPolicy.PER_ALARM) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        AlarmVibrationPreset.entries.forEach { preset ->
                             FilterChip(
                                 selected = vibrationPattern == preset.name,
                                 onClick = { vibrationPattern = preset.name },
                                 shape = SelectionChipShape,
                                 colors = selectedChipColors(),
                                 label = { Text(preset.localizedName()) }
                             )
                        }
                    }
                }

                run {
                    Text(
                        text = ls(R.string.lucid_interval),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val intervals = SNOOZE_INTERVAL_OPTIONS
                    val at = intervals.indexOf(snoozeMinutes).coerceAtLeast(0)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Slider(
                            value = at.toFloat(),
                            onValueChange = { snoozeMinutes = intervals[it.roundToInt().coerceIn(0, intervals.lastIndex)] },
                            valueRange = 0f..intervals.lastIndex.toFloat(),
                            steps = intervals.size - 2,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (snoozeMinutes == 0) ls(R.string.lucid_language_system_default) else ls(R.string.lucid_min_short_x, snoozeMinutes),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.width(76.dp).padding(start = 8.dp)
                        )
                    }
                    Text(
                        text = ls(R.string.lucid_repeat_limit),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        snoozeLimitOptions.forEach { (limit, text) ->
                             FilterChip(
                                 selected = snoozeLimit == limit,
                                 onClick = { snoozeLimit = limit },
                                 shape = SelectionChipShape,
                                 border = null,
                                 colors = selectedChipColors(),
                                 label = { Text(text) }
                             )
                        }
                    }
                }

                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { advancedNotificationsExpanded = !advancedNotificationsExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(ls(R.string.lucid_alert_options), style = MaterialTheme.typography.bodyLarge)
                    }
                    if (advancedNotificationsExpanded) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ls(R.string.lucid_awake_check_title), style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = if (hasCustomAreYouAwake) {
                                        ls(R.string.lucid_awake_check_prompts_desc)
                                    } else {
                                        ls(R.string.lucid_following_global_setting, if (globalAreYouAwakeEnabled) ls(R.string.lucid_setting_on) else ls(R.string.lucid_setting_off))
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = effectiveAreYouAwake,
                                onCheckedChange = {
                                    hasCustomAreYouAwake = true
                                    areYouAwakeEnabled = it
                                }
                            )
                        }
                        if (effectiveAreYouAwake) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ls(R.string.lucid_awake_check_delay),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (areYouAwakeMinutes == 0) {
                                        ls(R.string.lucid_use_global)
                                    } else {
                                        ls(R.string.lucid_awake_check_delay_min, areYouAwakeMinutes)
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = areYouAwakeMinutes.toFloat(),
                                onValueChange = {
                                    areYouAwakeMinutes = it.roundToInt()
                                    hasCustomAreYouAwake = true
                                    areYouAwakeEnabled = true
                                },
                                valueRange = 0f..15f,
                                steps = 14,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ls(R.string.lucid_upcoming_alarm_notification), style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = if (hasCustomUpcoming) {
                                        ls(R.string.lucid_upcoming_alert_desc)
                                    } else {
                                        ls(R.string.lucid_following_global_setting, if (globalUpcomingEnabled) ls(R.string.lucid_setting_on) else ls(R.string.lucid_setting_off))
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = effectiveUpcoming,
                                onCheckedChange = {
                                    hasCustomUpcoming = true
                                    upcomingNotificationEnabled = it
                                }
                            )
                        }
                        if (effectiveUpcoming) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ls(R.string.lucid_lead_time),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (upcomingNotificationLeadMinutes == 0) {
                                        ls(R.string.lucid_use_global)
                                    } else {
                                        ls(R.string.lucid_lead_time_min_before, upcomingNotificationLeadMinutes)
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = upcomingNotificationLeadMinutes.toFloat(),
                                onValueChange = {
                                    upcomingNotificationLeadMinutes = it.roundToInt()
                                    hasCustomUpcoming = true
                                    upcomingNotificationEnabled = true
                                },
                                valueRange = 0f..60f,
                                steps = 59,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAppearanceEditor = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ls(R.string.lucid_setting_alarm_appearance), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = if (appearanceEnabled) {
                                    ls(R.string.lucid_custom_wallpaper_clock)
                                } else {
                                    ls(R.string.lucid_uses_global_look)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { showAppearanceEditor = true }) {
                            Text(if (appearanceEnabled) ls(R.string.lucid_action_edit) else ls(R.string.lucid_action_customize))
                        }
                    }
                    if (appearanceEnabled) {
                        TextButton(
                            onClick = {
                                appearanceEnabled = false
                                appearanceUri = ""
                                appearanceBackgroundStyle = ""
                                appearanceVideoUri = ""
                                appearanceSolidColor = 0L
                                appearanceColor = 0L
                                appearanceClockStyle = ""
                                appearanceClockFont = ""
                                appearanceClockFontPath = ""
                                appearanceDateFont = ""
                                appearanceDateFontPath = ""
                                appearanceDateVisible = true
                                appearanceDateOffsetX = 0f
                                appearanceDateOffsetY = 0f
                                appearanceDateScale = 1f
                                appearanceRemoveLeadingZero = false
                                appearanceBlur = -1f
                                appearanceDim = -1f
                                appearanceClockColorEnd = 0L
                                appearanceClockGradient = false
                                appearanceClockGradientDir = ""
                                appearanceDateColor = 0L
                                appearanceDateColorEnd = 0L
                                appearanceDateGradient = false
                                appearanceDateGradientDir = ""
                                appearanceShowAmPm = null
                                appearanceAmPmFont = ""
                                appearanceAmPmFontPath = ""
                                appearanceAmPmColor = 0L
                                appearanceLabelVisible = null
                                appearanceLabelFont = ""
                                appearanceLabelFontPath = ""
                                appearanceLabelColor = 0L
                                appearanceSnoozeFont = ""
                                appearanceSnoozeFontPath = ""
                                appearanceSnoozeContainerColor = 0L
                                appearanceSnoozeTextColor = 0L
                                appearanceDismissFont = ""
                                appearanceDismissFontPath = ""
                                appearanceDismissContainerColor = 0L
                                appearanceDismissTextColor = 0L
                                appearanceOffsetX = 0f
                                appearanceOffsetY = 0f
                                appearanceBoxW = 0f
                                appearanceBoxH = 0f
                                appearanceClockBoxEnabled = false
                                appearanceClockBoxColor = 0L
                                appearanceClockBoxOpacity = 0.35f
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(ls(R.string.lucid_reset_to_global_appearance))
                        }
                    }
                }

                if (showVolumeSlider) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(ls(R.string.lucid_setting_alarm_volume), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "${String.format(Locale.US, "%d", (volumeLevel * 100).roundToInt())}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = volumeLevel,
                            onValueChange = { volumeLevel = it },
                            valueRange = 0f..1f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }


            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text(ls(R.string.lucid_action_cancel)) }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = {
                        val repeatDays = selectedDays.sorted().joinToString(",")
                        val resolvedGroup = groupName.ifBlank { AlarmEntity.DEFAULT_GROUP }
                        val resolvedAppearance =
                            appearanceEnabled || appearanceUri.isNotBlank() ||
                                appearanceColor != 0L || appearanceShowAmPm != null ||
                                appearanceClockBoxEnabled ||
                                appearanceAmPmColor != 0L || appearanceLabelVisible != null ||
                                appearanceLabelColor != 0L || appearanceSnoozeContainerColor != 0L ||
                                appearanceSnoozeTextColor != 0L ||
                                appearanceDismissContainerColor != 0L ||
                                appearanceDismissTextColor != 0L
                        val base = initialAlarm
                        val newAlarm = AlarmEntity(
                            id = base?.id ?: 0,
                            hour = hour,
                            minute = minute,
                            label = label,
                            isEnabled = true,
                            repeatDays = repeatDays,
                            onDate = if (selectedDays.isEmpty()) pickedDate else 0L,
                            everyMinutes = every,
                            untilMinute = if (every > 0) until else -1,
                            speakLabel = speak,
                            groupName = resolvedGroup,
                            soundUri = soundUri,
                            soundTitle = soundTitle,
                            vibrationPattern = vibrationPattern,
                            vibrationEnabled = vibrationEnabled,
                            snoozeEnabled = snoozeEnabled,
                            snoozeMinutes = snoozeMinutes,
                            snoozeLimit = snoozeLimit,
                            areYouAwakeEnabled = if (hasCustomAreYouAwake || areYouAwakeMinutes > 0) (if (hasCustomAreYouAwake) areYouAwakeEnabled else effectiveAreYouAwake) else effectiveAreYouAwake,
                            areYouAwakeMinutes = if (effectiveAreYouAwake) areYouAwakeMinutes else 0,
                            upcomingNotificationEnabled = if (hasCustomUpcoming || upcomingNotificationLeadMinutes > 0) (if (hasCustomUpcoming) upcomingNotificationEnabled else effectiveUpcoming) else effectiveUpcoming,
                            upcomingNotificationLeadMinutes =
                                if (effectiveUpcoming) upcomingNotificationLeadMinutes else 0,
                            hasCustomAreYouAwake = hasCustomAreYouAwake || areYouAwakeMinutes > 0,
                            hasCustomUpcomingNotification = hasCustomUpcoming || upcomingNotificationLeadMinutes > 0,
                            customAppearanceEnabled = resolvedAppearance,
                            customBackgroundUri = if (resolvedAppearance) appearanceUri else "",
                            customBackgroundStyle = if (resolvedAppearance) appearanceBackgroundStyle else "",
                            customVideoUri = if (resolvedAppearance) appearanceVideoUri else "",
                            customBackgroundSolidColor = if (resolvedAppearance) appearanceSolidColor else 0L,
                            customClockColor = if (resolvedAppearance) appearanceColor else 0L,
                            customClockOffsetX = if (resolvedAppearance) appearanceOffsetX else 0f,
                            customClockOffsetY = if (resolvedAppearance) appearanceOffsetY else 0f,
                            customBoxWidth = if (resolvedAppearance) appearanceBoxW else 0f,
                            customBoxHeight = if (resolvedAppearance) appearanceBoxH else 0f,
                            customClockBoxEnabled =
                                if (resolvedAppearance) appearanceClockBoxEnabled else false,
                            customClockBoxColor =
                                if (resolvedAppearance) appearanceClockBoxColor else 0L,
                            customClockBoxOpacity =
                                if (resolvedAppearance) appearanceClockBoxOpacity else 0.35f,
                            customClockStyle = if (resolvedAppearance) appearanceClockStyle else "",
                            customClockFont = if (resolvedAppearance) appearanceClockFont else "",
                            customClockFontPath = if (resolvedAppearance) appearanceClockFontPath else "",
                            customDateFont = if (resolvedAppearance) appearanceDateFont else "",
                            customDateFontPath = if (resolvedAppearance) appearanceDateFontPath else "",
                            customDateVisible = appearanceDateVisible,
                            customDateOffsetX = if (resolvedAppearance) appearanceDateOffsetX else 0f,
                            customDateOffsetY = if (resolvedAppearance) appearanceDateOffsetY else 0f,
                            customDateScale = if (resolvedAppearance) appearanceDateScale else 1f,
                            customRemoveLeadingZero = appearanceRemoveLeadingZero,
                            customBlur = if (resolvedAppearance) appearanceBlur else -1f,
                            customDim = if (resolvedAppearance) appearanceDim else -1f,
                            customClockColorEnd = if (resolvedAppearance) appearanceClockColorEnd else 0L,
                            customClockGradient = if (resolvedAppearance) appearanceClockGradient else false,
                            customClockGradientDir = if (resolvedAppearance) appearanceClockGradientDir else "",
                            customDateColor = if (resolvedAppearance) appearanceDateColor else 0L,
                            customDateColorEnd = if (resolvedAppearance) appearanceDateColorEnd else 0L,
                            customDateGradient = if (resolvedAppearance) appearanceDateGradient else false,
                            customDateGradientDir = if (resolvedAppearance) appearanceDateGradientDir else "",
                            customShowAmPm = if (resolvedAppearance) appearanceShowAmPm else null,
                            customAmPmFont = if (resolvedAppearance) appearanceAmPmFont else "",
                            customAmPmFontPath = if (resolvedAppearance) appearanceAmPmFontPath else "",
                            customAmPmColor = if (resolvedAppearance) appearanceAmPmColor else 0L,
                            customAlarmLabelVisible = if (resolvedAppearance) appearanceLabelVisible else null,
                            customAlarmLabelFont = if (resolvedAppearance) appearanceLabelFont else "",
                            customAlarmLabelFontPath = if (resolvedAppearance) appearanceLabelFontPath else "",
                            customAlarmLabelColor = if (resolvedAppearance) appearanceLabelColor else 0L,
                            customSnoozeFont = if (resolvedAppearance) appearanceSnoozeFont else "",
                            customSnoozeFontPath = if (resolvedAppearance) appearanceSnoozeFontPath else "",
                            customSnoozeContainerColor = if (resolvedAppearance) appearanceSnoozeContainerColor else 0L,
                            customSnoozeTextColor = if (resolvedAppearance) appearanceSnoozeTextColor else 0L,
                            customDismissFont = if (resolvedAppearance) appearanceDismissFont else "",
                            customDismissFontPath = if (resolvedAppearance) appearanceDismissFontPath else "",
                            customDismissContainerColor = if (resolvedAppearance) appearanceDismissContainerColor else 0L,
                            customDismissTextColor = if (resolvedAppearance) appearanceDismissTextColor else 0L,
                            createdAt = base?.createdAt ?: System.currentTimeMillis(),
                            volumeLevel = volumeLevel,
                            sortOrder = base?.sortOrder ?: 0,
                            deletedAt = base?.deletedAt ?: 0L,
                            weekInterval = if (selectedDays.isEmpty()) 1 else weekInterval,
                            anchorWeekStartEpochDay = if (selectedDays.isEmpty() || weekInterval <= 1) 0L else anchorWeekStartEpochDay
                        )
                        onSave(newAlarm)
                    }) {
                    Text(ls(R.string.lucid_action_save))
                }
            }
        }
    }

    if (showNewGroupDialog) {
        AlertDialog(
            containerColor = com.umutk.pulse.extras.lucid.ui.theme.popupBg(),
            onDismissRequest = { showNewGroupDialog = false },
            title = { Text(ls(R.string.lucid_new_group)) },
            text = {
                OutlinedTextField(
                    value = newGroupName,
                    onValueChange = { newGroupName = it },
                    label = { Text(ls(R.string.lucid_group_name)) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = newGroupName.trim()
                    if (name.isNotEmpty()) {
                        groups = (groups + name).distinct()
                        groupName = name
                    }
                    showNewGroupDialog = false
                }) { Text(ls(R.string.lucid_action_add)) }
            },
            dismissButton = { TextButton(onClick = { showNewGroupDialog = false }) { Text(ls(R.string.lucid_action_cancel)) } }
        )
    }

    if (showCustomIntervalDialog) {
        val focusRequester = remember { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current
        val layoutDir = LocalLayoutDirection.current
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
        Dialog(onDismissRequest = { showCustomIntervalDialog = false }) {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                FrostedCardSurface(
                    modifier = Modifier.widthIn(min = 280.dp, max = 320.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = ls(R.string.lucid_custom_interval_label),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = sheetContentColor
                    )
                    OutlinedTextField(
                        value = customIntervalText,
                        onValueChange = { input ->
                            val digits = input.filter { it.isDigit() }.take(2)
                            customIntervalText = digits
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val parsed = customIntervalText.toIntOrNull()?.coerceIn(1, 52) ?: 1
                                val currentMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                                val currentMondayEpochDay = currentMonday.toEpochDay()
                                if (anchorWeekStartEpochDay > currentMondayEpochDay) {
                                    anchorWeekStartEpochDay = currentMonday.plusWeeks(parsed.toLong()).toEpochDay()
                                }
                                weekInterval = parsed
                                showCustomIntervalDialog = false
                            }
                        ),
                        shape = RoundedCornerShape(999.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = sheetContentColor,
                            unfocusedTextColor = sheetContentColor,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = if (isLight) Color(0x33000000) else Color(0x33FFFFFF)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showCustomIntervalDialog = false }) {
                            Text(ls(R.string.lucid_action_cancel))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = {
                            val parsed = customIntervalText.toIntOrNull()?.coerceIn(1, 52) ?: 1
                            val currentMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                            val currentMondayEpochDay = currentMonday.toEpochDay()
                            if (anchorWeekStartEpochDay > currentMondayEpochDay) {
                                anchorWeekStartEpochDay = currentMonday.plusWeeks(parsed.toLong()).toEpochDay()
                            }
                            weekInterval = parsed
                            showCustomIntervalDialog = false
                        }) {
                            Text(ls(R.string.lucid_action_save))
                        }
                    }
                }
            }
        }
    }
}

    if (showAppearanceEditor) {
        AlarmAppearanceEditor(
            initial = AlarmAppearance(
                backgroundUri = appearanceUri,
                backgroundStyle = appearanceBackgroundStyle,
                videoUri = appearanceVideoUri,
                backgroundSolidColor = appearanceSolidColor,
                clockColor = appearanceColor,
                offsetX = appearanceOffsetX,
                offsetY = appearanceOffsetY,
                boxWidth = appearanceBoxW,
                boxHeight = appearanceBoxH,
                clockBoxEnabled = appearanceClockBoxEnabled,
                clockBoxColor = appearanceClockBoxColor,
                clockBoxOpacity = appearanceClockBoxOpacity,
                clockStyle = appearanceClockStyle,
                clockFont = appearanceClockFont,
                clockFontPath = appearanceClockFontPath,
                dateFont = appearanceDateFont,
                dateFontPath = appearanceDateFontPath,
                dateVisible = appearanceDateVisible,
                dateOffsetX = appearanceDateOffsetX,
                dateOffsetY = appearanceDateOffsetY,
                dateScale = appearanceDateScale,
                removeLeadingZero = appearanceRemoveLeadingZero,
                blur = appearanceBlur,
                dim = appearanceDim,
                clockColorEnd = appearanceClockColorEnd,
                clockGradient = appearanceClockGradient,
                clockGradientDir = appearanceClockGradientDir,
                dateColor = appearanceDateColor,
                dateColorEnd = appearanceDateColorEnd,
                dateGradient = appearanceDateGradient,
                dateGradientDir = appearanceDateGradientDir,
                showAmPm = appearanceShowAmPm,
                amPmFont = appearanceAmPmFont,
                amPmFontPath = appearanceAmPmFontPath,
                amPmColor = appearanceAmPmColor,
                alarmLabelVisible = appearanceLabelVisible,
                alarmLabelFont = appearanceLabelFont,
                alarmLabelFontPath = appearanceLabelFontPath,
                alarmLabelColor = appearanceLabelColor,
                snoozeFont = appearanceSnoozeFont,
                snoozeFontPath = appearanceSnoozeFontPath,
                snoozeContainerColor = appearanceSnoozeContainerColor,
                snoozeTextColor = appearanceSnoozeTextColor,
                dismissFont = appearanceDismissFont,
                dismissFontPath = appearanceDismissFontPath,
                dismissContainerColor = appearanceDismissContainerColor,
                dismissTextColor = appearanceDismissTextColor
            ),
            settingsDataStore = settingsDataStore,
            fontBaseSuffix = (initialAlarm?.id ?: 0).toString(),
            usesGlobalLook = !appearanceEnabled,
            onDismiss = { showAppearanceEditor = false },
            onSave = { result ->
                appearanceUri = result.backgroundUri
                appearanceBackgroundStyle = result.backgroundStyle
                appearanceVideoUri = result.videoUri
                appearanceSolidColor = result.backgroundSolidColor
                appearanceColor = result.clockColor
                appearanceOffsetX = result.offsetX
                appearanceOffsetY = result.offsetY
                appearanceBoxW = result.boxWidth
                appearanceBoxH = result.boxHeight
                appearanceClockBoxEnabled = result.clockBoxEnabled
                appearanceClockBoxColor = result.clockBoxColor
                appearanceClockBoxOpacity = result.clockBoxOpacity
                appearanceClockStyle = result.clockStyle
                appearanceClockFont = result.clockFont
                appearanceClockFontPath = result.clockFontPath
                appearanceDateFont = result.dateFont
                appearanceDateFontPath = result.dateFontPath
                appearanceDateVisible = result.dateVisible
                appearanceDateOffsetX = result.dateOffsetX
                appearanceDateOffsetY = result.dateOffsetY
                appearanceDateScale = result.dateScale
                appearanceRemoveLeadingZero = result.removeLeadingZero
                appearanceBlur = result.blur
                appearanceDim = result.dim
                appearanceClockColorEnd = result.clockColorEnd
                appearanceClockGradient = result.clockGradient
                appearanceClockGradientDir = result.clockGradientDir
                appearanceDateColor = result.dateColor
                appearanceDateColorEnd = result.dateColorEnd
                appearanceDateGradient = result.dateGradient
                appearanceDateGradientDir = result.dateGradientDir
                appearanceShowAmPm = result.showAmPm
                appearanceAmPmFont = result.amPmFont
                appearanceAmPmFontPath = result.amPmFontPath
                appearanceAmPmColor = result.amPmColor
                appearanceLabelVisible = result.alarmLabelVisible
                appearanceLabelFont = result.alarmLabelFont
                appearanceLabelFontPath = result.alarmLabelFontPath
                appearanceLabelColor = result.alarmLabelColor
                appearanceSnoozeFont = result.snoozeFont
                appearanceSnoozeFontPath = result.snoozeFontPath
                appearanceSnoozeContainerColor = result.snoozeContainerColor
                appearanceSnoozeTextColor = result.snoozeTextColor
                appearanceDismissFont = result.dismissFont
                appearanceDismissFontPath = result.dismissFontPath
                appearanceDismissContainerColor = result.dismissContainerColor
                appearanceDismissTextColor = result.dismissTextColor
                appearanceEnabled = true
                showAppearanceEditor = false
            }
        )
    }
}
