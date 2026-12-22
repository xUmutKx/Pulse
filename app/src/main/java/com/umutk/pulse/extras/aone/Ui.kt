@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.umutk.pulse.extras.aone

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.FluentMat
import com.umutk.pulse.FluentPaths
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PIcon
import com.umutk.pulse.PRadio
import com.umutk.pulse.PSlider
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.bevel
import com.umutk.pulse.colorOs
import com.umutk.pulse.extras.blackout.BadRed
import com.umutk.pulse.extras.blackout.OkGreen
import com.umutk.pulse.extras.blackout.boCardFill
import com.umutk.pulse.extras.blackout.readable
import com.umutk.pulse.extras.panels.PanelGlyphs
import com.umutk.pulse.oneUi
import com.umutk.pulse.onAccent
import com.umutk.pulse.win7Authentic
import com.umutk.pulse.win95Authentic
import com.umutk.pulse.xpAuthentic
import kotlinx.coroutines.launch

/** The pieces every page of A is built from. Colours, switches, sliders, buttons, dialogs and icons all come from the look the page is in. */

/** The colours of the page, by role, from the look. */
object Cs {
    val background: Color get() = T.bg
    val onSurface: Color get() = readable(T.text)
    val onSurfaceVariant: Color get() = readable(T.sub)
    val outline: Color get() = T.line
    val outlineVariant: Color get() = T.line
    val primary: Color get() = Hot
    val onPrimary: Color get() = OnHot
    /** A box on a card: a faint tint of the text colour on the card's own fill; pure black on AMOLED. */
    val surfaceContainer: Color get() = if (T.id == "amoled") Color.Black else lerp(boCardFill(), onSurface, .04f)
    val surfaceContainerHigh: Color get() = if (T.id == "amoled") Color.Black else lerp(boCardFill(), onSurface, .06f)
    val surfaceContainerHighest: Color get() = if (T.id == "amoled") Color(0xFF1A1A1A) else lerp(boCardFill(), onSurface, .1f)
}

/** The accent, solid, and the colour that reads on it. */
val Hot: Color get() = Look.accent.copy(alpha = 1f)
val OnHot: Color get() = onAccent(Hot)
/** Accent-coloured text on a card. */
val HotText: Color get() = readable(Hot)
val OkText: Color get() = readable(OkGreen)
val BadText: Color get() = readable(BadRed)

/** Text sizes, on top of the look's own font. */
object Ty {
    val titleBig: TextStyle @Composable get() = LocalTextStyle.current.copy(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold)
    val titleMedium: TextStyle @Composable get() = LocalTextStyle.current.copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
    val bodyLarge: TextStyle @Composable get() = LocalTextStyle.current.copy(fontSize = 15.sp, lineHeight = 20.sp)
    val bodyMedium: TextStyle @Composable get() = LocalTextStyle.current.copy(fontSize = 14.sp, lineHeight = 19.sp)
    val bodySmall: TextStyle @Composable get() = LocalTextStyle.current.copy(fontSize = 12.sp, lineHeight = 16.sp)
    val labelSmall: TextStyle @Composable get() = LocalTextStyle.current.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
}

val MonoStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp)

private fun corner(max: Dp): Dp = if (T.tabs) T.radius.coerceAtMost(3.dp) else if (T.material) max else T.radius.coerceAtMost(max)
fun boxShape(max: Dp = 14.dp) = RoundedCornerShape(corner(max))

// ───────────────────────── icons ─────────────────────────

