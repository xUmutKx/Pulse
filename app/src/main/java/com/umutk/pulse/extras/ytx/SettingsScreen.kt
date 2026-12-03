package com.umutk.pulse.extras.ytx
import androidx.compose.ui.window.Dialog
import android.provider.DocumentsContract
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.Brush
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Search
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onSignedOut: () -> Unit,
    onAccountSwitched: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onCheckUpdate: () -> Unit = {},
) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile = Account.profile
    val scrollState = rememberScrollState()

    var cacheMessage by remember { mutableStateOf<String?>(null) }
    var activeFloatingSection by remember { mutableStateOf<SettingsFloatingSection?>(null) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showTaste by remember { mutableStateOf(false) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateFeedback by remember { mutableStateOf<String?>(null) }

    val isOverlayOpen = activeFloatingSection != null || showSignOutConfirm || checkingUpdate || updateFeedback != null
    // (the page behind a window was blurred live: the whole page was drawn again through a blur on every frame, which made the settings stutter; it is dimmed only)

    if (showTaste) { YourTasteScreen(onBack = { showTaste = false }, contentPadding = contentPadding); return }
    // Rewritten light: one page at a time. The start page is a short list of categories (icon, name, what is set) under a live preview;
    // a category opens as a page of its own in place of the list (no floating window over a dimmed page, no cross-fade of two pages),
    // so only the rows of that one category are ever drawn.
    val section = activeFloatingSection
    if (section != null) {
        BackHandler { activeFloatingSection = null }
        val (title, sub, icon) = when (section) {
            SettingsFloatingSection.APPEARANCE -> Triple(I18n.t("appearance_theme", "Appearance & Theme"), I18n.t("appearance_sub", "Theme mode, color palette & UI style"), "palette")
            SettingsFloatingSection.PROGRESS -> Triple(com.umutk.pulse.tr("Progress bar", "İlerleme çubuğu"), com.umutk.pulse.tr("Under the video and in the player", "Videonun altında ve oynatıcıda"), "sizes")
            SettingsFloatingSection.GENERAL_MODS -> Triple(I18n.t("general_modification", "General Modification"), I18n.t("general_modification_sub", "Font, gestures, quality & downloads"), "settings")
            SettingsFloatingSection.STORAGE_USAGE -> Triple(I18n.t("storage_usage", "Storage Usage"), I18n.t("storage_sub", "Device memory & YTXTube data"), "storage")
            SettingsFloatingSection.LANGUAGE -> Triple(I18n.t("language", "Language"), I18n.t("language_sub", "Choose application language"), "globe")
        }
        Column(Modifier.fillMaxSize().background(c.surface)) {
            BackScreenHeader(onBack = { activeFloatingSection = null }) {
                com.umutk.pulse.PIcon(icon, c.primary, 22.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(title, fontFamily = RoundedHeavy, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = c.onSurface, maxLines = 1)
                    Text(sub, fontSize = 11.5.sp, color = c.onSurfaceVariant, maxLines = 1)
                }
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
                    .padding(bottom = contentPadding.calculateBottomPadding() + 24.dp)
            ) {
                when (section) {
                    SettingsFloatingSection.APPEARANCE -> AppearanceThemeContent(context = context)
                    SettingsFloatingSection.PROGRESS -> ProgressBarContent()
                    SettingsFloatingSection.GENERAL_MODS -> GeneralModificationContent(context = context)
                    SettingsFloatingSection.STORAGE_USAGE -> StorageUsageContent(context = context) { cacheMessage = I18n.t("cache_cleared", "Cache cleared successfully") }
                    SettingsFloatingSection.LANGUAGE -> LanguageContent(context = context) { activeFloatingSection = null }
                }
            }
        }
        return
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(c.surface)
        ) {
            BackScreenHeader(onBack = onBack) {
                Text(
                    text = I18n.t("settings", "Settings"),
                    fontFamily = RoundedHeavy,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    letterSpacing = (-0.5).sp,
                    color = c.onSurface,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = contentPadding.calculateBottomPadding() + 24.dp)
            ) {
                Spacer(Modifier.height(2.dp))
                SettingsProfileCard(
                    profile = profile,
                    onSignIn = onSignIn,
                    onRequestSignOut = { showSignOutConfirm = true },
                    onAccountSwitched = onAccountSwitched,
                )
                Spacer(Modifier.height(12.dp))
                SettingsLivePreview()
                Spacer(Modifier.height(8.dp))
                @Composable fun cat(icon: String, title: String, value: String, onClick: () -> Unit) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(c.primary.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                            com.umutk.pulse.PIcon(icon, c.primary, 20.dp)
                        }
                        Text(title, color = c.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 14.dp), maxLines = 1)
                        if (value.isNotEmpty()) Text(value, color = c.onSurfaceVariant, fontSize = 12.5.sp, maxLines = 1, modifier = Modifier.widthIn(max = 140.dp))
                        com.umutk.pulse.PIcon("chevron", c.onSurfaceVariant, 16.dp, Modifier.padding(start = 6.dp).graphicsLayer { rotationZ = -90f })
                    }
                }
                cat("palette", I18n.t("appearance_theme", "Appearance & Theme"), if (GlassSettings.enabled) "Glass" else "Material") { activeFloatingSection = SettingsFloatingSection.APPEARANCE }
                cat("sizes", com.umutk.pulse.tr("Progress bar", "İlerleme çubuğu"), ScrubberStyle.fill) { activeFloatingSection = SettingsFloatingSection.PROGRESS }
                cat("play", I18n.t("general_modification", "Player & downloads"), "") { activeFloatingSection = SettingsFloatingSection.GENERAL_MODS }
                cat("heart", com.umutk.pulse.tr("Your taste", "Zevkin"), "") { showTaste = true }
                cat("globe", I18n.t("language", "Language"), LanguageSettings.currentDisplay()) { activeFloatingSection = SettingsFloatingSection.LANGUAGE }
                cat("storage", I18n.t("storage_usage", "Storage Usage"), "") { activeFloatingSection = SettingsFloatingSection.STORAGE_USAGE }
            }
        }

        if (isOverlayOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
            )
        }

        AnimatedVisibility(
            visible = showSignOutConfirm,
            enter = scaleIn(spring(dampingRatio = 0.8f, stiffness = 400f), initialScale = 0.88f) + fadeIn(tween(160)),
            exit = scaleOut(tween(120), targetScale = 0.92f) + fadeOut(tween(120)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showSignOutConfirm = false },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 350.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(c.surfaceContainerHighest)
                        .border(1.dp, c.onSurface.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { }
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(c.error.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = c.error,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Sign out?",
                        fontFamily = RoundedHeavy,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = c.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Are you sure you want to sign out from ${Account.profile?.name ?: "this account"}?",
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = c.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(c.surfaceContainerHigh)
                                .pressable { showSignOutConfirm = false }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Cancel", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = c.onSurface)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(c.error)
                                .pressable {
                                    showSignOutConfirm = false
                                    Account.signOut()
                                    onSignedOut()
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Sign out", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = c.onError)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = checkingUpdate || updateFeedback != null,
            enter = scaleIn(spring(dampingRatio = 0.8f, stiffness = 400f), initialScale = 0.88f) + fadeIn(tween(160)),
            exit = scaleOut(tween(120), targetScale = 0.92f) + fadeOut(tween(120)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (!checkingUpdate) updateFeedback = null
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 350.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(c.surfaceContainerHighest)
                        .border(1.dp, c.onSurface.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { }
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (checkingUpdate) {
                        CircularProgressIndicator(
                            color = c.primary,
                            strokeWidth = 3.5.dp,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Checking for updates…",
                            fontFamily = RoundedHeavy,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = c.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Connecting to GitHub releases…",
                            fontSize = 12.sp,
                            color = c.onSurfaceVariant,
                        )
                    } else if (updateFeedback != null) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF132818)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color(0xFF2ECC71),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Up to date",
                            fontFamily = RoundedHeavy,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = c.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = updateFeedback.orEmpty(),
                            fontSize = 12.sp,
                            color = c.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(c.primary)
                                .pressable { updateFeedback = null }
                                .padding(horizontal = 22.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("OK", color = c.onPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

/** The start page's preview: a video card as the feed draws it, with the progress bar as it is set and the theme's colours, so a change shows at once. */
@Composable
private fun SettingsLivePreview() {
    val c = MaterialTheme.colorScheme
    val turn by androidx.compose.animation.core.rememberInfiniteTransition(label = "spv").animateFloat(0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(6000, easing = androidx.compose.animation.core.LinearEasing)), label = "spvT")
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surfaceContainerHigh).padding(12.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp))
            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(c.primary.copy(alpha = .55f), c.tertiary.copy(alpha = .45f), Color.Black))), contentAlignment = Alignment.Center) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(Color.Black.copy(alpha = .45f)), contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon("play", Color.White, 22.dp) }
            androidx.compose.foundation.Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(14.dp)) {
                val ph = if (ScrubberStyle.animate) turn else 0f
                val h = ScrubberStyle.thick.dp.toPx(); val y = size.height - h; val w = size.width * (.25f + .5f * turn)
                drawRect(Color.White.copy(alpha = .25f), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Size(size.width, h))
                val o = androidx.compose.ui.geometry.Offset(0f, y); val sz = androidx.compose.ui.geometry.Size(w, h)
                when (ScrubberStyle.fill) {
                    "rainbow" -> drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(List(7) { Color.hsv(((it * 60f + ph * 360f) % 360f + 360f) % 360f, .85f, 1f) }, 0f, size.width), o, sz)
                    "hue" -> drawRect(Color.hsv((ph * 360f) % 360f, .8f, 1f), o, sz)
                    else -> drawRect(Color(ScrubberStyle.color), o, sz)
                }
            }
        }
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(c.primary))
            Column(Modifier.padding(start = 10.dp)) {
                Box(Modifier.width(170.dp).height(10.dp).clip(RoundedCornerShape(5.dp)).background(c.onSurface.copy(alpha = .75f)))
                Spacer(Modifier.height(6.dp))
                Box(Modifier.width(110.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.onSurfaceVariant.copy(alpha = .5f)))
            }
        }
    }
}

