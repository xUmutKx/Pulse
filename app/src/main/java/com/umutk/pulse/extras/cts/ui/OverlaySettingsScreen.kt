/*
 * Copyright (C) 2025 AKS-Labs
 */

package com.umutk.pulse.extras.cts.ui

import kotlinx.coroutines.launch

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.umutk.pulse.R
import com.umutk.pulse.extras.cts.CircleToSearchAccessibilityService
import com.umutk.pulse.extras.cts.data.*
import com.umutk.pulse.extras.cts.isAccessibilityServiceEnabled
import com.umutk.pulse.extras.cts.ui.components.UnifiedSearchMethodSelector
import com.umutk.pulse.extras.cts.ui.wobblepulldown.WobbleHaptics
import com.umutk.pulse.extras.cts.ui.wobblepulldown.liquidRipple
import com.umutk.pulse.extras.cts.utils.UIPreferences
import androidx.core.app.ActivityOptionsCompat

private const val NAV_TRANSITION_MS = 320
private val NavEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** Scalloped (10-lobe) badge shape used by the dev-card monogram, mirroring the
 *  original Canvas geometry so the avatar keeps the same silhouette. The optional
 *  [rotationDegrees] lets the silhouette spin without rotating the photo inside. */
private class ScallopedBadgeShape(private val rotationDegrees: Float = 0f) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val lobes = 10
        val ampFraction = 0.07f
        val samples = 240
        val r = size.minDimension / 2f
        val amp = r * ampFraction
        val spin = Math.toRadians(rotationDegrees.toDouble())
        val path = Path()
        for (i in 0 until samples) {
            val t = (i * 2.0 * PI) / samples
            val rr = r - amp + amp * cos(lobes * t).toFloat()
            val angle = t + spin
            val px = size.width / 2f + rr * cos(angle).toFloat()
            val py = size.height / 2f + rr * sin(angle).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        return Outline.Generic(path)
    }
}

private const val DEV_MORE_APPS_URL = "https://play.google.com/store/apps/dev?id=5379443231912092235"
private const val DEV_EMAIL_URL = "mailto:akslabs.tech@gmail.com"

private sealed class SettingsPage {
    object Root : SettingsPage()
    object Shots : SettingsPage()
    object Triggers : SettingsPage()
    object Zones : SettingsPage()
    object Search : SettingsPage()
    object General : SettingsPage()
}

private fun SettingsPage.order(): Int = when (this) {
    SettingsPage.Root -> 0
    SettingsPage.Shots -> 1
    SettingsPage.Triggers -> 1
    SettingsPage.Zones -> 2
    SettingsPage.Search -> 3
    SettingsPage.General -> 4
}

private fun settingsPageFromName(name: String?): SettingsPage? = when (name) {
    "shots" -> SettingsPage.Shots
    "triggers" -> SettingsPage.Triggers
    "zones" -> SettingsPage.Zones
    "search" -> SettingsPage.Search
    "general" -> SettingsPage.General
    else -> null
}

@Stable
private class OverlaySettingsState(context: Context) {
    private val configManager = OverlayConfigurationManager(context)
    private val appPrefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

    val uiPreferences = UIPreferences(context)
    val isAccessibilityOn = isAccessibilityServiceEnabled(context)

    private val _config = mutableStateOf(configManager.getConfig())
    val config: OverlayConfig get() = _config.value
    fun updateConfig(newConfig: OverlayConfig) {
        _config.value = newConfig
        configManager.saveConfig(newConfig)
        // Direct refresh: don't rely solely on the SharedPreferences listener,
        // some devices delay it — poke the running service so changes apply live.
        CircleToSearchAccessibilityService.instance?.refreshOverlays()
    }

    private val _bubbleEnabled = mutableStateOf(appPrefs.getBoolean("bubble_enabled", false))
    val bubbleEnabled: Boolean get() = _bubbleEnabled.value
    fun setBubbleEnabled(enabled: Boolean) {
        _bubbleEnabled.value = enabled
        appPrefs.edit().putBoolean("bubble_enabled", enabled).apply()
    }

    private val _hwTriggers = mutableStateOf(
        HW_TRIGGER_KEYS.associateWith { appPrefs.getBoolean(it, false) }
    )
    val hwTriggers: Map<String, Boolean> get() = _hwTriggers.value
    fun setTrigger(key: String, enabled: Boolean) {
        _hwTriggers.value = _hwTriggers.value + (key to enabled)
        appPrefs.edit().putBoolean(key, enabled).apply()
    }

    companion object {
        val HW_TRIGGER_KEYS = listOf(
            "trigger_double_vol_up",
            "trigger_double_vol_down",
            "trigger_long_vol_up",
            "trigger_long_vol_down",
            "trigger_vol_up_down"
        )
    }
}

