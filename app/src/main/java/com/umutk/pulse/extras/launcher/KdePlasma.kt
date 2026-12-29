package com.umutk.pulse.extras.launcher

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/*
 * Kali on KDE Plasma: the panel (the launcher button, the icon task manager that joins the pinned and the open programs, the pager, the tray, the clock),
 * the application launcher, and the pop-ups of the tray and the clock. The pop-ups also serve the Xfce desktops, whose tray and clock had none.
 */
internal object Plasma {
    /** Whether [look] is Kali on KDE Plasma. */
    fun on(look: String) = look == "kali" && lxDesk(Distro.KALI) == "kde"
    fun atTop() = LauncherPrefs.lxStr("kde.pos", "bottom") == "top"
    /** Plasma 6: the panel floats, and settles against the edge while a window fills the screen. */
    fun floats() = LauncherPrefs.lxOn("kde.float", true)
    fun floating() = floats() && DesktopWindows.list.none { it.max && !it.min && it.ws == LinuxDesk.ws }
    fun centred() = LauncherPrefs.lxOn("kde.center", false)
    /** How solid the panel is, 0..1. */
    fun solid(): Float = when (LauncherPrefs.lxStr("kde.see", "0")) { "25" -> .75f; "50" -> .5f; "75" -> .25f; else -> 1f }
    fun bar(): Dp = when (LauncherPrefs.lxStr("kde.size", "m")) { "s" -> 38.dp; "l" -> 56.dp; else -> 46.dp }
    fun height(): Dp = bar() + if (floating()) 12.dp else 0.dp
    /** The windows' animations; none in the light mode. */
    fun anim(look: String) = on(look) && LauncherPrefs.lxOn("kde.anim", true) && !LauncherPrefs.lxOn("lite", false)
    // Kali's own colour scheme (kali-themes: KaliDark.colors): one grey for everything, the blue of the highlight; the raised and the sunken parts are Breeze's shades of it
    private val mix get() = LinuxMix.of("kali")
    val bg get() = mix?.base ?: Color(0xFF23252E); val card get() = mix?.up(.05f) ?: Color(0xFF2D3039); val line get() = mix?.up(.16f) ?: Color(0xFF43464F); val well get() = mix?.down(.22f) ?: Color(0xFF1B1D24)
    val hi get() = LinuxMix.accentOf("kali") ?: Color(0xFF2777FF); val dim get() = mix?.up(.55f) ?: Color(0xFF9A9FAA)
    /** KRunner is open. */
    var runner by mutableStateOf(false)
    /** Where each program's button stands on the panel: a window that is minimised flies there and comes back from there. */
    val taskAt = HashMap<String, Offset>()
    /** The desktops whose tray and clock open these pop-ups. */
    fun flyouts(look: String) = look in LINUX_LOOKS && (look == "kali" || lxXfce(look) || (look == "debian" && !isDebGnome(look)))
}

/** A small button of the panel: it lights up under the pointer and while what it opened is open. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PanelButton(d: Distro, on: Boolean, modifier: Modifier = Modifier, onLong: (() -> Unit)? = null, onClick: () -> Unit, content: @Composable () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val hover by src.collectIsHoveredAsState()
    Box(modifier.fillMaxHeight().padding(vertical = 2.dp).clip(RoundedCornerShape(4.dp)).background(if (on) Color(0x38FFFFFF) else if (hover) Color(0x1FFFFFFF) else Color.Transparent)
        .hoverable(src).combinedClickable(interactionSource = src, indication = null, onLongClick = onLong, onClick = onClick), contentAlignment = Alignment.Center) { content() }
}

/** The panel of Plasma. */
@Composable
internal fun PlasmaPanel(state: LauncherState, d: Distro, modifier: Modifier, edge: Dp) {
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val shape = RoundedCornerShape(if (Plasma.floating()) 10.dp else 0.dp)
    Box(modifier.then(if (Plasma.floating()) Modifier.padding(horizontal = 8.dp, vertical = 6.dp).shadow(if (Plasma.solid() == 1f) 6.dp else 0.dp, shape) else Modifier)
        .clip(shape).then(if (SpaceKit.bar(d.id)) Modifier.spaceGlass(Plasma.atTop(), if (Plasma.floating()) 10.dp else 0.dp) else Modifier.background(Plasma.bg.copy(alpha = Plasma.solid()))).then(if (Plasma.floating()) Modifier.border(1.dp, Plasma.line, shape) else Modifier)) {
        Row(Modifier.fillMaxSize().padding(horizontal = if (Plasma.floating()) 4.dp else maxOf(4.dp, edge)), verticalAlignment = Alignment.CenterVertically) {
            PanelButton(d, LauncherSession.startOpen, Modifier.width(40.dp), onLong = { Plasma.runner = true }, onClick = { LauncherSession.quickOpen = false; LauncherSession.clockOpen = false; LauncherSession.startOpen = !LauncherSession.startOpen }) {
                MixLogo(d.id, (Plasma.bar() - 16.dp).coerceIn(22.dp, 34.dp)) { KaliPicture("kde-start.png", (Plasma.bar() - 14.dp).coerceIn(24.dp, 36.dp)) { XfceMenuPicture(d, 26.dp) } }
            }
            if (LinuxDesk.count() > 1 && LauncherPrefs.lxOn("kde.pager", true)) PlasmaPager(Plasma.bar())
            if (Plasma.centred()) Spacer(Modifier.weight(1f))
            PlasmaTasks(state, d, if (Plasma.centred()) Modifier.weight(6f, fill = false) else Modifier.weight(1f))
            if (Plasma.centred()) Spacer(Modifier.weight(1f))
            if (SpaceKit.bar(d.id)) SpaceDials(d, wide, Plasma.bar())
            PlasmaTray(d, wide)
        }
    }
}