private enum class SettingsFloatingSection {
    APPEARANCE,
    PROGRESS,
    GENERAL_MODS,
    STORAGE_USAGE,
    LANGUAGE,
}

@Composable
private fun SettingsSectionHeader(title: String) {
    val c = MaterialTheme.colorScheme
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = c.onSurfaceVariant.copy(alpha = 0.72f),
        letterSpacing = 0.6.sp,
        modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.surfaceContainerHigh),
        content = content,
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(c.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = c.onSurface,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                color = c.onSurface,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                color = c.onSurfaceVariant.copy(alpha = 0.8f),
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        } else if (onClick != null) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                contentDescription = null,
                tint = c.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SettingsFloatingDialog(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 410.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(c.surfaceContainerHighest)
                .border(1.dp, c.onSurface.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { }
                .padding(18.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(c.surfaceContainerHigh)
                        .pressable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = c.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontFamily = RoundedHeavy,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = c.onSurface,
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = subtitle,
                        fontSize = 11.5.sp,
                        color = c.onSurfaceVariant,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(c.surfaceContainerHigh)
                        .pressable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = c.onSurfaceVariant,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            HorizontalDivider(
                color = c.onSurface.copy(alpha = 0.08f),
                modifier = Modifier.padding(bottom = 6.dp),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun AppearanceThemeContent(context: Context) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        SettingsSwitchRow(
            title = I18n.t("liquid_glass", "Liquid Glass"),
            subtitle = if (GlassSettings.enabled) {
                I18n.t("liquid_glass_sub_on", "Frosted, see-through surfaces with depth and blur")
            } else {
                I18n.t("liquid_glass_sub_off", "Using solid Material surfaces with no transparency")
            },
            checked = GlassSettings.enabled,
            onCheckedChange = { GlassSettings.updateEnabled(it) },
        )

        val perfCtx = androidx.compose.ui.platform.LocalContext.current
        SettingsSwitchRow(
            title = com.umutk.pulse.tr("Fast video", "Hızlı video"),
            subtitle = com.umutk.pulse.tr("The video goes straight to the screen, as in the YouTube app (less CPU). Off: the old way, smoother mini player animation",
                "Video doğrudan ekrana gider, YouTube uygulamasındaki gibi (daha az CPU). Kapalı: eski yol, mini oynatıcı geçişi daha yumuşak"),
            checked = YtxPerf.surfaceView,
            onCheckedChange = { YtxPerf.set(perfCtx, it) },
        )

        var keepOld by remember { mutableStateOf(PlayerState.keepUntilReady) }
        SettingsSwitchRow(
            title = com.umutk.pulse.tr("Keep playing until the next is ready", "Sonraki hazır olana kadar çalmaya devam et"),
            subtitle = com.umutk.pulse.tr("A video picked while another plays: the old one goes on until the new one can start, then they fade into each other",
                "Biri oynarken seçilen video: eskisi yenisi başlayabilene kadar sürer, sonra birbirine geçerler"),
            checked = keepOld,
            onCheckedChange = { keepOld = it; PlayerState.keepUntilReady = it },
        )

        val navCtx = androidx.compose.ui.platform.LocalContext.current
        SettingsSwitchRow(
            title = I18n.t("nav_shorts", "Shorts in the bottom bar"),
            subtitle = I18n.t("nav_shorts_sub", "A tab of its own for Shorts"),
            checked = NavSettings.showShorts,
            onCheckedChange = { NavSettings.updateShowShorts(navCtx, it) },
        )
        SettingsSwitchRow(
            title = com.umutk.pulse.tr("Music in the bottom bar", "Alt çubukta Müzik"),
            subtitle = com.umutk.pulse.tr("Songs are played in Pulse's music player; this brings YouTube Music's tab back here", "Şarkılar Pulse'un müzik oynatıcısında çalar; bu, YouTube Music sekmesini buraya geri getirir"),
            checked = NavSettings.showMusic,
            onCheckedChange = { NavSettings.updateShowMusic(navCtx, it) },
        )
        SettingsSwitchRow(
            title = com.umutk.pulse.tr("Video preview on Home", "Ana sayfada video önizleme"),
            subtitle = com.umutk.pulse.tr("Muted, on Wi-Fi", "Sessiz, Wi-Fi'da"),
            checked = HomePreview.enabled,
            onCheckedChange = { HomePreview.setEnabled(navCtx, it) },
        )
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(com.umutk.pulse.tr("Video / videos split", "Video / video listesi oranı") + "  " + NavSettings.splitPct + " / " + (100 - NavSettings.splitPct), fontWeight = FontWeight.Medium, fontSize = 14.sp)
            androidx.compose.material3.Slider(
                value = NavSettings.splitPct.toFloat(), onValueChange = { NavSettings.updateSplit(navCtx, it.toInt()) },
                valueRange = 25f..70f, steps = 8,
            )
        }

        HorizontalDivider(color = c.onSurface.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 4.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(I18n.t("theme_mode", "Theme mode"), fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    Text(I18n.t("theme_mode_sub", "Choose how the app looks"), color = c.onSurfaceVariant, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            listOf(
                "system" to I18n.t("theme_system", "System"),
                "dark" to I18n.t("theme_dark", "Dark"),
                "light" to I18n.t("theme_light", "Light"),
                "amoled" to I18n.t("theme_amoled", "AMOLED"),
            ).forEach { (mode, label) ->
                val on = ThemeSettings.mode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .pressable { ThemeSettings.chooseMode(mode) }
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (on) c.primary else c.surfaceContainerHigh)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        color = if (on) c.onPrimary else c.onSurfaceVariant,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.sp
                    )
                }
            }
            }
        }

        HorizontalDivider(color = c.onSurface.copy(alpha = 0.08f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(I18n.t("color_palette", "Color palette"), fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    Text(I18n.t("color_palette_sub", "Choose an accent for the app"), color = c.onSurfaceVariant, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(12.dp))

            val dark = isDarkTheme()
            val choices = buildList {
                if (ThemeSettings.wallpaperAvailable) add(null to I18n.t("wallpaper_accent", "Wallpaper"))
                YTX_THEMES.forEach { add(it.hex to it.name) }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                choices.forEach { (hex, name) ->
                    val selected = ThemeSettings.seed?.lowercase() == hex?.lowercase()
                    val scheme = schemeFor(context, hex, dark)
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .pressable { ThemeSettings.choose(hex) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (selected) scheme.primaryContainer else Color.Transparent)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(scheme.primary, scheme.primaryContainer)
                                    )
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, "Selected", tint = scheme.onPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            name,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) c.onSurface else c.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsClickRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .pressable(onClick = onClick)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = c.onSurface,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = subtitle,
                color = c.onSurfaceVariant,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.NavigateNext,
            contentDescription = null,
            tint = c.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun QualitySelectionDialog(
    title: String,
    currentMode: PlaybackQualityMode,
    currentSpecificHeight: Int?,
    onSelectMode: (PlaybackQualityMode) -> Unit,
    onSelectSpecific: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val specificOptions = listOf(
        2160 to "2160p (4K UHD)",
        1440 to "1440p (2K QHD)",
        1080 to "1080p (Full HD)",
        720 to "720p (HD)",
        480 to "480p (SD)",
        360 to "360p",
        240 to "240p",
        144 to "144p",
    )
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = c.surfaceContainer),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = title,
                    fontFamily = RoundedHeavy,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = c.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = I18n.t("select_quality_sub", "Select default playback quality"),
                    fontSize = 12.sp,
                    color = c.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))

                listOf(
                    PlaybackQualityMode.AUTO,
                    PlaybackQualityMode.HIGH,
                    PlaybackQualityMode.DATA_SAVER
                ).forEach { mode ->
                    val selected = mode == currentMode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) c.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                            .pressable { onSelectMode(mode) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.displayLabel,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 14.sp,
                                color = if (selected) c.primary else c.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = mode.displaySubtitle,
                                fontSize = 11.5.sp,
                                color = c.onSurfaceVariant,
                            )
                        }
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(c.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = c.onPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }

                HorizontalDivider(color = c.onSurface.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 10.dp))

                Text(
                    text = I18n.t("lock_resolution", "Or lock to specific resolution"),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = c.primary,
                )
                Spacer(Modifier.height(8.dp))

                specificOptions.forEach { (res, label) ->
                    val isChosen = currentMode == PlaybackQualityMode.SPECIFIC && currentSpecificHeight == res
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isChosen) c.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                            .pressable { onSelectSpecific(res) }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            fontWeight = if (isChosen) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 13.5.sp,
                            color = if (isChosen) c.primary else c.onSurface,
                        )
                        if (isChosen) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(c.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = c.onPrimary,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                }

                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .pressable(onClick = onDismiss)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(I18n.t("cancel", "Cancel"), color = c.primary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadFolderSelectionDialog(
    title: String,
    currentPath: String,
    defaultPath: String,
    defaultLabel: String,
    music: Boolean,
    onResetDefault: () -> Unit,
    onCustomPick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = c.surfaceContainer),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Text(
                    text = title,
                    fontFamily = RoundedHeavy,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = c.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Active: $currentPath",
                    fontSize = 11.5.sp,
                    color = c.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(14.dp))

                val isDefault = currentPath == defaultPath

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isDefault) c.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                        .pressable { onResetDefault() }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        if (music) Icons.Rounded.MusicNote else Icons.Rounded.Download,
                        contentDescription = null,
                        tint = if (isDefault) c.primary else c.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = defaultLabel,
                            fontWeight = if (isDefault) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (isDefault) c.primary else c.onSurface,
                        )
                        Text(
                            text = if (music) {
                                com.umutk.pulse.tr("Audio downloads appear in music players", "Ses indirmeleri müzik çalarlarda görünür")
                            } else I18n.t("default_dir_sub", "Default public Downloads directory"),
                            fontSize = 11.sp,
                            color = c.onSurfaceVariant,
                        )
                    }
                    if (isDefault) {
                        Icon(Icons.Rounded.Check, null, tint = c.primary, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(Modifier.height(6.dp))

                val isCustom = !isDefault
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isCustom) c.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                        .pressable { onCustomPick() }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = if (isCustom) c.primary else c.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = I18n.t("choose_custom_folder", "Choose Custom Folder..."),
                            fontWeight = if (isCustom) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (isCustom) c.primary else c.onSurface,
                        )
                        Text(
                            text = if (isCustom) currentPath else I18n.t("custom_dir_sub", "Select any directory on device"),
                            fontSize = 11.sp,
                            color = c.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (isCustom) {
                        Icon(Icons.Rounded.Check, null, tint = c.primary, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .pressable(onClick = onDismiss)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(I18n.t("close", "Close"), color = c.primary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneralModificationContent(context: Context) {
    val c = MaterialTheme.colorScheme
    var showVideoQualityDialog by remember { mutableStateOf(false) }
    var showShortsQualityDialog by remember { mutableStateOf(false) }
    var showVideoFolderDialog by remember { mutableStateOf(false) }
    var showAudioFolderDialog by remember { mutableStateOf(false) }

    // Pulse's own folder picker (the phone's storage in Pulse's look), not Android's
    val videoFolderPicker = rememberLauncherForActivityResult(
        contract = com.umutk.pulse.PulsePick.PickFolder()
    ) { path: String? ->
        if (!path.isNullOrBlank()) Downloads.setCustomDownloadDir(File(path))
    }
    val audioFolderPicker = rememberLauncherForActivityResult(
        contract = com.umutk.pulse.PulsePick.PickFolder()
    ) { path: String? ->
        if (!path.isNullOrBlank()) Downloads.setCustomMusicDownloadDir(File(path))
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsSwitchRow(
            title = I18n.t("use_system_font", "Use System Font"),
            subtitle = I18n.t("use_system_font_sub", "Use device default font throughout the app"),
            checked = ThemeSettings.useSystemFont,
            onCheckedChange = { ThemeSettings.updateUseSystemFont(it) },
        )

        HorizontalDivider(color = c.onSurface.copy(alpha = 0.08f))

        // the see-through glass look of the bars and sheets: off by default (solid Material surfaces are the lightest); the glass is here for whoever wants it
        SettingsSwitchRow(
            title = I18n.t("liquid_glass", "Liquid Glass"),
            subtitle = if (GlassSettings.enabled) I18n.t("liquid_glass_sub_on", "Frosted, see-through surfaces with depth and blur") else I18n.t("liquid_glass_sub_off", "Using solid Material surfaces with no transparency"),
            checked = GlassSettings.enabled,
            onCheckedChange = { GlassSettings.updateEnabled(it) },
        )

        HorizontalDivider(color = c.onSurface.copy(alpha = 0.08f))

        SettingsSwitchRow(
            title = I18n.t("video_gestures", "Video gestures"),
            subtitle = I18n.t("video_gestures_sub", "Swipe vertically on the left for brightness, right for volume"),
            checked = VideoGestureSettings.enabled,
            onCheckedChange = { VideoGestureSettings.set(it) },
        )

        HorizontalDivider(color = c.onSurface.copy(alpha = 0.08f))

        SettingsSwitchRow(
            title = I18n.t("quick_player_controls", "Player speed & quality buttons"),
            subtitle = I18n.t("quick_player_controls_sub", "Show quick speed and quality icons next to fullscreen button"),
            checked = PlayerControlSettings.showQuickControls,
            onCheckedChange = { PlayerControlSettings.set(it) },
        )

        HorizontalDivider(color = c.onSurface.copy(alpha = 0.08f))

        SettingsSwitchRow(
            title = I18n.t("enable_pip", "Picture-in-Picture (PiP)"),
            subtitle = I18n.t("enable_pip_sub", "Allow video to keep playing in a floating window when leaving the app"),
            checked = PipSettings.enabled,
            onCheckedChange = { PipSettings.set(it) },
        )

        HorizontalDivider(color = c.onSurface.copy(alpha = 0.08f))

        SettingsSwitchRow(
            title = I18n.t("enable_liquid_mini_player", "Enable Liquid Mini Player"),
            subtitle = I18n.t("enable_liquid_mini_player_sub", "Use classic bottom bar miniplayer instead of floating draggable player"),
            checked = MiniPlayerSettings.useLiquidMiniPlayer,
            onCheckedChange = { MiniPlayerSettings.set(it) },
        )

        HorizontalDivider(color = c.onSurface.copy(alpha = 0.08f))

        Spacer(Modifier.height(8.dp))
        Text(
            text = I18n.t("sponsorblock", "SponsorBlock"),
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = c.onSurface,
        )
        Spacer(Modifier.height(1.dp))
        SettingsSwitchRow(
            title = I18n.t("auto_skip_segments", "Automatically skip segments"),
            subtitle = I18n.t("auto_skip_sub", "Choose what happens for each type"),
            checked = SponsorBlock.enabled,
            onCheckedChange = SponsorBlock::updateEnabled,
        )

        if (SponsorBlock.enabled) {
            HorizontalDivider(color = c.onSurface.copy(alpha = 0.08f))
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                SponsorBlock.Category.entries.forEach { category ->
                    val current = SponsorBlock.actionFor(category)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .padding(end = 8.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(category.color)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(category.displayLabel, fontWeight = FontWeight.Medium, fontSize = 12.sp, maxLines = 2)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            SponsorBlock.Action.entries.forEach { action ->
                                val on = action == current
                                Box(
                                    modifier = Modifier
                                        .pressable { SponsorBlock.setAction(category, action) }
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (on) c.secondaryContainer else Color.Transparent)
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        action.displayLabel,
                                        color = if (on) c.onSecondaryContainer else c.onSurfaceVariant,
                                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = c.onSurface.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp))

        Text(
            text = I18n.t("quality", "Quality"),
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = c.onSurface,
        )
        Spacer(Modifier.height(2.dp))

        SettingsClickRow(
            title = I18n.t("video_quality", "Video Quality"),
            subtitle = QualityPreference.videoQualityDisplay,
            onClick = { showVideoQualityDialog = true },
        )

        HorizontalDivider(color = c.onSurface.copy(alpha = 0.08f))

        SettingsClickRow(
            title = I18n.t("shorts_quality", "Shorts Quality"),
            subtitle = QualityPreference.shortsQualityDisplay,
            onClick = { showShortsQualityDialog = true },
        )

        HorizontalDivider(color = c.onSurface.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp))

        Text(
            text = I18n.t("downloads", "Downloads"),
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = c.onSurface,
        )
        Spacer(Modifier.height(2.dp))

        SettingsClickRow(
            title = com.umutk.pulse.tr("Video download folder", "Video indirme klasörü"),
            subtitle = Downloads.currentDownloadDir.absolutePath,
            onClick = { showVideoFolderDialog = true },
        )
        SettingsClickRow(
            title = com.umutk.pulse.tr("Audio download folder", "Ses indirme klasörü"),
            subtitle = Downloads.currentMusicDownloadDir.absolutePath,
            onClick = { showAudioFolderDialog = true },
        )
    }

    if (showVideoQualityDialog) {
        QualitySelectionDialog(
            title = I18n.t("video_quality", "Video Quality"),
            currentMode = QualityPreference.videoQualityMode,
            currentSpecificHeight = QualityPreference.specificVideoHeight,
            onSelectMode = {
                QualityPreference.updateVideoQualityMode(it)
                showVideoQualityDialog = false
            },
            onSelectSpecific = {
                QualityPreference.setSpecificVideoQuality(it)
                showVideoQualityDialog = false
            },
            onDismiss = { showVideoQualityDialog = false }
        )
    }

    if (showShortsQualityDialog) {
        QualitySelectionDialog(
            title = I18n.t("shorts_quality", "Shorts Quality"),
            currentMode = QualityPreference.shortsQualityMode,
            currentSpecificHeight = QualityPreference.specificShortsHeight,
            onSelectMode = {
                QualityPreference.updateShortsQualityMode(it)
                showShortsQualityDialog = false
            },
            onSelectSpecific = {
                QualityPreference.setSpecificShortsQuality(it)
                showShortsQualityDialog = false
            },
            onDismiss = { showShortsQualityDialog = false }
        )
    }

    if (showVideoFolderDialog) {
        DownloadFolderSelectionDialog(
            title = com.umutk.pulse.tr("Video download location", "Video indirme konumu"),
            currentPath = Downloads.currentDownloadDir.absolutePath,
            defaultPath = Downloads.defaultDownloadDir().absolutePath,
            defaultLabel = "Download/Pulse/YTXTube",
            music = false,
            onResetDefault = {
                Downloads.resetToDefaultDownloadDir()
                showVideoFolderDialog = false
            },
            onCustomPick = {
                videoFolderPicker.launch(Unit)
                showVideoFolderDialog = false
            },
            onDismiss = { showVideoFolderDialog = false }
        )
    }

    if (showAudioFolderDialog) {
        DownloadFolderSelectionDialog(
            title = com.umutk.pulse.tr("Audio download location", "Ses indirme konumu"),
            currentPath = Downloads.currentMusicDownloadDir.absolutePath,
            defaultPath = Downloads.defaultMusicDir().absolutePath,
            defaultLabel = "Music/YTXTube",
            music = true,
            onResetDefault = {
                Downloads.resetToDefaultMusicDownloadDir()
                showAudioFolderDialog = false
            },
            onCustomPick = {
                audioFolderPicker.launch(Unit)
                showAudioFolderDialog = false
            },
            onDismiss = { showAudioFolderDialog = false }
        )
    }
}
private data class StorageData(
    val deviceTotal: Long,
    val deviceUsed: Long,
    val deviceFree: Long,
    val ytxApp: Long,
    val ytxCache: Long,
    val ytxDownloads: Long,
    val ytxData: Long,
    val ytxTotal: Long,
)

private fun getFolderSize(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    var size = 0L
    dir.listFiles()?.forEach { file ->
        size += if (file.isDirectory) getFolderSize(file) else file.length()
    }
    return size
}

private fun formatStorageBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.size - 1)
    val value = bytes / Math.pow(1024.0, digitGroups.toDouble())
    return if (digitGroups >= 3) {
        "%.1f %s".format(value, units[digitGroups])
    } else {
        "%.0f %s".format(value, units[digitGroups])
    }
}

private var cachedStorageData: StorageData? = null

private fun fastStorageData(): StorageData {
    return runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes
        val free = stat.availableBytes
        val used = (total - free).coerceAtLeast(0L)
        StorageData(
            deviceTotal = total,
            deviceUsed = used,
            deviceFree = free,
            ytxApp = cachedStorageData?.ytxApp ?: 18_000_000L,
            ytxCache = cachedStorageData?.ytxCache ?: 0L,
            ytxDownloads = cachedStorageData?.ytxDownloads ?: 0L,
            ytxData = cachedStorageData?.ytxData ?: 0L,
            ytxTotal = cachedStorageData?.ytxTotal ?: 18_000_000L,
        )
    }.getOrDefault(
        cachedStorageData ?: StorageData(128_000_000_000L, 45_000_000_000L, 83_000_000_000L, 18_000_000L, 0L, 0L, 0L, 18_000_000L)
    )
}

private fun calculateStorageData(context: Context): StorageData {
    return runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes
        val free = stat.availableBytes
        val used = (total - free).coerceAtLeast(0L)

        val appSize = runCatching { File(context.packageCodePath).length() }.getOrDefault(18_000_000L)
        val cacheSize = getFolderSize(context.cacheDir) + (context.externalCacheDir?.let { getFolderSize(it) } ?: 0L)
        val downloadsSize = getFolderSize(Downloads.currentDownloadDir)
        val dataSize = getFolderSize(context.filesDir)

        StorageData(
            deviceTotal = total,
            deviceUsed = used,
            deviceFree = free,
            ytxApp = appSize,
            ytxCache = cacheSize,
            ytxDownloads = downloadsSize,
            ytxData = dataSize,
            ytxTotal = appSize + cacheSize + downloadsSize + dataSize,
        )
    }.getOrDefault(
        StorageData(128_000_000_000L, 45_000_000_000L, 83_000_000_000L, 18_000_000L, 24_000_000L, 0L, 10_000_000L, 52_000_000L)
    )
}

@Composable
private fun StorageUsageContent(context: Context, onCacheCleared: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var storageData by remember { mutableStateOf(cachedStorageData ?: fastStorageData()) }
    var isCalculating by remember { mutableStateOf(cachedStorageData == null) }
    var isClearing by remember { mutableStateOf(false) }
    var clearedNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val fresh = calculateStorageData(context)
            cachedStorageData = fresh
            withContext(Dispatchers.Main) {
                storageData = fresh
                isCalculating = false
            }
        }
    }

    val usedGb = storageData.deviceUsed / 1_000_000_000.0
    val totalGb = storageData.deviceTotal / 1_000_000_000.0
    val freeGb = storageData.deviceFree / 1_000_000_000.0
    val progress = (storageData.deviceUsed.toFloat() / storageData.deviceTotal.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            text = I18n.t("device_storage", "Device storage"),
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = c.onSurface,
        )
        Spacer(Modifier.height(8.dp))

        var animatedTarget by remember { mutableFloatStateOf(0f) }
        LaunchedEffect(progress) {
            animatedTarget = progress
        }
        val animatedProgress by animateFloatAsState(
            targetValue = animatedTarget,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
            label = "storageProgress",
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(11.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(c.surfaceContainerHigh),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = animatedProgress)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                c.primary,
                                c.tertiary,
                                c.secondary,
                            )
                        )
                    )
            )
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${"%.1f".format(usedGb)} GB ${I18n.t("used_of", "used of")} ${"%.1f".format(totalGb)} GB",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = c.onSurface,
            )
            Text(
                text = "${"%.1f".format(freeGb)} GB ${I18n.t("free", "free")}",
                fontSize = 11.5.sp,
                color = c.onSurfaceVariant,
            )
        }

        HorizontalDivider(color = c.onSurface.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = I18n.t("used_by_ytxtube", "Used by YTXTube"),
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = c.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (isCalculating) {
                CircularProgressIndicator(
                    color = c.primary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = "${I18n.t("total_space", "Total space")}: ${if (isCalculating && storageData.ytxTotal <= 18_000_000L) "..." else formatStorageBytes(storageData.ytxTotal)}",
            fontSize = 12.sp,
            color = c.primary,
            fontWeight = FontWeight.SemiBold,
        )

        Spacer(Modifier.height(10.dp))

        StorageItemRow(label = I18n.t("app_core_engine", "App & Core engine"), sizeStr = formatStorageBytes(storageData.ytxApp))
        StorageItemRow(label = I18n.t("stream_video_cache", "Stream & video cache"), sizeStr = if (isCalculating && storageData.ytxCache == 0L) "..." else formatStorageBytes(storageData.ytxCache))
        StorageItemRow(label = I18n.t("downloaded_media", "Downloaded videos & music"), sizeStr = if (isCalculating && storageData.ytxDownloads == 0L) "..." else formatStorageBytes(storageData.ytxDownloads))
        StorageItemRow(label = I18n.t("saved_offline_data", "Saved offline data & config"), sizeStr = if (isCalculating && storageData.ytxData == 0L) "..." else formatStorageBytes(storageData.ytxData))

        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF2E1517))
                .pressable(enabled = !isClearing) {
                    isClearing = true
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            StreamCache.invalidateAll()
                            Downloads.deleteAllDownloadsAndWork()
                            runCatching {
                                context.cacheDir.deleteRecursively()
                                context.externalCacheDir?.deleteRecursively()
                            }
                            val fresh = calculateStorageData(context)
                            cachedStorageData = fresh
                            withContext(Dispatchers.Main) {
                                storageData = fresh
                                isClearing = false
                                clearedNotice = I18n.t("cache_cleared_notice", "Cache & downloads cleared!")
                                onCacheCleared()
                            }
                        }
                    }
                }
                .padding(vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isClearing) {
                    CircularProgressIndicator(
                        color = Color(0xFFEF5350),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(15.dp)
                    )
                } else {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = Color(0xFFEF5350),
                        modifier = Modifier.size(15.dp),
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = clearedNotice ?: I18n.t("clear_cache_downloads", "Clear YTXTube Cache & Downloads"),
                    color = Color(0xFFEF5350),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                )
            }
        }
    }
}