/** Icon name used in A -> the key of the look's own icon set. */
private val PKEY = mapOf(
    "AccessTime" to "clock", "Schedule" to "clock", "Watch" to "clock", "Alarm" to "clock", "Assistant" to "voice", "Mic" to "voice", "AutoMode" to "refresh", "Autorenew" to "refresh", "Refresh" to "refresh",
    "RestartAlt" to "refresh", "Sync" to "refresh", "BackHand" to "touch", "PanTool" to "touch", "TouchApp" to "touch", "BatteryChargingFull" to "battery", "BatteryStd" to "battery", "BatteryFull" to "battery",
    "EnergySavingsLeaf" to "battery", "BrightnessAuto" to "light", "BrightnessHigh" to "light", "BrightnessLow" to "light", "BrightnessMedium" to "light", "LightMode" to "light", "WbSunny" to "light", "Contrast" to "eyeOff",
    "Camera" to "camera", "CameraAlt" to "camera", "PhotoCamera" to "camera", "Cancel" to "close", "Close" to "close", "Chat" to "chat", "Circle" to "record", "FiberManualRecord" to "record", "RadioButtonChecked" to "record",
    "ClearAll" to "clean", "CloudDownload" to "download", "Download" to "download", "Dashboard" to "gridView", "Widgets" to "gridView", "Apps" to "apps", "DesktopWindows" to "gpu", "DeviceThermostat" to "thermal", "Thermostat" to "thermal",
    "Devices" to "phone", "Smartphone" to "phone", "PhoneAndroid" to "phone", "TabletAndroid" to "tablet", "DragIndicator" to "menu", "Menu" to "menu", "ElectricBolt" to "bolt", "OfflineBolt" to "bolt", "FlashOn" to "bolt", "Bolt" to "bolt", "Power" to "bolt",
    "Emergency" to "warning", "Warning" to "warning", "ExpandLess" to "up", "SwipeUp" to "up", "VerticalAlignTop" to "up", "FactCheck" to "selectAll", "Rule" to "selectAll", "GraphicEq" to "tune", "Tune" to "tune",
    "Headphones" to "music", "Headset" to "music", "MusicNote" to "music", "Healing" to "wrench", "Build" to "wrench", "Keyboard" to "keyboard", "KeyboardHide" to "keyboard", "SpaceBar" to "keyboard", "Layers" to "copy", "ContentCopy" to "copy",
    "LocalHospital" to "heart", "MedicalServices" to "heart", "MonitorHeart" to "heart", "MyLocation" to "location", "LocationOn" to "location", "Navigation" to "compass", "NetworkCheck" to "speed", "Speed" to "speed",
    "NotificationsActive" to "bell", "Notifications" to "bell", "RingVolume" to "bell", "Numbers" to "calc", "Percent" to "calc", "Opacity" to "water", "OpenInBrowser" to "globe", "Public" to "globe", "Translate" to "globe",
    "PictureInPicture" to "pip", "Pin" to "pin", "PushPin" to "pin", "PlayCircle" to "play", "PlayArrow" to "play", "PlayDisabled" to "stop", "PowerOff" to "power", "PowerSettingsNew" to "power", "Security" to "shield", "VerifiedUser" to "shieldOk",
    "HealthAndSafety" to "shieldOk", "SettingsEthernet" to "link", "Snooze" to "sleep", "Bedtime" to "sleep", "SpatialAudioOff" to "volume", "Speaker" to "volume", "SpeakerGroup" to "volume", "SpeakerPhone" to "volume", "VolumeUp" to "volume",
    "SwapHoriz" to "sort", "UnfoldMore" to "sort", "SwapVert" to "sort", "Terminal" to "code", "Vibration" to "vibrate", "VideoLibrary" to "video", "Videocam" to "video", "VpnKey" to "key", "WbCloudy" to "cloud", "Cloud" to "cloud",
    "Wifi" to "wifi", "Work" to "storage", "Add" to "add", "ArrowBack" to "back", "BarChart" to "performance", "SignalCellularAlt" to "performance", "SignalCellular4Bar" to "performance", "CalendarMonth" to "calendar", "Event" to "calendar", "Today" to "calendar",
    "Check" to "check", "CheckCircle" to "check", "Edit" to "edit", "EditNote" to "edit", "ExpandMore" to "chevron", "FlashlightOn" to "flash", "FolderOpen" to "openFolder", "Fullscreen" to "fullscreen", "History" to "history", "Restore" to "restore",
    "Home" to "home", "Image" to "image", "PhotoLibrary" to "image", "Wallpaper" to "image", "Info" to "info", "Lock" to "lock", "LockOpen" to "unlock", "Memory" to "cpu", "Notes" to "notes", "OpenInNew" to "open", "Palette" to "palette",
    "ColorLens" to "palette", "Brush" to "palette", "ScreenRotation" to "rotate", "Screenshot" to "screenshot", "Search" to "search", "SearchOff" to "search", "Settings" to "settings", "Share" to "share", "SkipNext" to "forward", "KeyboardArrowRight" to "forward",
    "Star" to "star", "Timer" to "timer", "Undo" to "undo", "Visibility" to "eyeOn", "VisibilityOff" to "eyeOff", "RemoveRedEye" to "eyeOn", "Call" to "phone", "Extension" to "services", "AutoAwesome" to "startup", "DataUsage" to "filetypes",
)