/** The icon task manager: the pinned programs and the open windows as one row; a line at the panel's inner edge marks what is open, a wider one what is in front. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlasmaTasks(state: LauncherState, d: Distro, modifier: Modifier) {
    val ctx = LocalContext.current
    val here = DesktopWindows.list.filter { it.ws == LinuxDesk.ws }
    val front = here.filter { !it.min }.maxByOrNull { it.z }
    val own = remember(LauncherPrefs.lx) { LinuxApps.entries("kali").filter { it.pkg == "pulse:x:page:terminal" || it.pkg == "pulse:x:page:filestabs" } }
    val pins = (own + state.dock).distinctBy { it.pkg }
    val icon = (Plasma.bar() - 18.dp).coerceIn(20.dp, 34.dp)
    @Composable fun Item(open: DWin?, active: Boolean, click: () -> Unit, long: (() -> Unit)?, picture: @Composable () -> Unit) {
        var at by remember { mutableStateOf(Offset.Zero) }
        Box(Modifier.width(icon + 12.dp).fillMaxHeight().onGloballyPositioned { at = it.positionInRoot(); if (open != null) Plasma.taskAt[open.start] = at + Offset(it.size.width / 2f, it.size.height / 2f) }) {
            PanelButton(d, active, Modifier.fillMaxSize(), onLong = {
                LauncherSession.pressAt = at
                if (open != null) LinuxDesk.winMenu = open else long?.invoke()
            }, onClick = click) { if (open != null && SpaceKit.bar(d.id)) Box(Modifier.fillMaxSize().spacePad(active)); picture() }
            if (open != null) Box(Modifier.align(if (Plasma.atTop()) Alignment.BottomCenter else Alignment.TopCenter).fillMaxWidth(if (active) 1f else .5f).height(2.dp)
                .background(if (active) Plasma.hi else if (open.min) Color(0x66FFFFFF) else Color(0xAAFFFFFF)))
        }
    }
    Row(modifier.fillMaxHeight().horizontalScroll(rememberScrollState()).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        pins.forEach { app ->
            val route = app.pkg.removePrefix("pulse:x:")
            val w = if (app.pkg.startsWith("pulse:x:")) here.firstOrNull { it.start == route } else null
            Item(w, w != null && w === front, {
                if (w != null) { if (w === front) DesktopWindows.minimize(w) else { w.min = false; DesktopWindows.front(w) } }
                else if (app.pkg.startsWith("pulse:x:")) openDesktopItem(ctx, app.pkg, "kali") else state.open(app)
            }, if (app.pkg.startsWith("pulse:x:")) null else { { state.longPress(app) } }) { LaunchAppPicture(app, icon, d.accent, Color.White) }
        }
        val pinned = pins.map { it.pkg.removePrefix("pulse:x:") }.toSet()
        here.filter { it.start !in pinned }.forEach { w ->
            Item(w, w === front, { if (w === front) DesktopWindows.minimize(w) else { w.min = false; DesktopWindows.front(w) } }, null) {
                val key = FlatRemix.keyOf("pulse:x:" + w.start)
                if (key != null) FlatRemixIcon(key, icon) else PIcon(taskbarIconKey(w.start), d.text, icon - 4.dp)
            }
        }
    }
}

/** What the tray shows, read together. */
private class TrayNow(val wifi: Int, val wired: Boolean, val bt: Boolean, val vol: Int, val bat: Int, val charging: Boolean)

