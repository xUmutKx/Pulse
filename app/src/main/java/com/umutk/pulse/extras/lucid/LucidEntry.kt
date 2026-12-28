package com.umutk.pulse.extras.lucid

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.umutk.pulse.R
import com.umutk.pulse.extras.lucid.data.prefs.AccentColor
import com.umutk.pulse.extras.lucid.data.prefs.AppFontStyle
import com.umutk.pulse.extras.lucid.data.prefs.BackgroundPalette
import com.umutk.pulse.extras.lucid.data.prefs.SettingsDataStore
import com.umutk.pulse.extras.lucid.data.prefs.ThemeMode
import com.umutk.pulse.extras.lucid.receiver.AlarmScheduler
import com.umutk.pulse.extras.lucid.service.AlarmAudioService
import com.umutk.pulse.extras.lucid.ui.ClockAppScaffold
import com.umutk.pulse.extras.lucid.ui.theme.LucidAlarmTheme
import com.umutk.pulse.extras.lucid.ui.theme.popupBg
import com.umutk.pulse.extras.lucid.ui.viewmodel.AlarmViewModel
import com.umutk.pulse.extras.lucid.ui.viewmodel.TimerViewModel
import com.umutk.pulse.extras.lucid.ui.viewmodel.WorldClockViewModel
import com.umutk.pulse.extras.lucid.util.LucidLang
import com.umutk.pulse.extras.lucid.util.ls
import kotlinx.coroutines.launch

/**
 * Lucid Alarm inside Pulse. The alarms, the stopwatch, the timer, the world clock and the whole look (its own themes, fonts, wallpapers, ring screen) come from
 * Lucid Alarm by DarkAspect1 (GPL-3.0, https://github.com/DarkAspect1/Lucid-Alarm), copied into this package with the package name changed. What differs
 * is listed in tools/foss/lucid-alarm.json: above all, the alarms are kept in a JSON file instead of Room (see data/AppDatabase.kt), and the window is Pulse's own tool window.
 */
@Composable
fun LucidClockScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    // registered first, so the screens of Lucid that handle Back themselves come before it
    BackHandler { back() }
    val settingsDataStore = remember { SettingsDataStore(ctx.applicationContext) }
    val scheduler = remember { AlarmScheduler(ctx.applicationContext) }
    val alarmViewModel: AlarmViewModel = viewModel()
    val worldClockViewModel: WorldClockViewModel = viewModel()
    val timerViewModel: TimerViewModel = viewModel()
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        // with root the alarm permissions are granted here, first; the settings pages below only open for what is still missing
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { scheduler.grantByRoot() }
        registerLucidChannels(ctx)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        if (!scheduler.canScheduleExactAlarms()) runCatching { ctx.startActivity(scheduler.requestExactAlarmPermissionIntent().addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
        if (Build.VERSION.SDK_INT >= 34 && !scheduler.canUseFullScreenIntent()) runCatching { scheduler.requestFullScreenIntentPermissionIntent()?.let { ctx.startActivity(it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
        // with "display over other apps" the alarm screen also opens while the phone is in use
        if (!scheduler.canDrawOverApps()) runCatching { ctx.startActivity(scheduler.requestDrawOverAppsIntent().addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
    val appFontStyle by settingsDataStore.appFontStyleFlow.collectAsState(initial = AppFontStyle.SYSTEM_DEFAULT)
    val accentColor by settingsDataStore.accentColorFlow.collectAsState(initial = AccentColor.DEFAULT)
    val lookCtx = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) { com.umutk.pulse.extras.lucid.ui.theme.LucidLookState.load(lookCtx) }
    val backgroundPalette by settingsDataStore.backgroundPaletteFlow.collectAsState(initial = BackgroundPalette.OBSIDIAN)
    val uiScale by settingsDataStore.uiScaleFlow.collectAsState(initial = SettingsDataStore.DEFAULT_UI_SCALE)
    val themeMode by settingsDataStore.themeModeFlow.collectAsState(initial = ThemeMode.SYSTEM)
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) { ThemeMode.DARK -> true; ThemeMode.LIGHT -> false; ThemeMode.SYSTEM -> systemDark }
    var nav by remember { mutableStateOf<Pair<String, Long>?>(null) }
    LaunchedEffect(Unit) { settingsDataStore.appLanguageFlow.collect { LucidLang.set(it) } }
    val base = LocalDensity.current
    CompositionLocalProvider(LocalLayoutDirection provides lucidLayoutDirection(), LocalDensity provides Density(density = base.density * uiScale, fontScale = base.fontScale * uiScale)) {
        LucidAlarmTheme(accentColor = accentColor, backgroundPalette = backgroundPalette, appFontStyle = appFontStyle, dark = dark, settingsDataStore = settingsDataStore) {
            ClockAppScaffold(alarmViewModel = alarmViewModel, worldClockViewModel = worldClockViewModel, timerViewModel = timerViewModel, settingsDataStore = settingsDataStore, navRequest = nav, onNavRequestHandled = { nav = null })
            LucidBatteryPrompt(settingsDataStore)
        }
    }
}

/** Right to left for a language that is written so. */
@Composable
fun lucidLayoutDirection(): LayoutDirection =
    if (android.text.TextUtils.getLayoutDirectionFromLocale(LucidLang.locale(LocalContext.current)) == android.view.View.LAYOUT_DIRECTION_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr

/** Lucid's "let it run in the background" question. Lucid asks again after every update; here it is asked once, and never when the phone already lets Pulse run. */
@Composable
fun LucidBatteryPrompt(settingsDataStore: SettingsDataStore) {
    val ctx = LocalContext.current
    val asked by settingsDataStore.lastBatteryPromptedVersionCodeFlow.collectAsState(initial = -1L)
    val exempt = remember { (ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.let { Build.VERSION.SDK_INT < 23 || it.isIgnoringBatteryOptimizations(ctx.packageName) } ?: true }
    val scope = rememberCoroutineScope()
    var closed by remember { mutableStateOf(false) }
    if (closed || exempt || asked != 0L) return
    val close = { closed = true; scope.launch { settingsDataStore.setLastBatteryPromptedVersionCode(1L) }; Unit }
    AlertDialog(
        onDismissRequest = close,
        containerColor = popupBg(),
        title = { Text(ls(R.string.lucid_dialog_battery_optimization_title)) },
        text = { Text(ls(R.string.lucid_dialog_battery_optimization_desc)) },
        confirmButton = {
            TextButton(onClick = {
                close()
                runCatching { ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    .onFailure { runCatching { ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
            }) { Text(ls(R.string.lucid_action_allow)) }
        },
        dismissButton = { TextButton(onClick = close) { Text(ls(R.string.lucid_action_cancel)) } }
    )
}

/** The notification channels Lucid's alarms and timers use. */
fun registerLucidChannels(context: Context) = AlarmAudioService.initSilentAlarmChannels(context, again = true)