/** Names the icon sets have no picture for: a line glyph on the 24 px grid, in the style of Fluent's regular icons. */
private val LINE = mapOf(
    "AirplanemodeActive" to "airplane", "BatterySaver" to "saver", "DataSaverOn" to "data", "DoNotDisturbOn" to "dnd", "Nfc" to "nfc", "VerticalSplit" to "split", "VolumeDown" to "voldown", "Dock" to "panel",
).mapNotNull { (k, v) -> PanelGlyphs.paths[v]?.let { k to it } }.toMap() + mapOf(
    "VolumeOff" to "M11 5L6 9H3v6h3l5 4z M15.5 9.5l5 5 M20.5 9.5l-5 5",
    "MusicOff" to "M9 18V9 M9 5.5L20 3v11 M9 18a3 3 0 1 1-6 0a3 3 0 1 1 6 0z M3 3l18 18",
    "NotificationsOff" to "M6 17v-6a6 6 0 0 1 9-5.2 M18 11v6l1.5 2H9 M10 21h4 M3 3l18 18",
    "WifiOff" to "M2.5 9a14 14 0 0 1 7-3.8 M13 5a14 14 0 0 1 8.5 4 M5.5 12.2a9.5 9.5 0 0 1 5-2.6 M8.6 15.4a5 5 0 0 1 6.8 0 M12 19h.01 M3 3l18 18",
    "WifiTethering" to "M12 11a2 2 0 1 0 0 4a2 2 0 1 0 0-4z M8 17a5.5 5.5 0 1 1 8 0 M5 20a10 10 0 1 1 14 0",
    "Cast" to "M3 8V6a1 1 0 0 1 1-1h16a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1h-6 M3 12a7 7 0 0 1 7 7 M3 15.5a3.5 3.5 0 0 1 3.5 3.5 M3 19h.01",
    "HorizontalRule" to "M4 12h16",
    "RadioButtonUnchecked" to "M12 4a8 8 0 1 0 0 16a8 8 0 1 0 0-16z",
)

/** An icon of A by name: the look's own icon set first, then the Fluent glyph of that name, then a line glyph. */
@Composable
fun AIcon(name: String, desc: String?, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current, size: Dp = 24.dp) {
    val m = if (desc != null) modifier.semantics { contentDescription = desc } else modifier
    PKEY[name]?.let { PIcon(it, tint, size, m); return }
    val fluent = FluentMat.map[name]
    val line = LINE[name]
    if (fluent == null && line == null) { PIcon("info", tint, size, m); return }
    val paths = remember(name) { (fluent ?: listOf(line!!)).map { PathParser().parsePathString(it).toPath().apply { if (fluent != null) fillType = PathFillType.EvenOdd } } }
    Canvas(m.size(size)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            paths.forEach { if (fluent != null) drawPath(it, tint) else drawPath(it, tint, style = Stroke(1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        }
    }
}

/** The same icon as a plain tinted glyph in every look (the pictures of the classic looks cannot take a colour): for the drawn phones and panels. */
@Composable
fun AGlyph(name: String, desc: String?, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current, size: Dp = 24.dp) {
    val m = if (desc != null) modifier.semantics { contentDescription = desc } else modifier
    val key = PKEY[name]?.let { if (it == "tablet") "phone" else it }
    val own = key?.let { FluentPaths.map[it] }
    val mat = if (own == null) FluentMat.map[name] else null
    val line = LINE[name]
    val stroke = own == null && mat == null && line != null
    val raw = own ?: mat ?: line?.let { listOf(it) } ?: FluentPaths.map["info"].orEmpty()
    val paths = remember(name) { raw.map { PathParser().parsePathString(it).toPath().apply { if (mat != null) fillType = PathFillType.EvenOdd } } }
    Canvas(m.size(size)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            paths.forEach { if (stroke) drawPath(it, tint, style = Stroke(1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)) else drawPath(it, tint) }
        }
    }
}

@Composable
fun AIconButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.defaultMinSize(40.dp, 40.dp).clip(if (T.tabs) boxShape() else CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) { content() }
}