/** Wi-Fi: -1 not connected, 0..4 its bars. Sound: 0 muted .. 3 loud. */
private fun trayNow(c: Context): TrayNow {
    val cm = c.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
    val caps = if (android.os.Build.VERSION.SDK_INT >= 23) runCatching { cm.getNetworkCapabilities(cm.activeNetwork) }.getOrNull() else null
    @Suppress("DEPRECATION")
    val rssi = runCatching { (c.applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager).connectionInfo?.rssi }.getOrNull() ?: -100
    @Suppress("DEPRECATION")
    val bars = when { caps == null -> -1; caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) -> android.net.wifi.WifiManager.calculateSignalLevel(rssi, 5); else -> 4 }
    val am = c.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
    val v = am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC); val max = am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val bm = c.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager
    @Suppress("DEPRECATION")
    val bt = runCatching { android.bluetooth.BluetoothAdapter.getDefaultAdapter()?.isEnabled == true }.getOrDefault(false)
    return TrayNow(bars, caps?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) == true, bt, if (v == 0) 0 else 1 + (v * 2 / max).coerceAtMost(2),
        bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100), android.os.Build.VERSION.SDK_INT >= 23 && bm.isCharging)
}

/** The system tray and the digital clock. */
@Composable
private fun PlasmaTray(d: Distro, wide: Boolean) {
    val ctx = LocalContext.current
    var t by remember { mutableStateOf<TrayNow?>(null) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedVisible(Unit) { while (true) { t = withContext(Dispatchers.IO) { runCatching { trayNow(ctx) }.getOrNull() }; now = System.currentTimeMillis(); delay(3000) } }
    PanelButton(d, LauncherSession.quickOpen, Modifier.padding(start = 4.dp), onClick = { LauncherSession.clockOpen = false; LauncherSession.quickOpen = !LauncherSession.quickOpen }) {
        Row(Modifier.padding(horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            val s = t
            val net = when { s == null || s.wifi < 0 -> "network-wireless-signal-none"; s.wired -> "network-wired"; s.wifi == 4 -> "network-wireless-signal-excellent"; s.wifi == 3 -> "network-wireless-signal-good"; s.wifi == 2 -> "network-wireless-signal-ok"; else -> "network-wireless-signal-weak" }
            KaliPicture("panel/$net.png", 16.dp) { PIcon("wifi", d.text, 15.dp) }
            if (wide) PIcon(if (Plasma.atTop()) "chevron" else "up", d.text, 11.dp)
            if (s?.bt == true && wide) PIcon("tool_buds", d.text, 14.dp)
            KaliPicture("panel/audio-volume-${when (s?.vol) { 0 -> "muted"; 1 -> "low"; 2 -> "medium"; else -> "high" }}.png", 16.dp) { PIcon("volume", d.text, 15.dp) }
            val b = s?.bat ?: 100; val key = when { b >= 80 -> "full"; b >= 40 -> "good"; b >= 15 -> "low"; else -> "caution" }
            KaliPicture("panel/battery-$key${if (s?.charging == true && key != "caution") "-charging" else ""}.png", 16.dp) { PIcon("battery", d.text, 15.dp) }
            if (wide) Text("$b%", color = d.text, fontSize = 11.sp, maxLines = 1)
        }
    }
    PanelButton(d, false, onClick = { openDesktopItem(ctx, "pulse:x:linux:notify", d.id) }) { Box(Modifier.padding(horizontal = 5.dp)) { KaliPicture("panel/notification-active.png", 16.dp) { PIcon("bell", d.text, 15.dp) } } }
    PanelButton(d, LauncherSession.clockOpen, onClick = { LauncherSession.quickOpen = false; LauncherSession.clockOpen = !LauncherSession.clockOpen }) {
        Column(Modifier.padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm" else "h:mm a", Locale.getDefault()).format(Date(now)), color = d.text, fontSize = 14.sp, lineHeight = 16.sp, maxLines = 1)
            if (Plasma.bar() > 40.dp) Text(java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT).format(Date(now)), color = d.text, fontSize = 11.sp, lineHeight = 12.sp, maxLines = 1)
        }
    }
    // Peek at Desktop, the last button of Kali's panel: a small screen
    PanelButton(d, false, Modifier.width(30.dp), onLong = { LauncherSession.taskViewOpen = true }, onClick = { LinuxDesk.showDesktop(d.id) }) {
        Canvas(Modifier.size(14.dp)) {
            val t = 1.2.dp.toPx()
            drawRoundRect(d.text, Offset(t / 2, t / 2), Size(size.width - t, size.height - t), CornerRadius(1.5.dp.toPx()), style = Stroke(t))
            drawRect(d.text, Offset(t, size.height - 4.dp.toPx()), Size(size.width - 2 * t, t))
        }
    }
}

/** The pop-ups of the tray (the quick settings) and of the clock (the calendar), over the desktop beside its panel. */
@Composable
internal fun PlasmaFlyouts(look: String) {
    if (!Plasma.flyouts(look) || (!LauncherSession.quickOpen && !LauncherSession.clockOpen)) return
    val d = distro(look); val kde = Plasma.on(look)
    val top = if (kde) Plasma.atTop() else if (E17.on(look)) E17.top() else lxXfce(look)
    val h = if (kde) Plasma.height() else if (E17.on(look)) E17.height() else SpaceKit.barHeight(look, if (lxXfce(look)) 30.dp else 44.dp)
    fun shut() { LauncherSession.quickOpen = false; LauncherSession.clockOpen = false }
    androidx.activity.compose.BackHandler { shut() }
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { shut() } }.statusBarsPadding().navigationBarsPadding()
        .padding(top = if (top) h + 6.dp else 6.dp, bottom = if (top) 6.dp else h + 6.dp, start = 6.dp, end = 6.dp), contentAlignment = if (top) Alignment.TopEnd else Alignment.BottomEnd) {
        val shape = RoundedCornerShape(8.dp)
        Column(Modifier.widthIn(max = 330.dp).fillMaxWidth(.94f).shadow(12.dp, shape).clip(shape).background(Plasma.bg).border(1.dp, Plasma.line, shape).pointerInput(Unit) { detectTapGestures { } }
            .verticalScroll(rememberScrollState()).padding(12.dp)) {
            if (LauncherSession.clockOpen) CalendarPage(d) else QuickPage(d, ::shut)
        }
    }
}