@Composable
fun OverlaySettingsScreen(
    onBack: () -> Unit,
    initialPage: String? = null
) {
    val context = LocalContext.current
    val state = remember { OverlaySettingsState(context) }
    val backStack = remember {
        val startPage = settingsPageFromName(initialPage)
        if (startPage != null) {
            // Deep link (e.g. "Custom overlay" row): start directly on the target
            // page — back from it returns home, not to the settings root.
            mutableStateListOf<SettingsPage>(startPage)
        } else {
            mutableStateListOf<SettingsPage>(SettingsPage.Root)
        }
    }
    val pop: () -> Unit = {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) else onBack()
    }

    androidx.activity.compose.BackHandler {
        if (backStack.size > 1) pop() else onBack()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        AnimatedContent(
            targetState = backStack.last(),
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                val forward = targetState.order() > initialState.order()
                if (forward) {
                    (slideInHorizontally(tween(NAV_TRANSITION_MS, easing = NavEasing)) { it } +
                            fadeIn(tween(240)))
                        .togetherWith(
                            slideOutHorizontally(tween(NAV_TRANSITION_MS, easing = NavEasing)) { -it } +
                                    fadeOut(tween(200))
                        )
                } else {
                    (slideInHorizontally(tween(NAV_TRANSITION_MS, easing = NavEasing)) { -it } +
                            fadeIn(tween(240)))
                        .togetherWith(
                            slideOutHorizontally(tween(NAV_TRANSITION_MS, easing = NavEasing)) { it } +
                                    fadeOut(tween(200))
                        )
                }
            },
            label = "settingsNav"
        ) { page ->
            when (page) {
                SettingsPage.Root -> SettingsRootScreen(
                    state = state,
                    onBack = onBack,
                    onNavigate = { backStack.add(it) }
                )
                SettingsPage.Shots -> ShotsSettingsScreen(onBack = pop)
                SettingsPage.Triggers -> TriggersSettingsScreen(state = state, onBack = pop)
                SettingsPage.Zones -> ZonesSettingsScreen(state = state, onBack = pop)
                SettingsPage.Search -> SearchSettingsScreen(state = state, onBack = pop)
                SettingsPage.General -> GeneralSettingsScreen(onBack = pop)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsDetailScaffold(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cts_cd_back)
                        )
                    }
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            content = content
        )
    }
}