/** An icon in front of a row. The classic looks show the bare picture, the others put it on a soft round. */
@Composable
fun IconBadge(icon: String, size: Int = 38, tint: Color = Cs.onSurface, bg: Color = Cs.surfaceContainerHighest) {
    if (T.tabs) { Box(Modifier.size(size.dp), contentAlignment = Alignment.Center) { AIcon(icon, null, tint = Cs.onSurface, size = (size * 0.62f).dp) }; return }
    Box(Modifier.size(size.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) { AIcon(icon, null, tint = tint, size = (size * 0.54f).dp) }
}

// ───────────────────────── sections and rows ─────────────────────────

@Composable
fun Label(text: String, modifier: Modifier = Modifier) =
    Text(tl(text), modifier.padding(top = 16.dp, bottom = 6.dp, start = 4.dp), style = Ty.titleMedium, color = Cs.onSurface)

@Composable
fun NCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    PCard(modifier) { CompositionLocalProvider(LocalContentColor provides Cs.onSurface) { content() } }
}

/** A section that folds: its title with a chevron, and the card under it. Opened by itself when a search result points into the page. */
@Composable
fun Sec(title: String, start: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable(title) { mutableStateOf(start) }
    LaunchedEffect(Unit) { if (Focus.title != null) open = true }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(boxShape()).clickable { open = !open }.padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(tl(title), Modifier.weight(1f), style = Ty.titleMedium, color = Cs.onSurface)
        PIcon("chevron", Cs.onSurfaceVariant, 20.dp, Modifier.rotate(if (open) 180f else 0f))
    }
    if (open) NCard(content = content)
}