@Composable
private fun StorageItemRow(label: String, sizeStr: String) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 12.sp, color = c.onSurfaceVariant)
        Text(sizeStr, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface)
    }
}

@Composable
private fun LanguageContent(context: Context, onLanguageSelected: () -> Unit) {
    val c = MaterialTheme.colorScheme
    var searchQuery by remember { mutableStateOf("") }
    val currentCode = LanguageSettings.currentCode
    val filteredLanguages = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            LanguageSettings.ALL_LANGUAGES
        } else {
            LanguageSettings.ALL_LANGUAGES.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.nativeName.contains(searchQuery, ignoreCase = true) ||
                it.code.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(c.surfaceContainerLow)
                .border(1.dp, c.onSurface.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = "Search",
                tint = c.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                textStyle = TextStyle(
                    color = c.onSurface,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(c.primary),
                singleLine = true,
                modifier = Modifier.weight(1f),
                decorationBox = { innerTextField ->
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = I18n.t("search_languages", "Search languages..."),
                            color = c.onSurfaceVariant.copy(alpha = 0.5f),
                            fontSize = 13.5.sp,
                        )
                    }
                    innerTextField()
                }
            )
            if (searchQuery.isNotEmpty()) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Clear",
                    tint = c.onSurfaceVariant,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { searchQuery = "" },
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(filteredLanguages, key = { it.code }) { item ->
                val isSelected = currentCode.equals(item.code, ignoreCase = true)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) c.primary.copy(alpha = 0.14f) else c.surfaceContainerLow.copy(alpha = 0.5f))
                        .border(
                            width = 1.dp,
                            color = if (isSelected) c.primary.copy(alpha = 0.5f) else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            LanguageSettings.choose(context, item.code)
                            onLanguageSelected()
                        }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.nativeName,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = if (isSelected) c.primary else c.onSurface,
                        )
                        Text(
                            text = if (item.code == "auto") I18n.t("follow_system", "Follow device language") else item.name,
                            fontSize = 11.5.sp,
                            color = c.onSurfaceVariant.copy(alpha = 0.75f),
                        )
                    }
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(c.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = c.onPrimary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsProfileCard(
    profile: Profile?,
    onSignIn: () -> Unit,
    onRequestSignOut: () -> Unit,
    onAccountSwitched: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val accounts = Account.accounts
    val activeId = Account.activeAccountId
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.surfaceContainerHigh)
            .padding(vertical = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pressable {
                    if (profile == null) onSignIn() else expanded = !expanded
                }
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedContent(
                targetState = profile,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    (fadeIn(tween(240)) + slideInVertically(tween(300)) { it / 8 }) togetherWith
                        (fadeOut(tween(160)) + slideOutVertically(tween(200)) { -it / 8 })
                },
                label = "accountHeader",
            ) { current ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (current?.avatar != null) {
                        ChannelAvatar(current.avatar, current.name, size = 44)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(c.surfaceContainerHighest),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = c.onSurfaceVariant,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    val displayName = when {
                        current?.name != null && Account.isCleanAccountName(current.name) -> current.name
                        !current?.handle.isNullOrBlank() -> current!!.handle!!
                        else -> "YouTube account"
                    }
                    val subtitleText = when {
                        current != null -> {
                            val h = current.handle
                            if (!h.isNullOrBlank() && h != displayName) h
                            else "${accounts.size} account${if (accounts.size == 1) "" else "s"}"
                        }
                        else -> "Sign in to sync your account"
                    }

                    Column(Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = c.onSurface,
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = subtitleText,
                            fontSize = 12.sp,
                            color = c.onSurfaceVariant,
                        )
                    }
                }
            }

            if (profile == null) {
                Text(
                    "Sign in",
                    modifier = Modifier.pressable(onClick = onSignIn).padding(8.dp),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = c.primary,
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                    contentDescription = if (expanded) "Hide accounts" else "Switch account",
                    tint = c.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .padding(4.dp)
                        .size(18.dp)
                        .graphicsLayer {
                            rotationZ = if (expanded) 90f else 0f
                        },
                )
            }
        }

        AnimatedVisibility(
            visible = expanded && profile != null,
            enter = fadeIn(tween(180)) + expandVertically(tween(260)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(200)),
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 6.dp)) {
                HorizontalDivider(color = c.onSurface.copy(alpha = 0.08f), modifier = Modifier.padding(bottom = 6.dp))
                accounts.forEach { account ->
                    SettingsAccountRow(
                        account = account,
                        active = account.id == activeId,
                        onSwitch = {
                            if (Account.switchTo(account.id)) {
                                expanded = false
                                onAccountSwitched()
                            }
                        },
                        onRemove = if (account.id == activeId) null else {
                            { Account.removeAccount(account.id) }
                        },
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .pressable(onClick = onSignIn)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).background(c.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = c.primary, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text("Add account", fontWeight = FontWeight.Medium, fontSize = 13.sp, color = c.primary)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .pressable(onClick = onRequestSignOut)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).background(c.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Logout,
                            null,
                            tint = c.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text("Sign out", fontWeight = FontWeight.Medium, fontSize = 13.sp, color = c.error)
                }
            }
        }
    }
}