/** A level that is dragged or tapped anywhere along its track. */
@Composable
private fun Level(icon: String, v: Float, d: Distro, set: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, d.text, 17.dp)
        Box(Modifier.padding(start = 12.dp).weight(1f).height(26.dp)
            .pointerInput(Unit) { detectTapGestures { set((it.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { c, _ -> c.consume(); set((c.position.x / size.width).coerceIn(0f, 1f)) } }, contentAlignment = Alignment.CenterStart) {
            Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color(0xFF465061)))
            Box(Modifier.fillMaxWidth(v.coerceIn(0f, 1f)).height(5.dp).clip(CircleShape).background(d.accent))
            Row(Modifier.fillMaxWidth()) {
                if (v > .001f) Spacer(Modifier.weight(v.coerceIn(.001f, 1f)))
                Box(Modifier.size(16.dp).clip(CircleShape).background(Color(0xFFF2F4F8)))
                if (v < .999f) Spacer(Modifier.weight((1f - v).coerceIn(.001f, 1f)))
            }
        }
        Text("${(v * 100).toInt()}%", color = d.sub, fontSize = 11.sp, textAlign = TextAlign.End, modifier = Modifier.width(38.dp))
    }
}

@Composable
private fun QuickPage(d: Distro, shut: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager }
    val max = remember { am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableFloatStateOf(am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) / max.toFloat()) }
    var bri by remember { mutableFloatStateOf(runCatching { android.provider.Settings.System.getInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS) / 255f }.getOrDefault(.5f)) }
    var rev by remember { mutableIntStateOf(0) }
    val tiles = remember { listOf("Wi-Fi", "Bluetooth", "Airplane mode", "Quiet hours", "Location", "Rotation lock", "Cellular", "Flashlight").mapNotNull { n -> QUICK.firstOrNull { it.en == n } } }
    val ons = remember(rev) { tiles.map { runCatching { it.state?.invoke(ctx) == true }.getOrDefault(false) } }
    tiles.chunked(4).forEachIndexed { r, row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            row.forEachIndexed { i, q ->
                val on = ons[r * 4 + i]
                Column(Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(if (on) d.accent else Plasma.card).clickable { q.run(ctx); scope.launch { delay(500); rev++; delay(1200); rev++ } }.padding(vertical = 8.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    com.umutk.pulse.Icon(q.icon, null, Modifier.size(19.dp), tint = if (on) Color.White else d.text)
                    Text(tr(q.en, q.trName), color = if (on) Color.White else d.sub, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
    Level("volume", vol, d) { vol = it; runCatching { am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (it * max).toInt(), 0) } }
    Level("light", bri, d) { v ->
        val may = android.os.Build.VERSION.SDK_INT < 23 || android.provider.Settings.System.canWrite(ctx)
        if (may) { bri = v; runCatching { android.provider.Settings.System.putInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, (v * 255).toInt().coerceIn(1, 255)) } }
        else { shut(); runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }
    @Composable fun Line(icon: String, label: String, value: String, on: () -> Unit) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable { shut(); on() }.padding(horizontal = 4.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, d.text, 17.dp); Text(label, color = d.text, fontSize = 13.sp, modifier = Modifier.padding(start = 12.dp).weight(1f)); Text(value, color = d.sub, fontSize = 12.sp, maxLines = 1)
    }
    val bm = remember { ctx.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager }
    Line("battery", tr("Battery", "Pil"), "${bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)}%") { runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_POWER_USAGE_SUMMARY).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    Line("bell", tr("Notifications", "Bildirimler"), "") { openDesktopItem(ctx, "pulse:x:linux:notify", d.id) }
    Line("clipboard", tr("Clipboard", "Pano"), "") { openDesktopItem(ctx, "pulse:x:linux:clip", d.id) }
    Line("settings", tr("System Settings", "Sistem Ayarları"), "") { openLinuxSettings(ctx, d.id) }
}

/** The month, with the arrows to go to others; today is marked. */
@Composable
private fun CalendarPage(d: Distro) {
    var off by remember { mutableIntStateOf(0) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedVisible(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    Text(SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm:ss" else "h:mm:ss a", Locale.getDefault()).format(Date(now)), color = d.text, fontSize = 30.sp, fontWeight = FontWeight.Light)
    Text(SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date(now)), color = d.sub, fontSize = 13.sp)
    val today = Calendar.getInstance().apply { timeInMillis = now }
    val m = Calendar.getInstance().apply { timeInMillis = now; set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, off) }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(SimpleDateFormat("LLLL yyyy", Locale.getDefault()).format(m.time), color = d.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).clickable { off = 0 })
        Box(Modifier.size(34.dp).clip(CircleShape).clickable { off-- }, contentAlignment = Alignment.Center) { PIcon("back", d.text, 14.dp) }
        Box(Modifier.size(34.dp).clip(CircleShape).clickable { off++ }, contentAlignment = Alignment.Center) { PIcon("forward", d.text, 14.dp) }
    }
    val first = m.firstDayOfWeek
    val names = java.text.DateFormatSymbols.getInstance().shortWeekdays
    Row(Modifier.fillMaxWidth()) { (0..6).forEach { i -> Text(names[(first - 1 + i) % 7 + 1].take(3), color = d.sub, fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) } }
    val lead = (m.get(Calendar.DAY_OF_WEEK) - first + 7) % 7; val days = m.getActualMaximum(Calendar.DAY_OF_MONTH)
    (0 until (lead + days + 6) / 7).forEach { r ->
        Row(Modifier.fillMaxWidth()) {
            (0..6).forEach { c ->
                val n = r * 7 + c - lead + 1
                val on = off == 0 && n == today.get(Calendar.DAY_OF_MONTH)
                Box(Modifier.weight(1f).height(34.dp), contentAlignment = Alignment.Center) {
                    if (n in 1..days) Box(Modifier.size(30.dp).clip(CircleShape).background(if (on) d.accent else Color.Transparent), contentAlignment = Alignment.Center) { Text("$n", color = if (on) Color.White else d.text, fontSize = 13.sp) }
                }
            }
        }
    }
}

/**
 * Kickoff as Kali sets it: the person at the head of the categories (Kali's numbered tool groups among them), the search over the programs, Applications and
 * Places with the ways out at the foot. A category that holds others (Usual Applications) opens them one level down.
 */
@Composable
internal fun PlasmaMenu(state: LauncherState, d: Distro, onClose: () -> Unit, modifier: Modifier) {
    val ctx = LocalContext.current
    var q by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("fav") }
    var group by remember { mutableStateOf<String?>(null) }
    var places by remember { mutableStateOf(false) }
    val phone = remember(state.apps) { state.apps.filter { !it.pkg.startsWith("pulse:x:win:fun:") } }
    val own = remember(LauncherPrefs.lx) { LinuxApps.entries("kali") }
    val groups = remember(state.apps) { groupedApps(state.apps) }
    val usage = LauncherPrefs.usage
    fun run(a: LaunchApp) { onClose(); if (a.pkg.startsWith("pulse:x:")) openDesktopItem(ctx, a.pkg, "kali") else state.open(a) }
    val shown = remember(q, cat, group, state.apps, state.dock, own, usage) {
        when {
            q.isNotBlank() -> (own + phone).filter { it.label.contains(q.trim(), true) }.distinctBy { it.pkg }
            cat == "fav" -> (state.dock + own.filter { LinuxApps.entries("kali", deskOnly = true).any { e -> e.pkg == it.pkg } }).distinctBy { it.pkg }
            cat == "all" -> (own + phone).distinctBy { it.pkg }.sortedBy { it.label.lowercase() }
            cat == "recent" -> phone.filter { (usage[it.pkg] ?: 0L) > 0L }.sortedByDescending { usage[it.pkg] ?: 0L }.take(20)
            group == "own" -> own
            else -> groups.firstOrNull { it.first.name == group }?.second.orEmpty()
        }
    }
    val top = Plasma.atTop(); val gap = if (Plasma.floating()) 6.dp else 0.dp
    val narrow = LocalConfiguration.current.screenWidthDp < 520
    val side = if (narrow) 138.dp else 190.dp
    Box(modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onClose() } }.statusBarsPadding().navigationBarsPadding().padding(top = if (top) Plasma.height() else 0.dp, bottom = if (top) 0.dp else Plasma.height()).padding(horizontal = gap * 1.35f),
        contentAlignment = if (top) Alignment.TopStart else Alignment.BottomStart) {
        val shape = RoundedCornerShape(if (gap > 0.dp) 8.dp else 0.dp)
        Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().fillMaxHeight(.8f).shadow(16.dp, shape).clip(shape).background(Plasma.bg).border(1.dp, Plasma.line, shape).pointerInput(Unit) { detectTapGestures { } }) {
            Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.width(side).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    PlasmaUser(28.dp)
                    Text(LinuxUser.name("kali"), color = d.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 9.dp))
                }
                Box(Modifier.fillMaxHeight().width(1.dp).background(Plasma.line.copy(alpha = .5f)))
                Row(Modifier.padding(start = 8.dp).weight(1f).height(32.dp).clip(RoundedCornerShape(3.dp)).background(Plasma.well).border(1.dp, if (q.isEmpty()) Plasma.line else Plasma.hi, RoundedCornerShape(3.dp)).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        if (q.isEmpty()) Text(tr("Search…", "Ara…"), color = Plasma.dim, fontSize = 13.sp)
                        BasicTextField(q, { q = it; places = false }, singleLine = true, textStyle = TextStyle(color = d.text, fontSize = 13.sp), cursorBrush = SolidColor(Plasma.hi), modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { shown.firstOrNull()?.let { run(it) } }))
                    }
                }
                Box(Modifier.padding(horizontal = 4.dp).size(34.dp).clip(RoundedCornerShape(4.dp)).clickable { onClose(); openLinuxSettings(ctx, "kali") }, contentAlignment = Alignment.Center) { PIcon("tune", d.text, 17.dp) }
            }
            // a row of either side: its picture, its name, an arrow when it leads on
            @Composable fun Line(on: Boolean, label: String, arrow: Boolean, click: () -> Unit, picture: @Composable () -> Unit) =
                Row(Modifier.fillMaxWidth().plasmaPick(on).clickable(onClick = click).padding(horizontal = 7.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    picture()
                    Text(label, color = d.text, fontSize = 13.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 9.dp).weight(1f))
                    if (arrow) PIcon("forward", if (on) d.text else Plasma.dim, 9.dp)
                }
            @Composable fun AppRow(a: LaunchApp) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).appTap(state, a, !a.pkg.startsWith("pulse:x:")) { run(a) }.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                LaunchAppPicture(a, 26.dp, Plasma.hi, Color.White)
                Text(a.label, color = d.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp))
            }
            @Composable fun Tool(t: KaliEntry, top: String) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).clickable { onClose(); KaliBook.open(ctx, t) }.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                KaliEntryPicture(t, top, 26.dp, d)
                Column(Modifier.padding(start = 10.dp)) {
                    Text(t.name, color = d.text, fontSize = 13.sp, maxLines = 1)
                    if (t.note.isNotEmpty()) Text(t.note, color = Plasma.dim, fontSize = 11.sp, lineHeight = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            @Composable fun Head(t: String) = Text(t, color = Plasma.dim, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 4.dp))
            Row(Modifier.weight(1f)) {
                Box(Modifier.width(side).fillMaxHeight()) {
                    if (places) Column(Modifier.padding(6.dp)) {
                        Line(true, tr("Computer", "Bilgisayar"), true, {}) { FlatRemixIcon("drive", 20.dp) }
                    } else {
                        val cats = listOf(Triple("fav", "bookmarks", tr("Favorites", "Sık kullanılanlar")), Triple("all", "cat_other", tr("All Applications", "Tüm uygulamalar")), Triple("recent", "clock", tr("Recent", "Son kullanılan"))) +
                            KaliBook.tops(ctx).map { Triple("k:" + it.id, "@menu/" + it.id, it.label) } +
                            listOf(Triple("usual", "@menu/usual-applications", tr("Usual Applications", "Olağan uygulamalar")), Triple("settings", "settings", tr("Settings", "Ayarlar")))
                        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
                            items(cats, key = { it.first }) { (k, pic, label) ->
                                Line(k == cat && q.isBlank(), label, !narrow, { if (k == "settings") { onClose(); openLinuxSettings(ctx, "kali") } else { cat = k; q = ""; group = null } }) { WhiskerPicture(pic, 20.dp, d) }
                            }
                        }
                    }
                }
                Box(Modifier.fillMaxHeight().width(1.dp).background(Plasma.line.copy(alpha = .5f)))
                Box(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 8.dp)) {
                    when {
                        places -> LazyColumn(Modifier.fillMaxSize()) {
                            items(listOf("home" to tr("Home", "Ev"), "downloads" to tr("Downloads", "İndirilenler"), "drive" to tr("Internal storage", "Dahili depolama"), "terminal" to tr("Terminal", "Uçbirim"), "settings" to tr("System Settings", "Sistem Ayarları"))) { (k, label) ->
                                Line(false, label, false, { onClose(); when (k) { "settings" -> openLinuxSettings(ctx, "kali"); "terminal" -> openDesktopItem(ctx, "pulse:x:page:terminal", "kali"); else -> openDesktopItem(ctx, "pulse:x:page:filestabs", "kali") } }) { FlatRemixIcon(k, 24.dp) }
                            }
                        }
                        q.isNotBlank() -> LazyColumn(Modifier.fillMaxSize()) { items(shown, key = { it.pkg }) { AppRow(it) }; items(KaliBook.find(ctx, q)) { t -> Tool(t, "usual-applications") } }
                        cat.startsWith("k:") -> {
                            val top = cat.removePrefix("k:"); val shelf = group?.removePrefix("s:")
                            LazyColumn(Modifier.fillMaxSize()) {
                                if (shelf == null) { item { Head(KaliBook.tops(ctx).firstOrNull { it.id == top }?.label.orEmpty()) }
                                    items(KaliBook.inside(ctx, top), key = { "s:" + it.id }) { g -> Line(false, g.label, true, { group = "s:" + g.id }) { WhiskerPicture("@menu/$top", 24.dp, d) } } }
                                else item { Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).clickable { group = null }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    PIcon("back", d.text, 12.dp); Text(KaliBook.shelves(ctx).firstOrNull { it.id == shelf && it.top == top }?.label.orEmpty(), color = d.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp)) } }
                                items(KaliBook.of(ctx, shelf ?: top), key = { "t:" + it.name + it.cmd }) { t -> Tool(t, top) }
                            }
                        }
                        cat == "usual" && group == null -> LazyColumn(Modifier.fillMaxSize()) {
                            item { Head(tr("Usual Applications", "Olağan uygulamalar")) }
                            item { Line(false, tr("Desktop", "Masaüstü"), true, { group = "own" }) { FlatRemixIcon("packages", 24.dp) } }
                            items(groups, key = { it.first.name }) { (g, _) -> Line(false, tr(g.en, g.tr), true, { group = g.name }) { FlatRemixIcon(FlatRemix.groupKey(g), 24.dp) } }
                        }
                        cat == "usual" -> Column(Modifier.fillMaxSize()) {
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).clickable { group = null }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                PIcon("back", d.text, 12.dp)
                                Text(if (group == "own") tr("Desktop", "Masaüstü") else groups.firstOrNull { it.first.name == group }?.first?.let { tr(it.en, it.tr) }.orEmpty(), color = d.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
                            }
                            LazyColumn(Modifier.weight(1f)) { items(shown, key = { it.pkg }) { AppRow(it) } }
                        }
                        cat == "fav" -> LazyVerticalGrid(GridCells.Adaptive(if (narrow) 72.dp else 84.dp), Modifier.fillMaxSize()) {
                            items(shown, key = { it.pkg }) { a ->
                                Column(Modifier.clip(RoundedCornerShape(4.dp)).appTap(state, a, !a.pkg.startsWith("pulse:x:")) { run(a) }.padding(vertical = 9.dp, horizontal = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    LaunchAppPicture(a, 40.dp, Plasma.hi, Color.White)
                                    Text(a.label, color = d.text, fontSize = 11.sp, lineHeight = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 5.dp))
                                }
                            }
                        }
                        // the whole list, under its letters
                        else -> LazyColumn(Modifier.fillMaxSize()) {
                            fun first(a: LaunchApp) = a.label.trim().firstOrNull()?.takeIf { it.isLetter() }?.uppercaseChar()?.toString() ?: "#"
                            items(shown.size, key = { shown[it].pkg }) { i -> Column { if (cat == "all" && (i == 0 || first(shown[i]) != first(shown[i - 1]))) Head(first(shown[i])); AppRow(shown[i]) } }
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Plasma.line.copy(alpha = .5f)))
            Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                @Composable fun Tab(icon: String, label: String, on: Boolean, click: () -> Unit) = Box(Modifier.fillMaxHeight().clickable(onClick = click)) {
                    if (on) Box(Modifier.matchParentSize(), contentAlignment = Alignment.TopCenter) { Box(Modifier.fillMaxWidth().height(2.dp).background(Plasma.hi)) }
                    Row(Modifier.fillMaxHeight().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) { PIcon(icon, d.text, 15.dp); Text(label, color = d.text, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp)) }
                }
                Tab("gridView", tr("Applications", "Uygulamalar"), !places) { places = false }
                Tab("compass", tr("Places", "Yerler"), places) { places = true; q = "" }
                Spacer(Modifier.weight(1f))
                @Composable fun Out(icon: String, label: String, tint: Color, click: () -> Unit) = Row(Modifier.clip(RoundedCornerShape(4.dp)).clickable { onClose(); click() }.padding(horizontal = if (narrow) 9.dp else 7.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(18.dp).clip(CircleShape).background(tint), contentAlignment = Alignment.Center) { PIcon(icon, Color.White, 11.dp) }; if (!narrow && label.isNotEmpty()) Text(label, color = d.text, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
                }
                Out("sleep", tr("Sleep", "Uyku"), Color(0xFF1FA6A0)) { powerAction(ctx, "sleep") }
                Out("refresh", tr("Restart", "Yeniden başlat"), Color(0xFFD9A21B)) { LinuxLogout.pick = "restart"; LinuxLogout.open = true }
                Out("power", tr("Shut Down", "Kapat"), Color(0xFFD23B2E)) { LinuxLogout.pick = "off"; LinuxLogout.open = true }
                Out("signout", "", Color(0xFF2777FF)) { LinuxLogout.pick = ""; LinuxLogout.open = true }
                Spacer(Modifier.width(4.dp))
            }
        }
    }
}