/** The small buttons of a card, wrapped over lines. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActRow(content: @Composable FlowRowScope.() -> Unit) =
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)

@Composable
fun ActBtn(text: String, danger: Boolean = false, onClick: () -> Unit) = PButton(tl(text), danger = danger, compact = true, onClick = onClick)

@Composable
fun NButton(text: String, modifier: Modifier = Modifier, danger: Boolean = false, onClick: () -> Unit) = PButton(tl(text), modifier, danger = danger, onClick = onClick)

@Composable
fun NOutlined(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) = PButton(tl(text), modifier, compact = true, onClick = onClick)

@Composable
private fun RowTexts(title: String, d: String?, modifier: Modifier) = Column(modifier) {
    Text(tl(title), style = Ty.bodyLarge, color = Cs.onSurface)
    if (d != null) Text(d, style = Ty.bodySmall, color = Cs.onSurfaceVariant)
}

@Composable
fun SettingRow(title: String, sub: String? = null, icon: String? = null, onClick: (() -> Unit)? = null, trailing: @Composable (() -> Unit)? = null) {
    val info = remember(title, L.en) { infoFor(title) }
    var sheet by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (info != null && matchesFocus(title)) { Focus.title = null; sheet = true } }
    if (sheet && info != null) InfoSheet(title, info, null, {}) { sheet = false }
    val click: (() -> Unit)? = onClick ?: info?.let { { sheet = true } }
    Row(
        Modifier.fillMaxWidth().clip(boxShape()).then(if (click != null) Modifier.clickable(onClick = click) else Modifier).heightIn(min = 48.dp).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) { IconBadge(icon); Spacer(Modifier.width(12.dp)) }
        RowTexts(title, sub?.let { tl(it) }?.takeIf { !it.contains('_') || it.contains(' ') } ?: info?.text, Modifier.weight(1f))
        if (trailing != null) { Spacer(Modifier.width(8.dp)); trailing() }
        else if (onClick != null) PIcon("chevron", Cs.onSurfaceVariant, 20.dp, Modifier.rotate(-90f))
    }
}

@Composable
fun SwitchRow(title: String, sub: String? = null, checked: Boolean, icon: String? = null, onChange: (Boolean) -> Unit) {
    val info = remember(title, L.en) { infoFor(title) }
    var sheet by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (info != null && matchesFocus(title)) { Focus.title = null; sheet = true } }
    if (sheet && info != null) InfoSheet(title, info, checked, onChange) { sheet = false }
    Row(Modifier.fillMaxWidth().clip(boxShape()).clickable { if (info != null) sheet = true else onChange(!checked) }.heightIn(min = 48.dp).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { IconBadge(icon, tint = if (checked) OnHot else Cs.onSurface, bg = if (checked) Hot else Cs.surfaceContainerHighest); Spacer(Modifier.width(12.dp)) }
        RowTexts(title, sub?.let { tl(it) }?.takeIf { !it.contains('_') || it.contains(' ') } ?: info?.text, Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        PSwitch(checked, onChange)
    }
}

/** A switch bound to one system setting: read directly, written with root. */
@Composable
fun SettingSwitch(title: String, ns: Ns, key: String, sub: String? = null, on: String = "1", off: String = "0", after: String = "", icon: String? = null) {
    val ctx = LocalContext.current
    var v by remember { mutableStateOf(ctx.readSetting(ns, key) == on) }
    // a refused write puts the switch back to what the phone really has
    val su = rememberSu { r -> if (!r.ok) v = ctx.readSetting(ns, key) == on }
    SwitchRow(title, sub, v, icon) { n ->
        v = n
        su(put(ns, key, if (n) on else off) + if (after.isNotEmpty()) "; $after" else "")
    }
}

/** A switch bound to one of A's own preferences. */
@Composable
fun FlagSwitch(title: String, key: String, sub: String? = null, icon: String? = null, onChange: (Boolean) -> Unit = {}) {
    val ctx = LocalContext.current
    var v by remember { mutableStateOf(Rules.flag(ctx, key)) }
    SwitchRow(title, sub, v, icon) { v = it; Rules.setFlag(ctx, key, it); onChange(it) }
}

/** One choice out of a few: a full-width row with the current value, and a radio list in a dialog. */
@Composable
fun <K> ChoiceRow(title: String, options: List<Pair<K, String>>, cur: K?, icon: String? = null, iconOf: ((K) -> String)? = null, onPick: (K) -> Unit) {
    var open by remember { mutableStateOf(false) }
    SettingRow(title, options.firstOrNull { it.first == cur }?.second?.let { tl(it) } ?: "–", icon ?: cur?.let { c -> iconOf?.invoke(c) }, onClick = { open = true })
    if (open) PickDialog(title, options, cur, true, iconOf, { open = false }) { open = false; onPick(it) }
}