@Composable
private fun SettingsAccountRow(
    account: AccountSummary,
    active: Boolean,
    onSwitch: () -> Unit,
    onRemove: (() -> Unit)?,
) {
    val c = MaterialTheme.colorScheme
    val background by animateColorAsState(
        targetValue = if (active) c.primaryContainer.copy(alpha = 0.55f) else Color.Transparent,
        animationSpec = tween(260),
        label = "accountBackground",
    )
    val activeProgress by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "accountActive",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .pressable(onClick = onSwitch)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (account.avatar != null) {
            ChannelAvatar(account.avatar, account.name, size = 32)
        } else {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(c.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.AccountCircle, null, tint = c.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        val displayName = when {
            Account.isCleanAccountName(account.name) -> account.name
            !account.email.isNullOrBlank() -> account.email
            !account.handle.isNullOrBlank() && Account.isCleanAccountName(account.handle) -> account.handle
            else -> "Google Account"
        }
        val handleText = when {
            account.handle != null && account.handle != displayName && Account.isCleanAccountName(account.handle) -> account.handle
            account.email != null && account.email != displayName -> account.email
            else -> null
        }

        Column(Modifier.weight(1f)) {
            Text(displayName, fontWeight = FontWeight.Medium, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            handleText?.let {
                Text(it, fontSize = 11.sp, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (active) {
            Box(
                Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        scaleX = activeProgress
                        scaleY = activeProgress
                        alpha = activeProgress
                    }
                    .clip(CircleShape)
                    .background(c.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Check, "Active account", tint = c.onPrimary, modifier = Modifier.size(13.dp))
            }
        } else if (onRemove != null) {
            Box(
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .pressable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, "Remove account", tint = c.onSurfaceVariant, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable { onCheckedChange(!checked) }
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = c.onSurface,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = subtitle,
                color = c.onSurfaceVariant,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
            )
        }
        Spacer(Modifier.width(6.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = c.primary),
        )
    }
}

/** The progress bar: the colours of its played part (rainbow, one colour, a colour going round), their movement, the thickness and the knob (or your own picture / GIF). */
@Composable
private fun ProgressBarContent() {
    val c = MaterialTheme.colorScheme
    @Composable fun chips(items: List<Pair<String, String>>, sel: String, on: (String) -> Unit) =
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { (k, n) -> androidx.compose.material3.FilterChip(selected = sel == k, onClick = { on(k) }, label = { Text(n) }) }
        }
    // a live sample of the bar as it is set
    val turn by androidx.compose.animation.core.rememberInfiniteTransition(label = "pv").animateFloat(0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(6000, easing = androidx.compose.animation.core.LinearEasing)), label = "pvTurn")
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(28.dp).padding(vertical = 8.dp)) {
        val ph = if (ScrubberStyle.animate) turn else 0f
        val h = ScrubberStyle.thick.dp.toPx(); val y = size.height / 2 - h / 2; val w = size.width * .62f
        drawRoundRect(c.onSurface.copy(alpha = .15f), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Size(size.width, h), androidx.compose.ui.geometry.CornerRadius(h / 2))
        val sz = androidx.compose.ui.geometry.Size(w, h); val o = androidx.compose.ui.geometry.Offset(0f, y); val cr = androidx.compose.ui.geometry.CornerRadius(h / 2)
        when (ScrubberStyle.fill) {
            "rainbow" -> drawRoundRect(androidx.compose.ui.graphics.Brush.horizontalGradient(List(7) { Color.hsv(((it * 60f + ph * 360f) % 360f + 360f) % 360f, .85f, 1f) }, 0f, size.width), o, sz, cr)
            "hue" -> drawRoundRect(Color.hsv((ph * 360f) % 360f, .8f, 1f), o, sz, cr)
            else -> drawRoundRect(Color(ScrubberStyle.color), o, sz, cr)
        }
        if (ScrubberStyle.knob != "none") drawCircle(if (ScrubberStyle.fill == "solid") Color(ScrubberStyle.color) else Color.White, h * 1.6f, androidx.compose.ui.geometry.Offset(w, size.height / 2))
    }
    Text(com.umutk.pulse.tr("Colours", "Renkler"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = c.onSurface)
    chips(listOf("rainbow" to com.umutk.pulse.tr("Rainbow", "Gökkuşağı"), "solid" to com.umutk.pulse.tr("One colour", "Tek renk"), "hue" to com.umutk.pulse.tr("Colour cycle", "Renk döngüsü")), ScrubberStyle.fill) { ScrubberStyle.fill = it; ScrubberStyle.save() }
    if (ScrubberStyle.fill == "solid") Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ScrubberStyle.colors.forEach { col ->
            Box(Modifier.size(30.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(col))
                .then(if (ScrubberStyle.color == col) Modifier.border(3.dp, c.onSurface, androidx.compose.foundation.shape.CircleShape) else Modifier)
                .clickable { ScrubberStyle.color = col; ScrubberStyle.save() })
        }
    }
    if (ScrubberStyle.fill != "solid") SettingsSwitchRow(title = com.umutk.pulse.tr("Moving colours", "Hareketli renkler"), subtitle = "", checked = ScrubberStyle.animate, onCheckedChange = { ScrubberStyle.animate = it; ScrubberStyle.save() })
    Text(com.umutk.pulse.tr("Thickness", "Kalınlık") + ": " + "%.0f".format(ScrubberStyle.thick), fontSize = 13.sp, color = c.onSurfaceVariant)
    androidx.compose.material3.Slider(ScrubberStyle.thick, { ScrubberStyle.thick = it }, valueRange = 2f..8f, steps = 5, onValueChangeFinished = { ScrubberStyle.save() })
    Text(com.umutk.pulse.tr("Knob", "Topuz"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = c.onSurface)
    // your own picture or GIF as the knob: chosen once, it moves on the bar (the video player can use the same one)
    val ctx0 = androidx.compose.ui.platform.LocalContext.current
    val pickKnob = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { u ->
        if (u != null && com.umutk.pulse.extras.ui.BarKnob.choose(ctx0, u)) { ScrubberStyle.knob = "custom"; ScrubberStyle.save() }
    }
    chips(listOf("cat" to com.umutk.pulse.tr("Cat", "Kedi"), "comet" to I18n.t("knob_comet", "Comet"), "custom" to I18n.t("knob_custom", "Picture / GIF"), "dot" to I18n.t("knob_dot", "Dot"), "none" to I18n.t("knob_none", "None")), ScrubberStyle.knob) { k ->
        if (k == "custom") pickKnob.launch("image/*") else { ScrubberStyle.knob = k; ScrubberStyle.save() }
    }
    if (ScrubberStyle.knob == "cat") SettingsSwitchRow(title = com.umutk.pulse.tr("Cat's rainbow", "Kedinin gökkuşağı"), subtitle = "", checked = ScrubberStyle.catRainbow, onCheckedChange = { ScrubberStyle.catRainbow = it; ScrubberStyle.save() })
    if (ScrubberStyle.knob == "custom") Text(com.umutk.pulse.tr("Choose another", "Başkasını seç"), color = c.primary, fontSize = 13.sp, modifier = Modifier.clickable { pickKnob.launch("image/*") }.padding(vertical = 8.dp))
}