@Composable
private fun SettingsRootScreen(
    state: OverlaySettingsState,
    onBack: () -> Unit,
    onNavigate: (SettingsPage) -> Unit
) {
    val context = LocalContext.current
    SettingsDetailScaffold(
        title = stringResource(R.string.cts_title_settings),
        onBack = onBack
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(28.dp))) {
            SettingsLinkRow(Icons.Outlined.Screenshot, com.umutk.pulse.tr("Screenshots", "Ekran görüntüleri"),
                com.umutk.pulse.tr("Toolbar, in place of Samsung's", "Araç çubuğu, Samsung'unkinin yerine")) { onNavigate(SettingsPage.Shots) }
        }
        Spacer(modifier = Modifier.height(12.dp))

        // Multi-search preloading lives directly on this screen: which engines
        // load their result tabs automatically and which wait for a manual load.
        var preloadExpanded by remember { mutableStateOf(false) }
        val preloadArrowRotation by animateFloatAsState(
            if (preloadExpanded) 180f else 0f,
            label = "preloadArrow",
        )
        var preloadMap by remember {
            mutableStateOf(
                SearchEngine.values().associateWith { state.uiPreferences.isPreloadEnabled(it) },
            )
        }

        // Rearrange tabs — M3 expressive expandable settings rows: each header toggles
        // its section and the arrow flips; expanded shows the favicon chips (preload)
        // or BOTH tab strips (multi-search engines + Web-search engines). The group is
        // drawn with a background shape instead of a clipping Surface so dragged chips
        // stay visible outside its bounds.
        var tabReorderExpanded by remember { mutableStateOf(false) }
        val arrowRotation by animateFloatAsState(if (tabReorderExpanded) 180f else 0f, label = "rearrangeArrow")
        val imageOrder = remember {
            val all = SearchEngine.values()
            val preferred = state.uiPreferences.getSearchEngineOrder()?.split(",")?.mapNotNull { name ->
                all.find { it.name == name }
            } ?: emptyList()
            (preferred + all.filter { !preferred.contains(it) }).toMutableStateList()
        }
        val webOrder = remember {
            val all = PrivacySearchEngine.values()
            val preferred = state.uiPreferences.getWebEngineOrder()?.split(",")?.mapNotNull { name ->
                all.find { it.name == name }
            } ?: emptyList()
            (preferred + all.filter { !preferred.contains(it) }).toMutableStateList()
        }
        LaunchedEffect(imageOrder.toList()) {
            state.uiPreferences.setSearchEngineOrder(imageOrder.joinToString(",") { it.name })
        }
        LaunchedEffect(webOrder.toList()) {
            state.uiPreferences.setWebEngineOrder(webOrder.joinToString(",") { it.name })
        }

        // Set custom prompt — one expandable row grouping the per-engine AI prompts
        // (Duck.ai / Brave Leo). Read once per circle when the payload is built:
        // edits apply from the next circle onward.
        var aiPromptExpanded by remember { mutableStateOf(false) }
        val aiPromptArrowRotation by animateFloatAsState(
            if (aiPromptExpanded) 180f else 0f,
            label = "aiPromptArrow",
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(28.dp)),
        ) {
            SettingsItemRow(
                icon = { PreloadSpinnerGlyph() },
                title = stringResource(R.string.cts_settings_preload_title),
                subtitle = stringResource(R.string.cts_settings_preload_subtitle),
                arrowRotation = preloadArrowRotation,
                onClick = { preloadExpanded = !preloadExpanded },
            )
            AnimatedVisibility(visible = preloadExpanded) {
                // Six engines overflow a phone width — scroll horizontally instead
                // of squeezing the favicons.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SearchEngine.values().forEach { engine ->
                        EnginePreloadChip(
                            engine = engine,
                            enabled = preloadMap[engine] ?: true,
                            onToggle = { on ->
                                state.uiPreferences.setPreloadEnabled(engine, on)
                                preloadMap = preloadMap + (engine to on)
                            },
                        )
                    }
                }
            }
            SettingsGroupDivider()
            SettingsItemRow(
                icon = {
                    Icon(
                        imageVector = Icons.Default.DragIndicator,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                },
                title = stringResource(R.string.cts_settings_rearrange_tabs_title),
                subtitle = stringResource(R.string.cts_settings_rearrange_tabs_subtitle),
                arrowRotation = arrowRotation,
                onClick = { tabReorderExpanded = !tabReorderExpanded },
            )
            AnimatedVisibility(visible = tabReorderExpanded) {
                Column {
                    Text(
                        text = stringResource(R.string.cts_settings_tabs_section_multi),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 64.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
                    )
                    EngineOrderChipsRow(
                        imageOrder,
                        { it.getDisplayName(context) },
                        { it.iconRes },
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.cts_settings_tabs_section_web),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 64.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
                    )
                    EngineOrderChipsRow(
                        webOrder,
                        { it.getDisplayName(context) },
                        { it.iconRes },
                    )
                    // which sources are on, which one opens first, and how long the strip of the others stays
                    var webOff by remember { mutableStateOf(state.uiPreferences.getWebEnginesOff()) }
                    var webDef by remember { mutableStateOf(state.uiPreferences.getWebDefault()) }
                    var othersSec by remember { mutableStateOf(state.uiPreferences.getOthersSeconds().toFloat()) }
                    Spacer(modifier = Modifier.height(8.dp))
                    webOrder.forEach { e ->
                        Row(
                            Modifier.fillMaxWidth().clickable { webDef = e.name; state.uiPreferences.setWebDefault(e.name) }.padding(start = 56.dp, end = 16.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = webDef == e.name, onClick = { webDef = e.name; state.uiPreferences.setWebDefault(e.name) })
                            Text(e.getDisplayName(context), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Switch(
                                checked = e.name !in webOff || e.name == webDef,
                                onCheckedChange = { on -> webOff = if (on) webOff - e.name else webOff + e.name; state.uiPreferences.setWebEnginesOff(webOff) },
                            )
                        }
                    }
                    var othersOn by remember { mutableStateOf(state.uiPreferences.getOthersOn()) }
                    Row(Modifier.fillMaxWidth().clickable { othersOn = !othersOn; state.uiPreferences.setOthersOn(othersOn) }.padding(start = 64.dp, end = 16.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(com.umutk.pulse.tr("Other sources at the bottom", "Altta diğer kaynaklar"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Switch(checked = othersOn, onCheckedChange = { othersOn = it; state.uiPreferences.setOthersOn(it) })
                    }
                    Text(
                        com.umutk.pulse.tr("Other sources strip", "Diğer kaynaklar şeridi") + ": " + (if (othersSec.toInt() == 0) com.umutk.pulse.tr("stays", "kalır") else "${othersSec.toInt()} s"),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 64.dp, top = 8.dp),
                    )
                    Slider(
                        value = othersSec, onValueChange = { othersSec = it }, valueRange = 0f..30f, steps = 29,
                        onValueChangeFinished = { state.uiPreferences.setOthersSeconds(othersSec.toInt()) },
                        modifier = Modifier.padding(start = 56.dp, end = 16.dp),
                    )
                }
            }

            // Set custom prompt — one expandable row grouping the per-engine AI
            // prompts (Duck.ai / Brave Leo), so the section explains itself.
            // Generated from the engine list so future AI engines pick this up free.
            SettingsGroupDivider()
            SettingsItemRow(
                icon = {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                },
                title = stringResource(R.string.cts_settings_ai_prompt_title),
                subtitle = stringResource(R.string.cts_ai_prompt_subtitle),
                arrowRotation = aiPromptArrowRotation,
                onClick = { aiPromptExpanded = !aiPromptExpanded },
            )
            AnimatedVisibility(visible = aiPromptExpanded) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SearchEngine.values().filter { it.aiChatUrl != null }.forEach { engine ->
                        var enginePrompt by remember(engine) {
                            mutableStateOf(state.uiPreferences.getAiPrompt(engine))
                        }
                        OutlinedTextField(
                            value = enginePrompt,
                            onValueChange = { value ->
                                enginePrompt = value
                                state.uiPreferences.setAiPrompt(engine, value)
                            },
                            label = { Text(stringResource(R.string.cts_ai_prompt_engine_title, stringResource(engine.displayNameRes))) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Version footer: read live from PackageManager, so it always reflects the
        // installed build — no manual updates needed.
        val versionName = remember(context) {
            runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }.getOrNull().orEmpty()
        }
        val versionCode = remember(context) {
            runCatching {
                androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(
                    context.packageManager.getPackageInfo(context.packageName, 0),
                )
            }.getOrNull() ?: 0L
        }
        Text(
            text = "Circle to Search v$versionName ($versionCode)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }

}

/** One engine favicon acting as a switch: tap toggles preloading. On chips
 *  show the full-color favicon; off chips desaturate, dim and shrink it. */
@Composable
private fun EnginePreloadChip(
    engine: SearchEngine,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val chipScale by animateFloatAsState(if (enabled) 1f else 0.78f, label = "preloadChipScale")
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onToggle(!enabled) }
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Image(
            painter = painterResource(engine.iconRes),
            contentDescription =
                "${engine.getDisplayName(context)} — " +
                stringResource(if (enabled) R.string.cts_preload_sub_on else R.string.cts_preload_sub_off),
            modifier = Modifier
                .size(44.dp)
                .graphicsLayer {
                    scaleX = chipScale
                    scaleY = chipScale
                    alpha = if (enabled) 1f else 0.45f
                },
            colorFilter = if (enabled) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = engine.getDisplayName(context),
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            },
        )
    }
}

@Composable
private fun TriggersSettingsScreen(
    state: OverlaySettingsState,
    onBack: () -> Unit
) {
    val config = state.config
    val context = LocalContext.current
    SettingsDetailScaffold(
        title = stringResource(R.string.cts_triggers_card_title),
        onBack = onBack
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        SettingsSectionHeader(title = stringResource(R.string.cts_section_launch_methods))
        SettingsGroup {
            SettingsToggleItem(
                title = stringResource(R.string.cts_trigger_statusbar_title),
                subtitle = stringResource(R.string.cts_trigger_statusbar_subtitle),
                icon = Icons.Default.Layers,
                checked = config.isEnabled,
                onCheckedChange = { state.updateConfig(config.copy(isEnabled = it)) }
            )
            SettingsGroupDivider()
            SettingsToggleItem(
                title = stringResource(R.string.cts_label_floating_bubble),
                subtitle = stringResource(R.string.cts_trigger_bubble_subtitle),
                icon = Icons.Default.TouchApp,
                checked = state.bubbleEnabled,
                onCheckedChange = { state.setBubbleEnabled(it) }
            )
            SettingsGroupDivider()
            SettingsInfoRow(
                icon = Icons.Default.Widgets,
                title = stringResource(R.string.cts_trigger_qs_title),
                subtitle = stringResource(R.string.cts_trigger_qs_subtitle)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        SettingsSectionHeader(title = stringResource(R.string.cts_section_hardware_buttons))
        if (!state.isAccessibilityOn) {
            Text(
                text = stringResource(R.string.cts_trigger_hw_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        SettingsGroup {
            SettingsToggleItem(
                title = stringResource(R.string.cts_trigger_double_vol_up_title),
                subtitle = stringResource(R.string.cts_trigger_hw_vol_subtitle),
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                checked = state.hwTriggers["trigger_double_vol_up"] ?: false,
                onCheckedChange = { state.setTrigger("trigger_double_vol_up", it) }
            )
            SettingsGroupDivider()
            SettingsToggleItem(
                title = stringResource(R.string.cts_trigger_double_vol_down_title),
                subtitle = stringResource(R.string.cts_trigger_hw_vol_subtitle),
                icon = Icons.AutoMirrored.Filled.VolumeDown,
                checked = state.hwTriggers["trigger_double_vol_down"] ?: false,
                onCheckedChange = { state.setTrigger("trigger_double_vol_down", it) }
            )
            SettingsGroupDivider()
            SettingsToggleItem(
                title = stringResource(R.string.cts_trigger_long_vol_up_title),
                subtitle = stringResource(R.string.cts_trigger_hw_long_subtitle),
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                checked = state.hwTriggers["trigger_long_vol_up"] ?: false,
                onCheckedChange = { state.setTrigger("trigger_long_vol_up", it) }
            )
            SettingsGroupDivider()
            SettingsToggleItem(
                title = stringResource(R.string.cts_trigger_long_vol_down_title),
                subtitle = stringResource(R.string.cts_trigger_hw_long_subtitle),
                icon = Icons.AutoMirrored.Filled.VolumeDown,
                checked = state.hwTriggers["trigger_long_vol_down"] ?: false,
                onCheckedChange = { state.setTrigger("trigger_long_vol_down", it) }
            )
            SettingsGroupDivider()
            SettingsToggleItem(
                title = stringResource(R.string.cts_trigger_vol_up_down_title),
                subtitle = stringResource(R.string.cts_trigger_hw_subtitle),
                icon = Icons.Default.Add,
                checked = state.hwTriggers["trigger_vol_up_down"] ?: false,
                onCheckedChange = { state.setTrigger("trigger_vol_up_down", it) }
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

/** Screenshots: Pulse's toolbar after a capture and, with root, its place instead of Samsung's; on its own page so it is found at once. */
@Composable
private fun ShotsSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val sp = remember { context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE) }
    var shotBar by remember { mutableStateOf(com.umutk.pulse.extras.cts.ShotBar.enabled(context)) }
    var effect by remember { mutableStateOf(com.umutk.pulse.extras.cts.ShotBar.effect(context)) }
    var shareDel by remember { mutableStateOf(com.umutk.pulse.extras.cts.ShotBar.shareDeletes(context)) }
    var shotTake by remember { mutableStateOf(com.umutk.pulse.extras.cts.ShotTakeover.on(context)) }
    var shotNote by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    SettingsDetailScaffold(title = com.umutk.pulse.tr("Screenshots", "Ekran görüntüleri"), onBack = onBack) {
        Spacer(modifier = Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(28.dp))) {
            SettingsToggleItem(
                title = com.umutk.pulse.tr("In place of Samsung's toolbar (root)", "Samsung'un çubuğunun yerine (root)"),
                subtitle = shotNote.ifEmpty { com.umutk.pulse.tr("Preview, capture effect, long capture", "Önizleme, yakalama efekti, uzun yakalama") },
                icon = Icons.Outlined.Screenshot,
                checked = shotTake,
                onCheckedChange = { v -> if (!working) { working = true; scope.launch {
                    val r = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.umutk.pulse.extras.cts.ShotTakeover.set(context, v) }
                    working = false
                    shotNote = r.note.orEmpty()
                    if (r.ok) { shotTake = v; shotBar = com.umutk.pulse.extras.cts.ShotBar.enabled(context) }
                } } }
            )
            SettingsGroupDivider()
            SettingsToggleItem(
                title = com.umutk.pulse.tr("Screenshot toolbar", "Ekran görüntüsü çubuğu"),
                subtitle = com.umutk.pulse.tr("Long capture, edit, share, delete", "Uzun yakalama, düzenle, paylaş, sil"),
                icon = Icons.Outlined.Screenshot,
                checked = shotBar,
                onCheckedChange = { shotBar = it; sp.edit().putBoolean(com.umutk.pulse.extras.cts.ShotBar.PREF, it).apply() }
            )
            ShotBarPreview(shotBar)
            SettingsGroupDivider()
            SettingsToggleItem(
                title = com.umutk.pulse.tr("Capture effect", "Yakalama efekti"),
                subtitle = com.umutk.pulse.tr("Flash and shrink", "Parlama ve küçülme"),
                icon = Icons.Outlined.Screenshot,
                checked = effect,
                onCheckedChange = { effect = it; sp.edit().putBoolean(com.umutk.pulse.extras.cts.ShotBar.EFFECT, it).apply() }
            )
            SettingsGroupDivider()
            SettingsToggleItem(
                title = com.umutk.pulse.tr("Delete after sharing", "Paylaştıktan sonra sil"),
                subtitle = com.umutk.pulse.tr("The shared screenshot is not kept", "Paylaşılan görüntü saklanmaz"),
                icon = Icons.Outlined.Screenshot,
                checked = shareDel,
                onCheckedChange = { shareDel = it; sp.edit().putBoolean(com.umutk.pulse.extras.cts.ShotBar.SHARE_DEL, it).apply() }
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun ZonesSettingsScreen(
    state: OverlaySettingsState,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val config = state.config
    val overlayPalette = rememberOverlayPalette(context)

    // Overlay strips can only render while the accessibility service is running.
    // Re-check on resume so enabling the service elsewhere updates this screen.
    var a11yOn by remember { mutableStateOf(isAccessibilityServiceEnabled(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                a11yOn = isAccessibilityServiceEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Clear the editing preview when leaving the screen (deep-link back goes
    // straight home, so no later screen reset can happen).
    DisposableEffect(Unit) {
        onDispose {
            val cfg = state.config
            if (cfg.previewVisible || cfg.activeSegmentIndex != -1) {
                state.updateConfig(cfg.copy(previewVisible = false, activeSegmentIndex = -1))
            }
        }
    }

    SettingsDetailScaffold(
        title = stringResource(R.string.cts_settings_cat_zones),
        onBack = onBack,
        actions = {
            IconButton(onClick = { state.updateConfig(OverlayConfig()) }) {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.cts_cd_reset))
            }
        }
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        if (!a11yOn) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.cts_overlay_a11y_off_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = stringResource(R.string.cts_overlay_a11y_off_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    TextButton(onClick = {
                        com.umutk.pulse.features.A11yRepair.enableOrOpen(context, "com.umutk.pulse.extras.cts.CircleToSearchAccessibilityService")
                    }) {
                        Text(stringResource(R.string.cts_overlay_a11y_off_enable))
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsSectionHeader(title = stringResource(R.string.cts_section_overlays))
            TextButton(onClick = {
                val currentSegments = config.segments.toMutableList()
                currentSegments.add(OverlaySegment(xOffset = 300))
                state.updateConfig(config.copy(segments = currentSegments))
            }) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.cts_btn_add_overlay))
            }
        }

        if (config.segments.isEmpty()) {
            Text(
                text = stringResource(R.string.cts_label_no_overlays),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        config.segments.forEachIndexed { index, segment ->
            SegmentEditorItem(
                index = index,
                segment = segment,
                overlayPalette = overlayPalette,
                isExpanded = config.activeSegmentIndex == index,
                onExpandToggle = {
                    val nextIndex = if (config.activeSegmentIndex == index) -1 else index
                    // While a segment editor is open, force the real overlay strips
                    // visible so position/size changes can be seen live.
                    state.updateConfig(config.copy(activeSegmentIndex = nextIndex, previewVisible = nextIndex != -1))
                },
                onUpdate = { updatedSegment ->
                    val newSegments = config.segments.toMutableList()
                    newSegments[index] = updatedSegment
                    state.updateConfig(config.copy(segments = newSegments))
                },
                onDelete = {
                    val newSegments = config.segments.toMutableList()
                    newSegments.removeAt(index)
                    val nextActiveIndex = if (config.activeSegmentIndex == index) -1
                    else if (config.activeSegmentIndex > index) config.activeSegmentIndex - 1
                    else config.activeSegmentIndex
                    state.updateConfig(config.copy(segments = newSegments, activeSegmentIndex = nextActiveIndex, previewVisible = nextActiveIndex != -1))
                }
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))
        SettingsSectionHeader(title = stringResource(R.string.cts_section_behavior))
        SettingsGroup {
            SettingsToggleItem(
                title = stringResource(R.string.cts_overlay_setting_landscape_title),
                subtitle = stringResource(R.string.cts_overlay_setting_landscape_subtitle),
                icon = Icons.Default.ScreenRotation,
                checked = config.isEnabledInLandscape,
                onCheckedChange = { state.updateConfig(config.copy(isEnabledInLandscape = it)) }
            )
            SettingsGroupDivider()
            SettingsToggleItem(
                title = stringResource(R.string.cts_overlay_setting_show_title),
                subtitle = stringResource(R.string.cts_overlay_setting_show_subtitle),
                icon = Icons.Default.Visibility,
                checked = config.isVisible,
                onCheckedChange = { state.updateConfig(config.copy(isVisible = it)) }
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SearchSettingsScreen(
    state: OverlaySettingsState,
    onBack: () -> Unit
) {
    SettingsDetailScaffold(
        title = stringResource(R.string.cts_settings_cat_search),
        onBack = onBack
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        SettingsGroup {
            Column(modifier = Modifier.padding(16.dp)) {
                UnifiedSearchMethodSelector(uiPreferences = state.uiPreferences)
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.cts_info_lens_needs_google),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun GeneralSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    SettingsDetailScaffold(
        title = stringResource(R.string.cts_general),
        onBack = onBack
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        SettingsGroup {
            SettingsLinkRow(
                icon = Icons.Default.Translate,
                title = stringResource(R.string.cts_label_translator_title),
                subtitle = stringResource(R.string.cts_label_translator_subtitle),
                onClick = {
                    // the translator app that is installed, else Google Translate in the browser
                    val app = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.translate")
                    runCatching { context.startActivity(app ?: Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://translate.google.com"))) }
                }
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

/** A settings row item inside a group: tonal 32dp icon tile (rendering the
 *  [icon] glyph slot), title + supporting text and a rotating chevron — tap
 *  toggles the row's expandable section. */
@Composable
private fun SettingsItemRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    arrowRotation: Float,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.rotate(arrowRotation),
        )
    }
}

/** Static activity-spinner glyph for the preload row: 6 primary-tinted
 *  round-capped dashes fading clockwise from the head at 12 o'clock. The color
 *  is hoisted out of the Canvas — composable reads are illegal inside DrawScope. */
@Composable
private fun PreloadSpinnerGlyph() {
    val primaryColor = MaterialTheme.colorScheme.primary
    Canvas(modifier = Modifier.size(20.dp)) {
        val dashCount = 8
        val strokeWidth = 2.dp.toPx()
        val outerRadius = size.minDimension / 2f - strokeWidth / 2f
        val innerRadius = outerRadius - 4.5.dp.toPx()
        for (i in 0 until dashCount) {
            val angle = Math.toRadians(i * (360.0 / dashCount) - 90.0)
            val dirX = cos(angle).toFloat()
            val dirY = sin(angle).toFloat()
            drawLine(
                color = primaryColor.copy(alpha = 0.15f + 0.85f * (1f - i / dashCount.toFloat())),
                start = Offset(center.x + innerRadius * dirX, center.y + innerRadius * dirY),
                end = Offset(center.x + outerRadius * dirX, center.y + outerRadius * dirY),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun SettingsGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsGroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 64.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f),
    )
}

@Composable
private fun SettingsCategoryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = iconTint
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
    }
}

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    SettingsCategoryRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        iconTint = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SettingsInfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsValueRow(
    icon: ImageVector,
    title: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SegmentEditorItem(
    index: Int,
    segment: OverlaySegment,
    overlayPalette: List<Color>,
    isExpanded: Boolean,
    onExpandToggle: () -> Unit,
    onUpdate: (OverlaySegment) -> Unit,
    onDelete: () -> Unit
) {
    var showGestureDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    
    // Get screen dimensions for sliders
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.toFloat() * 3 // Rough dp to px. 
    val screenHeight = configuration.screenHeightDp.toFloat() * 3
    // Use actual resource metrics if possible, but LocalConfiguration is easiest in Compose. 
    // To be safer and strictly follow "screen boundaries", we can clamp. 
    // But since pixels vary by density, let's allow a generous but bounded range based on config.
    // 3.0 density is common (XXHDPI). 
    // We will just use a reasonably high cap matching probable max resolution (e.g. 1440p width -> ~1500, height -> ~3000)
    // Actually, user said "limit sliders to screen boundaries".
    // I should probably pass exact screen metrics from MainActivity or Context.
    val metrics = LocalContext.current.resources.displayMetrics
    val maxWidth = metrics.widthPixels.toFloat()
    val maxHeight = metrics.heightPixels.toFloat()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha=0.3f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onExpandToggle() }
            ) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = null,
                    tint = overlayPalette[index % overlayPalette.size],
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.cts_label_overlay_number, index + 1), fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.weight(1f))
                
                IconButton(onClick = onDelete) {
                     Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cts_cd_delete), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
                Icon(
                    if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null
                )
            }
            
            if (isExpanded) {
                Spacer(modifier = Modifier.height(16.dp))
                
                // Dimensions Sliders - Limited to Screen
                // Dimensions Sliders - Limited to Screen
                // Only Height is discrete (10px steps) per user request
                
                Text(stringResource(R.string.cts_label_x_position, segment.xOffset), style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = segment.xOffset.toFloat().coerceIn(0f, maxWidth),
                    onValueChange = { onUpdate(segment.copy(xOffset = it.toInt())) },
                    valueRange = 0f..maxWidth
                )
                
                Text(stringResource(R.string.cts_label_y_position, segment.yOffset), style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = segment.yOffset.toFloat().coerceIn(0f, maxHeight),
                    onValueChange = { onUpdate(segment.copy(yOffset = it.toInt())) },
                    valueRange = 0f..maxHeight
                )
                
                Text(stringResource(R.string.cts_label_width, segment.width), style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = segment.width.toFloat().coerceIn(10f, maxWidth),
                    onValueChange = { onUpdate(segment.copy(width = it.toInt())) },
                    valueRange = 10f..maxWidth
                )
                
                Text(stringResource(R.string.cts_label_height, segment.height), style = MaterialTheme.typography.labelMedium)
                val hRange = 10f..3000f
                val hSteps = ((hRange.endInclusive - hRange.start) / 10).toInt() - 1
                Slider(
                    value = segment.height.toFloat().coerceIn(10f, maxHeight),
                    onValueChange = { onUpdate(segment.copy(height = it.toInt())) },
                    valueRange = 10f..maxHeight
                )

                
                Spacer(modifier = Modifier.height(16.dp))
                Divider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=0.1f))
                Spacer(modifier = Modifier.height(12.dp))
                
                // Gestures
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { showGestureDialog = true },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                         Text(stringResource(R.string.cts_section_gestures), fontWeight = FontWeight.Bold)
                         Text(stringResource(R.string.cts_gestures_subtitle), style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ArrowForwardIos, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Gesture Summary (first 2 non-none)
                Column {
                    segment.gestures.entries.filter { it.value != ActionType.NONE }.take(3).forEach {
                        Text(
                            "${it.key.getFriendlyName(context)}: ${it.value.getFriendlyName(context)}", 
                            style = MaterialTheme.typography.bodySmall, 
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
    
    if (showGestureDialog) {
        GestureConfigDialog(
            segment = segment,
            onDismiss = { showGestureDialog = false },
            onUpdate = onUpdate
        )
    }
}

@Composable
fun GestureConfigDialog(
    segment: OverlaySegment,
    onDismiss: () -> Unit,
    onUpdate: (OverlaySegment) -> Unit
) {
    var showAppPicker by remember { mutableStateOf<GestureType?>(null) }
    val context = LocalContext.current
    
    if (showAppPicker != null) {
        AppPickerDialog(
            onDismiss = { showAppPicker = null },
            onAppSelected = { pkg -> 
                 val gesture = showAppPicker!!
                 val newGestures = segment.gestures.toMutableMap()
                 newGestures[gesture] = ActionType.OPEN_APP
                 
                 val newData = segment.gestureData.toMutableMap()
                 newData[gesture] = pkg
                 
                 onUpdate(segment.copy(gestures = newGestures, gestureData = newData))
                 showAppPicker = null
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false) // Allow full width control
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp) // Screen padding
                .fillMaxHeight(0.85f)
        ) {
            Column(
                modifier = Modifier.padding(24.dp).verticalScroll(rememberScrollState())
            ) {
                Text(stringResource(R.string.cts_title_configure_gestures), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))
                
                GestureType.values().forEach { gesture ->
                    val currentAction = segment.gestures[gesture] ?: ActionType.NONE
                    var showPicker by remember { mutableStateOf(false) }
                    
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            gesture.getFriendlyName(context), 
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                        )
                        
                        Surface(
                            onClick = { showPicker = true },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val actionIcon = getActionIcon(currentAction)
                                Icon(actionIcon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.width(12.dp))
                                
                                var label = currentAction.getFriendlyName(context)
                                if (currentAction == ActionType.OPEN_APP) {
                                    val pkg = segment.gestureData[gesture]
                                    val appName = runCatching { 
                                        val info = context.packageManager.getApplicationInfo(pkg ?: "", 0)
                                        context.packageManager.getApplicationLabel(info).toString()
                                    }.getOrDefault(pkg ?: context.getString(R.string.cts_unknown_app))
                                    label = stringResource(R.string.cts_label_open_app, appName)
                                }
                                
                                Text(
                                    label, 
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1, 
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                
                                Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                            }
                        }
                    }

                    if (showPicker) {
                        ActionPickerDialog(
                            currentAction = currentAction,
                            onDismiss = { showPicker = false },
                            onActionSelected = { action ->
                                if (action == ActionType.OPEN_APP) {
                                    showAppPicker = gesture
                                } else {
                                    val newGestures = segment.gestures.toMutableMap()
                                    newGestures[gesture] = action
                                    onUpdate(segment.copy(gestures = newGestures))
                                }
                                showPicker = false
                            }
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(stringResource(R.string.cts_btn_close))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionPickerDialog(
    currentAction: ActionType,
    onDismiss: () -> Unit,
    onActionSelected: (ActionType) -> Unit
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .fillMaxHeight(0.8f)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(stringResource(R.string.cts_title_select_action), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))
                
                androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.weight(1f)) {
                    items(ActionType.values().size) { index ->
                        val action = ActionType.values()[index]
                        val isSelected = action == currentAction
                        
                        Surface(
                            onClick = { onActionSelected(action) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    getActionIcon(action), 
                                    contentDescription = null, 
                                    modifier = Modifier.size(24.dp),
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    action.getFriendlyName(context),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                if (isSelected) {
                                    Spacer(modifier = Modifier.weight(1f))
                                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.cts_btn_cancel))
                }
            }
        }
    }
}

fun getActionIcon(action: ActionType): ImageVector = when (action) {
    ActionType.NONE -> Icons.Default.Block
    ActionType.SCREENSHOT -> Icons.Default.Screenshot
    ActionType.FLASHLIGHT -> Icons.Default.FlashlightOn
    ActionType.HOME -> Icons.Default.Home
    ActionType.BACK -> Icons.Default.ArrowBack
    ActionType.RECENTS -> Icons.Default.History
    ActionType.LOCK_SCREEN -> Icons.Default.Lock
    ActionType.OPEN_NOTIFICATIONS -> Icons.Default.Notifications
    ActionType.OPEN_QUICK_SETTINGS -> Icons.Default.Settings
    ActionType.CTS_LENS -> Icons.Default.Search
    ActionType.CTS_MULTI -> Icons.Default.TravelExplore
    ActionType.SPLIT_SCREEN -> Icons.Default.VerticalSplit
    ActionType.OPEN_APP -> Icons.Default.Apps
    ActionType.SCROLL_TOP -> Icons.Default.VerticalAlignTop
    ActionType.SCROLL_BOTTOM -> Icons.Default.VerticalAlignBottom
    ActionType.SCREEN_OFF -> Icons.Default.PowerSettingsNew
    ActionType.CTS_AUTO -> Icons.Default.SettingsSuggest
    ActionType.TOGGLE_AUTO_ROTATE -> Icons.Default.ScreenRotation
    ActionType.MEDIA_PLAY_PAUSE -> Icons.Default.PlayArrow
    ActionType.MEDIA_NEXT -> Icons.Default.SkipNext
    ActionType.MEDIA_PREVIOUS -> Icons.Default.SkipPrevious
}

@Composable
fun AppPickerDialog(onDismiss: () -> Unit, onAppSelected: (String) -> Unit) {
    val context = LocalContext.current
    data class AppItem(val label: String, val packageName: String)
    
    // Full list
    var allApps by remember { mutableStateOf<List<AppItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    
    // Search
    var searchQuery by remember { mutableStateOf("") }
    
    // Filtered list
    val filteredApps = remember(allApps, searchQuery) {
        if (searchQuery.isEmpty()) allApps
        else allApps.filter { 
            it.label.contains(searchQuery, ignoreCase = true) || 
            it.packageName.contains(searchQuery, ignoreCase = true) 
        }
    }
    
    LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val pm = context.packageManager
            val allPackages = pm.getInstalledPackages(0)
            val list = allPackages.mapNotNull { pkg ->
                val intent = pm.getLaunchIntentForPackage(pkg.packageName)
                if (intent != null) {
                    val label = pkg.applicationInfo?.loadLabel(pm).toString()
                    AppItem(label, pkg.packageName)
                } else null
            }.sortedBy { it.label.lowercase() }
            
            allApps = list
            isLoading = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .fillMaxHeight(0.85f)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(stringResource(R.string.cts_title_select_app), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))
                
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.cts_hint_search_apps)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                if (isLoading) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                         CircularProgressIndicator()
                    }
                } else {
                    androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.weight(1f)) {
                        items(filteredApps.size) { index ->
                            val app = filteredApps[index]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onAppSelected(app.packageName) }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // App Icon using AndroidView for performance (avoids Bitmap conversion lag in Compose)
                                androidx.compose.ui.viewinterop.AndroidView(
                                    factory = { ctx ->
                                        android.widget.ImageView(ctx).apply {
                                            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                                        }
                                    },
                                    update = { imageView ->
                                        // Load icon
                                        try {
                                            val icon = context.packageManager.getApplicationIcon(app.packageName)
                                            imageView.setImageDrawable(icon)
                                        } catch (e: Exception) {
                                            imageView.setImageResource(android.R.drawable.sym_def_app_icon)
                                        }
                                    },
                                    modifier = Modifier.size(40.dp)
                                )
                                
                                Spacer(modifier = Modifier.width(16.dp))
                                
                                Column {
                                    Text(app.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                    Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Divider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha=0.5f))
                        }
                    }
                }
            }
        }
    }
}
@Composable
fun rememberOverlayPalette(context: Context): List<Color> {
    return remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(
                android.R.color.system_accent1_200,
                android.R.color.system_accent2_200,
                android.R.color.system_accent3_200,
                android.R.color.system_neutral1_200,
                android.R.color.system_neutral2_200
            ).map { 
                Color(ContextCompat.getColor(context, it))
            }
        } else {
            listOf(
                Color.Red,
                Color.Green,
                Color.Blue,
                Color.Yellow,
                Color.Magenta
            )
        }
    }
}

/** What the screenshot toolbar looks like, drawn as it is shown at the bottom of the screen (dimmed while it is off). */
@Composable
private fun ShotBarPreview(on: Boolean) {
    Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        Row(
            Modifier.alpha(if (on) 1f else 0.45f)
                .background(androidx.compose.ui.graphics.Color.Black, androidx.compose.foundation.shape.RoundedCornerShape(26.dp))
                .border(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f), androidx.compose.foundation.shape.RoundedCornerShape(26.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.padding(end = 6.dp).size(34.dp, 44.dp).background(androidx.compose.ui.graphics.Color(0xFF2A2A2A), androidx.compose.foundation.shape.RoundedCornerShape(8.dp)))
            listOf(R.drawable.ic_shot_scroll, R.drawable.ic_shot_edit, R.drawable.ic_shot_share, R.drawable.ic_shot_delete, R.drawable.ic_shot_close).forEach {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(it), null, Modifier.size(24.dp))
                }
            }
        }
    }
}