/** A row that adds an entry: the list opens in a dialog and, with [stay], stays open so several can be added one after the other. */
@Composable
fun <K> AddRow(title: String, options: List<Pair<K, String>>, iconOf: ((K) -> String)? = null, icon: String = "Add", stay: Boolean = true, onPick: (K) -> Unit) {
    if (options.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    SettingRow(title, null, icon, onClick = { open = true })
    if (open) PickDialog(title, options, null, false, iconOf, { open = false }) { if (!stay) open = false; onPick(it) }
}

@Composable
fun <K> PickDialog(title: String, options: List<Pair<K, String>>, cur: K?, radio: Boolean, iconOf: ((K) -> String)?, onDismiss: () -> Unit, onPick: (K) -> Unit) {
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(tl(title)) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                options.forEach { (k, n) ->
                    Row(Modifier.fillMaxWidth().clip(boxShape(8.dp)).clickable { onPick(k) }.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (radio) { PRadio(k == cur) { onPick(k) }; Spacer(Modifier.width(4.dp)) }
                        if (iconOf != null) { AIcon(iconOf(k), null, tint = Cs.onSurface, size = 20.dp); Spacer(Modifier.width(10.dp)) }
                        Text(tl(n), Modifier.weight(1f), style = Ty.bodyLarge, color = Cs.onSurface)
                    }
                }
            }
        },
        confirmButton = { PButton(tl("KAPAT"), onClick = onDismiss) },
    )
}

@Composable
fun ValueSlider(title: String, value: Float, range: ClosedFloatingPointRange<Float>, steps: Int = 0, fmt: (Float) -> String, onChange: (Float) -> Unit, onDone: (Float) -> Unit) {
    var cur by remember(value) { mutableFloatStateOf(value) }
    val change by rememberUpdatedState(onChange)
    val done by rememberUpdatedState(onDone)
    fun snap(v: Float): Float {
        val c = v.coerceIn(range.start, range.endInclusive)
        if (steps <= 0) return c
        val unit = (range.endInclusive - range.start) / (steps + 1)
        return (range.start + Math.round((c - range.start) / unit) * unit).coerceIn(range.start, range.endInclusive)
    }
    Column(Modifier.padding(vertical = 4.dp)) {
        Row {
            Text(tl(title), Modifier.weight(1f), style = Ty.bodyLarge, color = Cs.onSurface)
            Text(fmt(cur), style = Ty.bodyMedium, color = Cs.onSurfaceVariant)
        }
        PSlider(cur.coerceIn(range.start, range.endInclusive), { v -> cur = snap(v); change(cur) }, range, onDone = { done(cur) })
    }
}

/** A text box in the look's own frame. [number] opens the digit keyboard, [trailing] sits at the end of the box. */
@Composable
fun AField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, hint: String = "", singleLine: Boolean = true, mono: Boolean = false, number: Boolean = false, search: Boolean = false,
    maxLines: Int = if (singleLine) 1 else 8, trailing: (@Composable () -> Unit)? = null) {
    val t = T
    val white = win95Authentic || win7Authentic || xpAuthentic
    val ink = if (white) Color.Black else t.text
    val sub = if (white) Color(0xFF6D6D6D) else t.sub
    val shape = RoundedCornerShape(if (white || t.tabs) 0.dp else if (oneUi || colorOs) 20.dp else if (t.material) 14.dp else t.radius.coerceAtMost(8.dp))
    val box = when {
        white -> Modifier.background(Color.White).then(if (win95Authentic) Modifier.bevel(false) else Modifier.border(1.dp, Color(if (win7Authentic) 0xFFABADB3 else 0xFF7F9DB9)))
        t.id == "amoled" -> Modifier.background(Color.Black, shape).border(1.dp, t.text.copy(alpha = .28f), shape)
        t.material -> Modifier.background(t.text.copy(alpha = .06f), shape)
        else -> Modifier.background(if (t.dark) Color.White.copy(alpha = .06f) else Color.White, shape).border(1.dp, t.line, shape)
    }
    val style = LocalTextStyle.current.copy(color = ink, fontSize = if (mono) 13.sp else 14.sp).let { if (mono) it.copy(fontFamily = FontFamily.Monospace) else it }
    BasicTextField(value, onChange, modifier.heightIn(min = 44.dp).then(box), singleLine = singleLine, maxLines = maxLines, textStyle = style, cursorBrush = SolidColor(ink),
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        decorationBox = { inner ->
            Row(Modifier.padding(start = 12.dp, end = if (trailing != null) 2.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (search) { PIcon("search", sub, 16.dp); Spacer(Modifier.width(8.dp)) }
                Box(Modifier.weight(1f).padding(vertical = 10.dp)) { if (value.isEmpty()) Text(hint, color = sub, fontSize = 14.sp, maxLines = 1); inner() }
                trailing?.invoke()
            }
        })
}

/** Runs a root command and says how it went. */
@Composable
fun rememberSu(quiet: Boolean = false, onResult: (Res) -> Unit = {}): (String) -> Unit {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val result by rememberUpdatedState(onResult)
    return remember(quiet) {
        { cmd: String ->
            scope.launch {
                val r = Root.exec(cmd)
                result(r)
                if (!r.ok) Toast.makeText(ctx, if (Root.available == false) tl("ROOT YOK") else tl("Hata: ") + r.err.ifBlank { r.out }.take(160).ifBlank { "${r.code}" }, Toast.LENGTH_SHORT).show()
                else if (!quiet) Toast.makeText(ctx, tl("✓ Uygulandı"), Toast.LENGTH_SHORT).show()
            }
            Unit
        }
    }
}

@Composable
fun Confirm(title: String, text: String, onYes: () -> Unit, onDismiss: () -> Unit) {
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(tl(title)) },
        text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) { Text(tl(text), color = Cs.onSurface) } },
        confirmButton = { PButton(tl("EVET"), danger = true) { onYes(); onDismiss() } },
        dismissButton = { PButton(tl("VAZGEÇ"), onClick = onDismiss) },
        warn = true,
    )
}