/** The panel's settings: where it is, how big, how see-through, floating or not, and the windows' animations. */
@Composable
internal fun PlasmaPanelSettings(d: Distro, ink: Color, dim: Color, btn: @Composable (String, Boolean, () -> Unit) -> Unit, toggle: @Composable (String, Boolean, (Boolean) -> Unit) -> Unit) {
    val ctx = LocalContext.current
    @Composable fun Pick(title: String, key: String, def: String, list: List<Pair<String, String>>) {
        Text(title, color = dim, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
        Row(Modifier.padding(top = 6.dp).horizontalScroll(rememberScrollState())) { list.forEach { (k, n) -> btn(n, LauncherPrefs.lxStr(key, def) == k) { LauncherPrefs.setLx(ctx, key, k) } } }
    }
    Pick(tr("Position", "Konum"), "kde.pos", "bottom", listOf("bottom" to tr("Bottom", "Alt"), "top" to tr("Top", "Üst")))
    Pick(tr("Size", "Boyut"), "kde.size", "m", listOf("s" to tr("Small", "Küçük"), "m" to tr("Medium", "Orta"), "l" to tr("Large", "Büyük")))
    Pick(tr("See-through", "Şeffaflık"), "kde.see", "0", listOf("0" to "0%", "25" to "25%", "50" to "50%", "75" to "75%"))
    toggle(tr("Floating panel", "Yüzen panel"), Plasma.floats()) { LauncherPrefs.setLx(ctx, "kde.float", it) }
    toggle(tr("Programs in the middle", "Programlar ortada"), Plasma.centred()) { LauncherPrefs.setLx(ctx, "kde.center", it) }
    toggle(tr("Workspaces on the panel", "Panelde çalışma alanları"), LauncherPrefs.lxOn("kde.pager", true)) { LauncherPrefs.setLx(ctx, "kde.pager", it) }
    toggle(tr("Window animations", "Pencere animasyonları"), LauncherPrefs.lxOn("kde.anim", true)) { LauncherPrefs.setLx(ctx, "kde.anim", it) }
}
