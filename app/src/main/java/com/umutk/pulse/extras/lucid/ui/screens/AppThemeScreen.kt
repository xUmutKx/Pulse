package com.umutk.pulse.extras.lucid.ui.screens

import com.umutk.pulse.extras.lucid.ui.theme.appFontFamilyOf
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.umutk.pulse.extras.lucid.ui.theme.LucidLookState
import com.umutk.pulse.extras.lucid.ui.theme.LucidLook
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.umutk.pulse.extras.lucid.data.prefs.AccentColor
import com.umutk.pulse.extras.lucid.data.prefs.AppFontStyle
import com.umutk.pulse.extras.lucid.data.prefs.BackgroundPalette
import com.umutk.pulse.extras.lucid.data.prefs.AppBackgroundStyle
import com.umutk.pulse.extras.lucid.ui.components.InteractiveColorPickerRow
import com.umutk.pulse.extras.lucid.data.prefs.SettingsDataStore
import com.umutk.pulse.extras.lucid.data.prefs.ThemeMode
import com.umutk.pulse.extras.lucid.ui.FontManager
import com.umutk.pulse.extras.lucid.ui.components.CustomColorPickerDialog
import com.umutk.pulse.extras.lucid.ui.components.SelectionChipShape
import com.umutk.pulse.extras.lucid.ui.components.selectedChipColors
import com.umutk.pulse.extras.lucid.ui.components.edgeFadeMask
import com.umutk.pulse.extras.lucid.ui.rememberFontPicker
import com.umutk.pulse.extras.lucid.ui.theme.backgroundBrushFor
import com.umutk.pulse.extras.lucid.ui.theme.onColorFor
import com.umutk.pulse.extras.lucid.ui.theme.toColor
import com.umutk.pulse.R
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.umutk.pulse.extras.lucid.util.ls
import com.umutk.pulse.extras.lucid.util.lt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppThemeScreen(
    settingsDataStore: SettingsDataStore,
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()

    val themeMode by settingsDataStore.themeModeFlow.collectAsState(initial = ThemeMode.SYSTEM)
    val accentColor by settingsDataStore.accentColorFlow.collectAsState(initial = AccentColor.DEFAULT)
    val accentCustomArgb by settingsDataStore.accentCustomColorFlow.collectAsState(
        initial = AccentColor.DEFAULT.argb
    )
    val backgroundPalette by settingsDataStore.backgroundPaletteFlow.collectAsState(
        initial = BackgroundPalette.OBSIDIAN
    )
    val backgroundCustomArgb by settingsDataStore.backgroundCustomColorFlow.collectAsState(
        initial = BackgroundPalette.OBSIDIAN.argb
    )
    val navBarColor by settingsDataStore.navBarColorFlow.collectAsState(initial = 0L)
    val settingsCardColor by settingsDataStore.settingsCardColorFlow.collectAsState(initial = 0L)
    val alarmCardColor by settingsDataStore.alarmCardColorFlow.collectAsState(initial = 0L)
    val worldClockCardColor by settingsDataStore.worldClockCardColorFlow.collectAsState(initial = 0L)
    val appBackgroundStyle by settingsDataStore.appBackgroundStyleFlow.collectAsState(
        initial = AppBackgroundStyle.PALETTE
    )
    val backgroundGradientColors by settingsDataStore.backgroundGradientColorsFlow.collectAsState(
        initial = emptyList()
    )
    val backgroundInteractiveColors by settingsDataStore.backgroundInteractiveColorsFlow.collectAsState(
        initial = emptyList()
    )
    val appFontStyle by settingsDataStore.appFontStyleFlow.collectAsState(initial = AppFontStyle.SYSTEM_DEFAULT)
    val appCustomFontPath by settingsDataStore.appCustomFontPathFlow.collectAsState(initial = "")
    val uiScale by settingsDataStore.uiScaleFlow.collectAsState(initial = SettingsDataStore.DEFAULT_UI_SCALE)

    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val pickAppFont = rememberFontPicker(
        baseName = FontManager.APP_FONT_BASE
    ) { path ->
        scope.launch {
            settingsDataStore.setAppCustomFontPath(path)
            settingsDataStore.setAppFontStyle(AppFontStyle.CUSTOM_FILE)
        }
    }

    var showAccentPicker by remember { mutableStateOf(false) }
    var showBackgroundPicker by remember { mutableStateOf(false) }
    var showNavBarPicker by remember { mutableStateOf(false) }
    var showSettingsCardPicker by remember { mutableStateOf(false) }
    var showAlarmCardPicker by remember { mutableStateOf(false) }
    var showWorldClockCardPicker by remember { mutableStateOf(false) }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val listState = rememberLazyListState()

    val showFloatingBack by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 140
        }
    }
    val floatingBackAlpha by animateFloatAsState(
        targetValue = if (showFloatingBack) 1f else 0f,
        animationSpec = tween(180),
        label = "floatingBackAlpha"
    )

    Box(modifier = modifier.fillMaxSize()) {

        Box(
            modifier = Modifier
                .padding(top = statusBarTop + 4.dp, start = 12.dp)
                .zIndex(10f)
                .graphicsLayer {
                    alpha = floatingBackAlpha
                }
        ) {
            if (floatingBackAlpha > 0.01f) {
                IconButton(
                    onClick = onNavigateBack,
                    enabled = showFloatingBack,
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = if (isLight) Color(0xCCFFFFFF) else Color(0xCC282932),
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = lt("Back", "Geri"),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().edgeFadeMask(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "appearance_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(5f)
                        .padding(top = statusBarTop + 4.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = lt("Back", "Geri"),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lt("Appearance", "Görünüm"),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item(key = "look") {
                val lookCtx = androidx.compose.ui.platform.LocalContext.current
                SettingsSectionCard(title = lt("Look", "Tarz"), icon = Icons.Rounded.Palette) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        LucidLook.entries.forEach { look ->
                            val selected = LucidLookState.current == look
                            val (bg, fg) = when (look) {
                                LucidLook.ONE_UI -> Color(0xFF1B1B21) to Color(0xFFD4D4D8)
                                LucidLook.MATERIAL -> Color(0xFF1C1B1F) to Color(0xFFE6E1E5)
                                LucidLook.AMOLED -> Color.Black to Color.White
                            }
                            val cardShape = RoundedCornerShape(16.dp)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(cardShape)
                                    .border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, cardShape)
                                    .clickable { LucidLookState.set(lookCtx, look) }
                            ) {
                                // a small alarm screen in this look: the clock and the button
                                Column(
                                    modifier = Modifier.fillMaxWidth().height(120.dp).background(bg).padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text("07:30", color = fg, fontSize = 22.sp, fontWeight = FontWeight.Light)
                                    Spacer(Modifier.height(8.dp))
                                    Box(Modifier.width(56.dp).height(16.dp).clip(RoundedCornerShape(50)).background(fg.copy(alpha = .25f)))
                                }
                                Text(look.label, style = MaterialTheme.typography.labelMedium, maxLines = 1,
                                    modifier = Modifier.fillMaxWidth().padding(8.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        }
                    }
                }
            }
            item {
                SettingsSectionCard(
                    title = lt("Theme Mode", "Tema"),
                    icon = Icons.Rounded.DarkMode
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = {
                                scope.launch {
                                    settingsDataStore.setThemeMode(mode)
                                    com.umutk.pulse.extras.lucid.AlarmApplication.contextOrNull?.let { com.umutk.pulse.extras.lucid.widget.WidgetUpdater.updateAllWidgets(it) }
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ThemeMode.entries.size
                            ),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = MaterialTheme.colorScheme.primary,
                                activeContentColor = MaterialTheme.colorScheme.onPrimary,
                                inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                inactiveContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Text(
                                text = mode.label,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionCard(
                title = lt("Display Size", "Ekran boyutu"),
                icon = Icons.Rounded.FormatSize
            ) {
                var tempUiScale by remember { mutableFloatStateOf(uiScale) }
                LaunchedEffect(uiScale) { tempUiScale = uiScale }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = lt("Display scale", "Ekran ölçeği"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${(tempUiScale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = tempUiScale,
                    onValueChange = { tempUiScale = it },
                    onValueChangeFinished = {
                        scope.launch { settingsDataStore.setUiScale(tempUiScale) }
                    },
                    valueRange = SettingsDataStore.UI_SCALE_MIN..SettingsDataStore.UI_SCALE_MAX,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = lt("Scales the whole app uniformly. Larger text and spacing make alarms easier to read.", "Bütün saati aynı oranda büyütür veya küçültür."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SettingsSectionCard(
                title = lt("Colors", "Renkler"),
                icon = Icons.Rounded.Palette
            ) {
                Text(
                    text = lt("Accent Color", "Vurgu rengi"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AccentColor.entries.forEach { accent ->
                        val selected = accentColor == accent
                        val swatchColor =
                            if (accent == AccentColor.CUSTOM) Color(accentCustomArgb)
                            else accent.toColor()
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .then(
                                    if (selected) {
                                        Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    if (accent == AccentColor.CUSTOM) {
                                        showAccentPicker = true
                                    } else {
                                        scope.launch {
                                            settingsDataStore.setAccentColor(accent)
                                            com.umutk.pulse.extras.lucid.AlarmApplication.contextOrNull?.let { com.umutk.pulse.extras.lucid.widget.WidgetUpdater.updateAllWidgets(it) }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = accent.label,
                                    tint = onColorFor(swatchColor)
                                )
                            } else if (accent == AccentColor.CUSTOM) {
                                Text(
                                    text = "+",
                                    color = onColorFor(swatchColor),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionCard(
                title = lt("Background Style", "Arka plan stili"),
                icon = Icons.Rounded.Palette
            ) {
                Text(
                    text = lt("Living, touch-reactive backgrounds that span the whole app.", "Dokununca tepki veren canlı arka planlar."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppBackgroundStyle.entries.forEach { style ->
                        FilterChip(
                            selected = appBackgroundStyle == style,
                            shape = SelectionChipShape,
                            border = null,
                            colors = selectedChipColors(),
                            onClick = {
                                scope.launch { settingsDataStore.setAppBackgroundStyle(style) }
                            },
                            label = { Text(style.label) }
                        )
                    }
                }
                if (appBackgroundStyle == AppBackgroundStyle.STATIC_GRADIENT) {
                    Text(
                        text = lt("Gradient Colors", "Geçiş renkleri"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    InteractiveColorPickerRow(
                        colors = backgroundGradientColors.map { Color(it.toInt()) },
                        onColorsChange = { updated ->
                            scope.launch {
                                settingsDataStore.setBackgroundGradientColors(
                                    updated.map { it.toArgb().toLong() }
                                )
                            }
                        }
                    )
                }
                if (appBackgroundStyle == AppBackgroundStyle.INTERACTIVE_GRADIENT ||
                    appBackgroundStyle == AppBackgroundStyle.AURORA ||
                    appBackgroundStyle == AppBackgroundStyle.FIREFLIES
                ) {
                    Text(
                        text = lt("Background Colors", "Arka plan renkleri"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    InteractiveColorPickerRow(
                        colors = backgroundInteractiveColors.map { Color(it.toInt()) },
                        onColorsChange = { updated ->
                            scope.launch {
                                settingsDataStore.setBackgroundInteractiveColors(
                                    updated.map { it.toArgb().toLong() }
                                )
                            }
                        }
                    )
                }
            }
        }

        item {
            SettingsSectionCard(
                title = lt("Background", "Arka plan"),
                icon = Icons.Rounded.Palette
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BackgroundPalette.entries.forEach { palette ->
                        val selected = backgroundPalette == palette
                        val swatchBrush = backgroundBrushFor(
                            palette = palette,
                            dark = dark,
                            customArgb = backgroundCustomArgb
                        )
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(swatchBrush)
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            3.dp,
                                            MaterialTheme.colorScheme.primary,
                                            RoundedCornerShape(16.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    if (palette == BackgroundPalette.CUSTOM) {
                                        showBackgroundPicker = true
                                    } else {
                                        scope.launch {
                                            settingsDataStore.setBackgroundPalette(palette)
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = palette.label,
                                    tint = if (palette == BackgroundPalette.CUSTOM) {
                                        onColorFor(Color(backgroundCustomArgb))
                                    } else if (dark) {
                                        Color.White
                                    } else {
                                        Color(0xFF14171A)
                                    }
                                )
                            } else if (palette == BackgroundPalette.CUSTOM) {
                                Text(
                                    text = "+",
                                    color = onColorFor(Color(backgroundCustomArgb)),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionCard(
                title = lt("Navigation Bar", "Alt çubuk"),
                icon = Icons.Rounded.Palette
            ) {
                Text(
                    text = lt("Color of the floating tab bar at the bottom", "Alttaki sekme çubuğunun rengi"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                ColorSwatchGrid(
                    selectedArgb = if (navBarColor == 0xFF2C2D35L || navBarColor == 0xFF2D2D2EL || navBarColor == 0xFF181920L) 0L else navBarColor,
                    defaultColor = if (isLight) Color(0xFFFFFFFF) else Color(0xFF2C2D35),
                    onSelectPreset = { argb ->
                        scope.launch { settingsDataStore.setNavBarColor(argb) }
                    },
                    onChooseCustom = { showNavBarPicker = true }
                )
            }
        }

        item {
            SettingsSectionCard(
                title = lt("Card Colors", "Kart renkleri"),
                icon = Icons.Rounded.Palette
            ) {
                Text(
                    text = "Container Colors for the cards used across the app. Text and icons " +
                        "automatically switch between black and white for contrast.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = lt("Settings panels", "Ayar panelleri"),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = lt("Section cards on Settings and Appearance", "Ayarlar ve Görünüm kartları"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                ColorSwatchGrid(
                    selectedArgb = settingsCardColor,
                    defaultColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    onSelectPreset = { argb ->
                        scope.launch { settingsDataStore.setSettingsCardColor(argb) }
                    },
                    onChooseCustom = { showSettingsCardPicker = true }
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = lt("Alarm cards", "Alarm kartları"),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = lt("Cards in the alarm list", "Alarm listesindeki kartlar"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                ColorSwatchGrid(
                    selectedArgb = alarmCardColor,
                    defaultColor = if (isLight) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.surfaceVariant,
                    onSelectPreset = { argb ->
                        scope.launch { settingsDataStore.setAlarmCardColor(argb) }
                    },
                    onChooseCustom = { showAlarmCardPicker = true }
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = lt("World clock cards", "Dünya saati kartları"),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = lt("Cards in the world clock list", "Dünya saati listesindeki kartlar"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                ColorSwatchGrid(
                    selectedArgb = worldClockCardColor,
                    defaultColor = if (isLight) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.surfaceVariant,
                    onSelectPreset = { argb ->
                        scope.launch { settingsDataStore.setWorldClockCardColor(argb) }
                    },
                    onChooseCustom = { showWorldClockCardPicker = true }
                )
            }
        }

        item {
            SettingsSectionCard(
                title = lt("App Font", "Uygulama yazı tipi"),
                icon = Icons.Rounded.TextFields
            ) {
                Text(
                    text = lt("Separate from the alarm clock font", "Alarm saatinin yazı tipinden ayrı"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // every font as a card that shows it: a sample line in that font, and its name under it
                    AppFontStyle.entries.forEach { style ->
                        val selected = appFontStyle == style
                        val cardShape = RoundedCornerShape(14.dp)
                        Column(
                            modifier = Modifier
                                .width(124.dp)
                                .clip(cardShape)
                                .border(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    cardShape
                                )
                                .clickable { scope.launch { settingsDataStore.setAppFontStyle(style) } }
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "Aa 07:30",
                                fontFamily = appFontFamilyOf(style) ?: FontFamily.SansSerif,
                                fontSize = 22.sp,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                style.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (appFontStyle == AppFontStyle.CUSTOM_FILE) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { pickAppFont() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(lt("Choose custom font", "Yazı tipi dosyası seç"))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (appCustomFontPath.isBlank()) {
                            lt("No custom font selected yet", "Henüz yazı tipi seçilmedi")
                        } else {
                            "Font: ${appCustomFontPath.substringAfterLast('/')}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

    if (showAccentPicker) {
        CustomColorPickerDialog(
            initialColor =
                if (accentColor == AccentColor.CUSTOM) accentCustomArgb else accentColor.argb,
            onDismiss = { showAccentPicker = false },
            onConfirm = { argb ->
                showAccentPicker = false
                scope.launch {

                    settingsDataStore.setAccentCustomColor(argb)
                    settingsDataStore.setAccentColor(AccentColor.CUSTOM)
                    com.umutk.pulse.extras.lucid.AlarmApplication.contextOrNull?.let { com.umutk.pulse.extras.lucid.widget.WidgetUpdater.updateAllWidgets(it) }
                }
            }
        )
    }

    if (showBackgroundPicker) {
        CustomColorPickerDialog(
            initialColor =
                if (backgroundPalette == BackgroundPalette.CUSTOM) {
                    backgroundCustomArgb
                } else {
                    backgroundPalette.argb
                },
            onDismiss = { showBackgroundPicker = false },
            onConfirm = { argb ->
                showBackgroundPicker = false

                scope.launch { settingsDataStore.setBackgroundCustomColor(argb) }
            }
        )
    }

    if (showNavBarPicker) {
        CustomColorPickerDialog(
            initialColor = if (navBarColor != 0L && navBarColor != 0xFF2C2D35L && navBarColor != 0xFF2D2D2EL && navBarColor != 0xFF181920L) {
                navBarColor
            } else {
                if (isLight) 0xFFFFFFFFL else 0xFF2C2D35L
            },
            onDismiss = { showNavBarPicker = false },
            onConfirm = { argb ->
                showNavBarPicker = false
                scope.launch { settingsDataStore.setNavBarColor(argb) }
            }
        )
    }

    if (showSettingsCardPicker) {
        CustomColorPickerDialog(
            initialColor = if (settingsCardColor != 0L) {
                settingsCardColor
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow.toArgb().toLong() and 0xFFFFFFFFL
            },
            onDismiss = { showSettingsCardPicker = false },
            onConfirm = { argb ->
                showSettingsCardPicker = false
                scope.launch { settingsDataStore.setSettingsCardColor(argb) }
            }
        )
    }

    if (showAlarmCardPicker) {
        CustomColorPickerDialog(
            initialColor = if (alarmCardColor != 0L) {
                alarmCardColor
            } else if (isLight) {
                0xFFFFFFFFL
            } else {
                MaterialTheme.colorScheme.surfaceVariant.toArgb().toLong() and 0xFFFFFFFFL
            },
            onDismiss = { showAlarmCardPicker = false },
            onConfirm = { argb ->
                showAlarmCardPicker = false
                scope.launch { settingsDataStore.setAlarmCardColor(argb) }
            }
        )
    }

    if (showWorldClockCardPicker) {
        CustomColorPickerDialog(
            initialColor = if (worldClockCardColor != 0L) {
                worldClockCardColor
            } else if (isLight) {
                0xFFFFFFFFL
            } else {
                MaterialTheme.colorScheme.surfaceVariant.toArgb().toLong() and 0xFFFFFFFFL
            },
            onDismiss = { showWorldClockCardPicker = false },
            onConfirm = { argb ->
                showWorldClockCardPicker = false
                scope.launch { settingsDataStore.setWorldClockCardColor(argb) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatchGrid(
    selectedArgb: Long,
    defaultColor: Color,
    onSelectPreset: (Long) -> Unit,
    onChooseCustom: () -> Unit
) {
    val isCustom = selectedArgb != 0L
    val selectedPreset = if (isCustom) {
        AccentColor.entries.firstOrNull {
            it != AccentColor.CUSTOM && it.argb == selectedArgb
        }
    } else {
        null
    }
    val customSelected = isCustom && selectedPreset == null
    val customSwatchColor = if (customSelected) {
        Color(selectedArgb)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PaletteSwatch(
            color = defaultColor,
            selected = !isCustom,
            contentDescription = ls(R.string.lucid_color_default)
        ) {
            onSelectPreset(0L)
        }
        AccentColor.entries.forEach { accent ->
            if (accent == AccentColor.CUSTOM) return@forEach
            PaletteSwatch(
                color = accent.toColor(),
                selected = selectedPreset == accent,
                contentDescription = accent.label
            ) {
                onSelectPreset(accent.argb)
            }
        }
        PaletteSwatch(
            color = customSwatchColor,
            selected = customSelected,
            contentDescription = ls(R.string.lucid_appearance_custom_color),
            showPlus = !customSelected,
            onClick = onChooseCustom
        )
    }
}

@Composable
private fun PaletteSwatch(
    color: Color,
    selected: Boolean,
    contentDescription: String,
    showPlus: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(color)
            .then(
                if (selected) {
                    Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = contentDescription,
                tint = onColorFor(color)
            )
        } else if (showPlus) {
            Text(
                text = "+",
                color = onColorFor(color),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
internal fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}