/** An action that is asked about first: `val ask = rememberAsk(); ask(title, text) { … }`. */
@Composable
fun rememberAsk(): (String, String, () -> Unit) -> Unit {
    var cur by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }
    cur?.let { (t, x, go) -> Confirm(t, x, onYes = go, onDismiss = { cur = null }) }
    return remember { { t: String, x: String, go: () -> Unit -> cur = Triple(t, x, go) } }
}

@Composable
fun Hint(text: String) = Text(tl(text), style = Ty.bodySmall, color = Cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 2.dp))

@Composable
fun NDivider() = Box(Modifier.fillMaxWidth().padding(vertical = 2.dp).height(1.dp).background(Cs.outlineVariant))

/** A few fixed colours (hex, without the alpha) to pick from. */
@Composable
fun Swatches(colors: List<String>, cur: String?, onPick: (String) -> Unit) = ActRow {
    val shape = if (T.tabs) boxShape() else CircleShape
    colors.forEach { c ->
        val on = cur == c
        Box(Modifier.size(38.dp).clip(shape).background(Color(("FF$c").toLong(16))).border(if (on) 3.dp else 1.dp, if (on) Hot else Cs.outline, shape).clickable { onPick(c) })
    }
}

/** Packages the phone cannot start or be used without: they are never frozen from here. */
fun isVital(c: android.content.Context, pkg: String): Boolean {
    if (pkg in VITAL || pkg == PKG) return true
    val home = runCatching { c.packageManager.resolveActivity(android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName }.getOrNull()
    val ime = runCatching { android.provider.Settings.Secure.getString(c.contentResolver, "default_input_method")?.substringBefore('/') }.getOrNull()
    return pkg == home || pkg == ime
}

private val VITAL = setOf("android", "com.android.systemui", "com.android.settings", "com.android.phone", "com.android.server.telecom", "com.android.shell", "com.android.providers.settings", "com.android.providers.telephony",
    "com.android.providers.media", "com.android.providers.media.module", "com.google.android.providers.media.module", "com.android.providers.contacts", "com.android.providers.downloads", "com.android.externalstorage",
    "com.android.permissioncontroller", "com.google.android.permissioncontroller", "com.android.packageinstaller", "com.google.android.packageinstaller", "com.android.webview", "com.google.android.webview",
    "com.android.networkstack", "com.google.android.networkstack", "com.android.nfc", "com.android.bluetooth", "com.android.keychain", "com.android.location.fused", "com.samsung.android.incallui", "com.android.incallui",
    "com.topjohnwu.magisk", "me.weishu.kernelsu")
