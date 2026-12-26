package com.umutk.pulse.extras.launcher

import androidx.compose.foundation.combinedClickable
import android.content.Context
import android.graphics.BitmapFactory
import android.os.Environment
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/*
 * Linux Mint's Cinnamon desktop, drawn the way Mint 22 ships it: the Mint-Y-Dark panel at the foot (the menu with the Mint logo, the grouped window list,
 * the tray applets, the calendar clock and the show-desktop corner), the Cinnamon menu (favourites and session buttons in the side bar, categories with
 * their pictures, the apps), slick-greeter for the sign-in and cinnamon-screensaver for the lock. Mint-Y's own icons are in assets/minty.
 */

/** Mint-Y-Dark's colours. */
internal object MintY {
    private val mix get() = LinuxMix.of("linuxmint")
    val panel get() = mix?.base ?: Color(0xFF2F2F2F)
    val menu get() = mix?.up(.04f) ?: Color(0xFF383838)
    val side get() = mix?.base ?: Color(0xFF2F2F2F)
    val field get() = mix?.down(.2f) ?: Color(0xFF262626)
    val line get() = mix?.down(.22f) ?: Color(0xFF252525)
    val hover get() = mix?.up(.13f) ?: Color(0xFF4A4A4A)
    val green get() = LinuxMix.accentOf("linuxmint") ?: Color(0xFF35A854)
    val text = Color(0xFFEDEDED)
    val sub = Color(0xFFA8A8A8)
}

/** Mint's Cinnamon state outside the look: a Log Out from the menu asks the greeter to sign in, not to unlock; a place picked in the menu opens Nemo there. */
object MintSession {
    var logout by mutableStateOf(false)
    var nemoGo by mutableStateOf<File?>(null)
}

/** The Mint-Y pictures (assets/minty, CC BY-SA 4.0, see CREDITS.txt there). */
object Minty {
    private val cache = HashMap<String, ImageBitmap?>()
    fun bitmap(ctx: Context, key: String): ImageBitmap? = synchronized(cache) {
        cache.getOrPut(key) { runCatching { com.umutk.pulse.extras.store.PackAssets.open(ctx, com.umutk.pulse.extras.store.PackAssets.LINUX, "minty/$key.png").use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull() }
    }
}

/** A Mint-Y picture, or the Flat Remix one when Mint-Y has none by that name. */
@Composable
internal fun MintIcon(key: String, size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val b = remember(key) { Minty.bitmap(ctx, key) ?: FlatRemix.bitmap(ctx, key) }
    if (b != null) Image(b, null, modifier.size(size)) else Box(modifier.size(size))
}

/** The Linux Mint logo: the ring, open at the top left where the l leaves it, and the l and the m inside. */
@Composable
internal fun MintLogo(size: Dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    if (LinuxMix.of("linuxmint").let { it != null && it.id != "mint" }) { Box(modifier) { MixLogo("linuxmint", size) {} }; return }
    Canvas(modifier.size(size)) {
        val w = this.size.minDimension
        val s = Stroke(width = w * .085f, cap = StrokeCap.Round)
        val r = w * .44f
        drawArc(color, startAngle = 235f, sweepAngle = 290f, useCenter = false, topLeft = Offset(w / 2 - r, w / 2 - r), size = Size(r * 2, r * 2), style = s)
        val path = androidx.compose.ui.graphics.Path().apply {
            // the l: down from the ring's opening, round into the foot that the m stands on
            moveTo(w * .25f, w * .16f); lineTo(w * .25f, w * .58f)
            cubicTo(w * .25f, w * .66f, w * .29f, w * .70f, w * .37f, w * .70f); lineTo(w * .72f, w * .70f)
            // the m: two humps on the foot
            moveTo(w * .40f, w * .70f); lineTo(w * .40f, w * .46f)
            cubicTo(w * .40f, w * .34f, w * .56f, w * .34f, w * .56f, w * .46f); lineTo(w * .56f, w * .70f)
            moveTo(w * .56f, w * .46f)
            cubicTo(w * .56f, w * .34f, w * .72f, w * .34f, w * .72f, w * .46f); lineTo(w * .72f, w * .70f)
        }
        drawPath(path, color, style = s)
    }
}

private fun mintPicture(pkg: String): String? = FlatRemix.keyOf(pkg)

/** Cinnamon's panel. Called inside the look's panel row. */
@Composable
internal fun RowScope.MintPanel(state: LauncherState, d: Distro, wide: Boolean) {
    // the menu applet: the logo alone, lit while the menu is open
    Box(Modifier.fillMaxHeight().width(46.dp).background(if (LauncherSession.startOpen) Color(0x33FFFFFF) else Color.Transparent)
        .clickable { LauncherSession.startOpen = !LauncherSession.startOpen }, contentAlignment = Alignment.Center) {
        MintLogo(26.dp)
    }
    // the grouped window list: the pinned apps, then the windows open on this workspace
    val windows = DesktopWindows.list.filter { it.ws == LinuxDesk.ws }
    val topZ = windows.filter { !it.min }.maxOfOrNull { it.z }
    Row(Modifier.weight(1f).fillMaxHeight().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
        state.dock.take(if (wide) 8 else 4).forEach { app ->
            Box(Modifier.fillMaxHeight().width(42.dp).appTap(state, app) { state.open(app) }, contentAlignment = Alignment.Center) {
                LaunchAppPicture(app, 26.dp, d.accent, Color.White)
            }
        }
        windows.forEach { w ->
            val front = !w.min && w.z == topZ
            val key = mintPicture("pulse:x:" + w.start)
            Box(Modifier.fillMaxHeight().widthIn(min = 42.dp).then(if (SpaceKit.bar("linuxmint") && !wide) Modifier.spacePad(front) else Modifier.background(if (front) Color(0x24FFFFFF) else Color.Transparent))
                .clickable { if (front) DesktopWindows.minimize(w) else { w.min = false; DesktopWindows.front(w) } }.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (key != null) MintIcon(key, 26.dp)
                    else Box(Modifier.size(26.dp).clip(RoundedCornerShape(6.dp)).background(MintY.green), contentAlignment = Alignment.Center) {
                        Text(w.title.take(1).uppercase(), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    if (wide) Text(w.title, color = if (w.min) MintY.sub else MintY.text, fontSize = 12.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 6.dp).widthIn(max = 150.dp))
                }
                // Cinnamon marks a running window with a line at the panel's edge: the accent for the one in front, grey for the rest
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(if (front) 3.dp else 2.dp).background(if (front) MintY.green else if (w.min) Color(0x55FFFFFF) else Color(0xAAFFFFFF)))
            }
        }
    }
    if (wide) { LinuxPager(d, numbers = true, cellW = 20.dp, cellH = 20.dp); Spacer(Modifier.width(4.dp)) }
    if (SpaceKit.bar("linuxmint")) SpaceDials(d, wide, SpaceKit.barHeight("linuxmint", 44.dp))
    MintTray(wide)
    MintClock(wide)
    // the corner bar: a thin strip at the very end; a tap shows the desktop
    Box(Modifier.fillMaxHeight().width(10.dp).clickable { LinuxDesk.showDesktop("linuxmint") }) {
        Box(Modifier.align(Alignment.CenterStart).fillMaxHeight(.6f).width(1.dp).background(Color(0x40FFFFFF)))
    }
}

/** The tray applets: the network, the sound and the power, each with its own popup, as Cinnamon has them. */
@Composable
private fun MintTray(wide: Boolean) {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf("") }
    val up = with(LocalDensity.current) { -(SpaceKit.barHeight("linuxmint", 44.dp) + 6.dp).roundToPx() }
    Box {
        Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
            listOf("wifi" to "net", "volume" to "sound", "battery" to "power").forEach { (icon, k) ->
                Box(Modifier.fillMaxHeight().width(if (wide) 34.dp else 28.dp).background(if (open == k) Color(0x33FFFFFF) else Color.Transparent)
                    .clickable { open = if (open == k) "" else k }, contentAlignment = Alignment.Center) { PIcon(icon, MintY.text, 16.dp) }
            }
        }
        if (open.isNotEmpty()) Popup(alignment = Alignment.BottomEnd, offset = IntOffset(0, up), onDismissRequest = { open = "" }, properties = PopupProperties(focusable = true)) {
            Column(Modifier.width(250.dp).clip(RoundedCornerShape(6.dp)).background(MintY.menu).border(1.dp, MintY.line, RoundedCornerShape(6.dp)).padding(vertical = 8.dp)) {
                when (open) {
                    "sound" -> MintSound(ctx)
                    "net" -> {
                        MintPopupHead("wifi", tr("Network", "Ağ"))
                        MintPopupItem(tr("Wi-Fi settings", "Wi-Fi ayarları")) { open = ""; mintIntent(ctx, android.provider.Settings.ACTION_WIFI_SETTINGS) }
                        MintPopupItem(tr("Mobile network", "Mobil ağ")) { open = ""; mintIntent(ctx, android.provider.Settings.ACTION_DATA_ROAMING_SETTINGS) }
                        MintPopupItem(tr("Network Settings", "Ağ Ayarları")) { open = ""; mintIntent(ctx, android.provider.Settings.ACTION_WIRELESS_SETTINGS) }
                    }
                    else -> {
                        val bat = remember { (ctx.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) }
                        MintPopupHead("battery", tr("Battery", "Pil") + "  $bat%")
                        Box(Modifier.padding(horizontal = 14.dp, vertical = 6.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF555555))) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth(bat.coerceIn(0, 100) / 100f).background(MintY.green))
                        }
                        MintPopupItem(tr("Power Management", "Güç Yönetimi")) { open = ""; mintIntent(ctx, android.content.Intent.ACTION_POWER_USAGE_SUMMARY) }
                    }
                }
            }
        }
    }
}

private fun mintIntent(ctx: Context, action: String) {
    runCatching { ctx.startActivity(android.content.Intent(action).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

@Composable
private fun MintPopupHead(icon: String, text: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, MintY.text, 16.dp)
        Text(text, color = MintY.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 10.dp))
    }
    Box(Modifier.padding(vertical = 4.dp).fillMaxWidth().height(1.dp).background(MintY.line))
}

@Composable
private fun MintPopupItem(text: String, onClick: () -> Unit) {
    Text(text, color = MintY.text, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp))
}

/** The sound applet: the volume with its slider and the sound settings. */
@Composable
private fun MintSound(ctx: Context) {
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager }
    val max = remember { am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var v by remember { mutableStateOf(am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) / max.toFloat()) }
    MintPopupHead("volume", tr("Volume", "Ses") + "  ${(v * 100).toInt()}%")
    BoxWithConstraints(Modifier.padding(horizontal = 14.dp, vertical = 8.dp).fillMaxWidth().height(22.dp).pointerInput(Unit) {
        awaitEachGesture {
            fun set(x: Float) { v = (x / size.width).coerceIn(0f, 1f); runCatching { am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (v * max).toInt(), 0) } }
            set(awaitFirstDown().position.x)
            do { val e = awaitPointerEvent(); e.changes.forEach { set(it.position.x); it.consume() } } while (e.changes.any { it.pressed })
        }
    }) {
        Box(Modifier.align(Alignment.CenterStart).fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF555555)))
        Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(v).height(4.dp).clip(RoundedCornerShape(2.dp)).background(MintY.green))
        Box(Modifier.align(Alignment.CenterStart).padding(start = (maxWidth - 16.dp) * v).size(16.dp).clip(CircleShape).background(Color(0xFFEEEEEE)))
    }
    MintPopupItem(tr("Sound Settings", "Ses Ayarları")) { mintIntent(ctx, android.provider.Settings.ACTION_SOUND_SETTINGS) }
}

/** The calendar applet: the time on the panel (and the date when there is room); a tap shows the month. */
@Composable
private fun MintClock(wide: Boolean) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedVisible(Unit) { while (true) { now = System.currentTimeMillis(); delay(15_000L) } }
    var open by remember { mutableStateOf(false) }
    val up = with(LocalDensity.current) { -(SpaceKit.barHeight("linuxmint", 44.dp) + 6.dp).roundToPx() }
    val t = SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm" else "h:mm a", Locale.getDefault()).format(Date(now))
    Box {
        Text(if (wide) SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date(now)) + ", " + t else t, color = MintY.text, fontSize = 13.sp, maxLines = 1,
            modifier = Modifier.fillMaxHeight().background(if (open) Color(0x33FFFFFF) else Color.Transparent).clickable { open = !open }.padding(horizontal = 8.dp).wrapContentHeight())
        if (open) Popup(alignment = Alignment.BottomEnd, offset = IntOffset(0, up), onDismissRequest = { open = false }, properties = PopupProperties(focusable = true)) {
            MintCalendar(now) { open = false }
        }
    }
}

/** Cinnamon's calendar: the day and the date at the head, the month below with today in the accent, arrows for the months around it. */
@Composable
private fun MintCalendar(now: Long, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var shift by remember { mutableIntStateOf(0) }
    val today = remember(now) { Calendar.getInstance().apply { timeInMillis = now } }
    val month = remember(shift, now) { Calendar.getInstance().apply { timeInMillis = now; set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, shift) } }
    Column(Modifier.width(280.dp).clip(RoundedCornerShape(6.dp)).background(MintY.menu).border(1.dp, MintY.line, RoundedCornerShape(6.dp)).padding(14.dp)) {
        Text(SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(now)), color = MintY.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text(SimpleDateFormat("d MMMM yyyy", Locale.getDefault()).format(Date(now)), color = MintY.sub, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), textAlign = TextAlign.Center)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(28.dp).clip(CircleShape).clickable { shift-- }, contentAlignment = Alignment.Center) { PIcon("back", MintY.text, 14.dp) }
            Text(SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(month.time), color = MintY.text, fontSize = 14.sp, modifier = Modifier.weight(1f).clickable { shift = 0 }, textAlign = TextAlign.Center)
            Box(Modifier.size(28.dp).clip(CircleShape).clickable { shift++ }, contentAlignment = Alignment.Center) { PIcon("chevron", MintY.text, 14.dp) }
        }
        val first = month.firstDayOfWeek
        val names = remember(first) { (0 until 7).map { i -> Calendar.getInstance().apply { set(Calendar.DAY_OF_WEEK, (first - 1 + i) % 7 + 1) }.let { SimpleDateFormat("EEEEE", Locale.getDefault()).format(it.time) } } }
        Row(Modifier.padding(top = 8.dp)) { names.forEach { Text(it, color = MintY.sub, fontSize = 11.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center) } }
        val lead = ((month.get(Calendar.DAY_OF_WEEK) - first) + 7) % 7
        val days = month.getActualMaximum(Calendar.DAY_OF_MONTH)
        val isThis = month.get(Calendar.YEAR) == today.get(Calendar.YEAR) && month.get(Calendar.MONTH) == today.get(Calendar.MONTH)
        (0 until (lead + days + 6) / 7).forEach { r ->
            Row {
                (0 until 7).forEach { c ->
                    val n = r * 7 + c - lead + 1
                    Box(Modifier.weight(1f).aspectRatio(1.2f), contentAlignment = Alignment.Center) {
                        if (n in 1..days) {
                            val on = isThis && n == today.get(Calendar.DAY_OF_MONTH)
                            Box(Modifier.size(28.dp).clip(CircleShape).background(if (on) MintY.green else Color.Transparent), contentAlignment = Alignment.Center) {
                                Text("$n", color = if (on) Color.White else if (c >= 5) MintY.sub else MintY.text, fontSize = 12.sp, fontWeight = if (on) FontWeight.Bold else null)
                            }
                        }
                    }
                }
            }
        }
        Box(Modifier.padding(vertical = 6.dp).fillMaxWidth().height(1.dp).background(MintY.line))
        Text(tr("Date and Time Settings", "Tarih ve Saat Ayarları"), color = MintY.text, fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).clickable { onClose(); mintIntent(ctx, android.provider.Settings.ACTION_DATE_SETTINGS) }.padding(vertical = 8.dp), textAlign = TextAlign.Center)
    }
}

/** The picture of a menu group, in Mint-Y. */
private fun mintCat(g: StartGroup): String = FlatRemix.groupKey(g)

/** The places of the menu and of Nemo's side bar: Home and its folders. */
internal fun mintPlaces(): List<Triple<String, String, File>> {
    val root = Environment.getExternalStorageDirectory()
    fun f(n: String) = File(root, n)
    return listOf(
        Triple("home", tr("Home", "Ev"), root),
        Triple("desktop", tr("Desktop", "Masaüstü"), f("Desktop").takeIf { it.isDirectory } ?: root),
        Triple("documents", tr("Documents", "Belgeler"), f("Documents")),
        Triple("music", tr("Music", "Müzik"), f("Music")),
        Triple("pictures", tr("Pictures", "Resimler"), f("Pictures")),
        Triple("videos", tr("Videos", "Videolar"), f("Movies")),
        Triple("downloads", tr("Downloads", "İndirilenler"), f("Download")),
    )
}

/** Opens Nemo at [dir]: a window already open goes there, else a new one opens. */
internal fun mintOpenFolder(dir: File, title: String) {
    MintSession.nemoGo = dir
    DesktopWindows.open("page:filestabs", title)
}

/**
 * The Cinnamon menu: the search at the head; the side bar with the favourite apps and Lock Screen, Log Out and Quit at its foot; the categories with
 * their pictures (Favorites, All Applications, the groups, Places); and the apps of the category picked.
 */
@Composable
internal fun MintMenu(state: LauncherState, onClose: () -> Unit, modifier: Modifier, taskbar: Dp) {
    var q by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf(if (state.dock.isNotEmpty()) "fav" else "all") }
    val groups = remember(state.apps) { groupedApps(state.apps) }
    val real = remember(state.apps) { state.apps.filter { !it.pkg.startsWith("pulse:x:win:fun:") } }
    val shown = remember(q, cat, state.apps, groups) {
        when {
            q.isNotBlank() -> real.filter { it.label.contains(q.trim(), true) }
            cat == "fav" -> state.dock
            cat == "all" -> real.sortedBy { it.label.lowercase() }
            else -> groups.firstOrNull { it.first.name == cat }?.second.orEmpty()
        }
    }
    val narrow = LocalConfiguration.current.screenWidthDp < 420
    Box(modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null, onClick = onClose).statusBarsPadding().navigationBarsPadding().padding(bottom = taskbar),
        contentAlignment = Alignment.BottomStart) {
        Row(Modifier.widthIn(max = 620.dp).fillMaxWidth().fillMaxHeight(.8f).background(MintY.menu).border(1.dp, MintY.line)
            .clickable(remember { MutableInteractionSource() }, null) {}) {
            // the side bar
            Column(Modifier.width(52.dp).fillMaxHeight().background(MintY.side).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                state.dock.take(8).forEach { app ->
                    Box(Modifier.padding(vertical = 2.dp).size(42.dp).clip(RoundedCornerShape(4.dp)).appTap(state, app) { state.open(app); onClose() }, contentAlignment = Alignment.Center) {
                        LaunchAppPicture(app, 30.dp, MintY.green, Color.White)
                    }
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.padding(vertical = 4.dp).width(30.dp).height(1.dp).background(Color(0xFF454545)))
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(4.dp)).clickable { onClose(); MintSession.logout = false; LauncherSession.lockOpen = true }, contentAlignment = Alignment.Center) { PIcon("lock", MintY.text, 20.dp) }
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(4.dp)).clickable { onClose(); MintSession.logout = true; LauncherSession.lockOpen = true }, contentAlignment = Alignment.Center) { PIcon("signout", MintY.text, 20.dp) }
                PowerClick(onDone = onClose, modifier = Modifier.size(42.dp).clip(RoundedCornerShape(4.dp))) { Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) { PIcon("power", MintY.text, 20.dp) } }
            }
            Column(Modifier.weight(1f).fillMaxHeight().padding(8.dp)) {
                // the search entry
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(MintY.field).border(1.dp, if (q.isEmpty()) Color(0xFF1E1E1E) else MintY.green, RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        if (q.isEmpty()) Text(tr("Search", "Ara"), color = MintY.sub, fontSize = 14.sp)
                        BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = MintY.text, fontSize = 14.sp), cursorBrush = SolidColor(MintY.green), modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { shown.firstOrNull()?.let { state.open(it); onClose() } }))
                    }
                    Box(Modifier.size(20.dp).clickable(enabled = q.isNotEmpty()) { q = "" }, contentAlignment = Alignment.Center) { PIcon(if (q.isEmpty()) "search" else "close", MintY.sub, 16.dp) }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.weight(1f)) {
                    // the categories
                    val rows = listOf(Triple("fav", tr("Favorites", "Sık Kullanılanlar"), "cat_usual"), Triple("all", tr("All Applications", "Tüm Uygulamalar"), "cat_all")) +
                        groups.map { Triple(it.first.name, tr(it.first.en, it.first.tr), mintCat(it.first)) } + listOf(Triple("places", tr("Places", "Yerler"), "folder"))
                    LazyColumn(Modifier.width(if (narrow) 118.dp else 160.dp).fillMaxHeight()) {
                        items(rows, key = { it.first }) { (k, label, icon) ->
                            val sel = k == cat && q.isBlank()
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(if (sel) MintY.hover else Color.Transparent).clickable { cat = k; q = "" }
                                .padding(horizontal = 6.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                MintIcon(icon, 22.dp)
                                Text(label, color = MintY.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    // the apps, or the places
                    LazyColumn(Modifier.weight(1f).fillMaxHeight()) {
                        if (cat == "places" && q.isBlank()) items(mintPlaces(), key = { it.first }) { (icon, label, dir) ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).clickable { onClose(); mintOpenFolder(dir, label) }.padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                MintIcon(icon, 26.dp)
                                Text(label, color = MintY.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp))
                            }
                        } else items(shown, key = { it.pkg }) { app ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).appTap(state, app) { state.open(app); onClose() }.padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                LaunchAppPicture(app, 26.dp, MintY.green, Color.White)
                                Text(app.label, color = MintY.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Mint's sign-in, as slick-greeter draws it: the wallpaper with its grid of dots, the dark bar at the top (the host, then the keyboard, the battery, the clock and
 * the power), the user's box at the left with the session badge and the round password field, the Linux Mint logo at the foot. [lock] draws
 * cinnamon-screensaver instead: the big clock and the date, and the unlock box when the screen is touched.
 */
@Composable
internal fun MintGreeter(lock: Boolean, onUnlock: () -> Unit) {
    val ctx = LocalContext.current
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val bmp = remember(land) { val dm = ctx.resources.displayMetrics; LinuxWalls.bitmap(ctx, "linuxmint", land, maxOf(dm.widthPixels, dm.heightPixels) / 2) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedVisible(Unit) { while (true) { now = System.currentTimeMillis(); delay(10_000) } }
    var pass by remember { mutableStateOf("") }
    var ask by remember { mutableStateOf(!lock) }
    val user = tr("User", "Kullanıcı")
    val time = SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm" else "h:mm a", Locale.getDefault()).format(Date(now))
    Box(Modifier.fillMaxSize().background(Color(0xFF1B1B1B)).clickable(remember { MutableInteractionSource() }, null) { ask = true }) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize().then(if (lock && ask) Modifier.blur(16.dp) else Modifier), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (lock) .35f else .2f)))
        if (!lock) {
            // slick-greeter's grid of dots over the wallpaper
            Canvas(Modifier.fillMaxSize()) {
                val step = 40.dp.toPx()
                var y = step / 2
                while (y < size.height) { var x = step / 2; while (x < size.width) { drawCircle(Color(0x33FFFFFF), 1.5.dp.toPx(), Offset(x, y)); x += step }; y += step }
            }
            Row(Modifier.fillMaxWidth().background(Color(0xCC1A1A1A)).statusBarsPadding().height(30.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("mint", color = Color.White, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                Text(Locale.getDefault().language.take(2), color = Color.White, fontSize = 12.sp)
                Spacer(Modifier.width(12.dp)); PIcon("battery", Color.White, 15.dp)
                Spacer(Modifier.width(12.dp))
                Text(SimpleDateFormat("EEE d MMM, ", Locale.getDefault()).format(Date(now)) + time, color = Color.White, fontSize = 13.sp)
                Spacer(Modifier.width(12.dp))
                PowerClick(onDone = {}, modifier = Modifier.size(26.dp)) { PIcon("power", Color.White, 15.dp) }
            }
            Box(Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MintLogo(40.dp, Color.White)
                    Text("linux mint", color = Color.White, fontSize = 20.sp, modifier = Modifier.padding(start = 10.dp))
                }
            }
        } else {
            // cinnamon-screensaver: the clock in the middle until the screen is touched
            Column(Modifier.align(if (ask) Alignment.TopCenter else Alignment.Center).statusBarsPadding().padding(top = if (ask) 40.dp else 0.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(time, color = Color.White, fontSize = if (ask) 48.sp else 72.sp, fontWeight = FontWeight.Light)
                Text(SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(Date(now)), color = Color.White, fontSize = 18.sp)
            }
        }
        if (ask) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val left = !lock && maxWidth > 520.dp
                Column(Modifier.align(if (left) Alignment.CenterStart else Alignment.Center).padding(start = if (left) maxWidth * .12f else 0.dp).padding(24.dp).widthIn(max = 380.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp)).background(Color(0xB3202020)).border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(8.dp)).padding(18.dp),
                    horizontalAlignment = if (lock) Alignment.CenterHorizontally else Alignment.Start) {
                    if (lock) {
                        Box(Modifier.size(72.dp).clip(CircleShape).background(Color(0xFF4A4A4A)), contentAlignment = Alignment.Center) { MintIcon("person", 56.dp) }
                        Text(user, color = Color.White, fontSize = 18.sp, modifier = Modifier.padding(top = 10.dp, bottom = 12.dp))
                    } else Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(user, color = Color.White, fontSize = 20.sp, modifier = Modifier.weight(1f))
                        // the session badge: Cinnamon's
                        Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0x33FFFFFF)), contentAlignment = Alignment.Center) { MintLogo(18.dp, Color.White) }
                    }
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(Color(0x40FFFFFF)).border(1.dp, if (pass.isEmpty()) Color(0x55FFFFFF) else MintY.green, RoundedCornerShape(50))
                        .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            if (pass.isEmpty()) Text(if (lock) tr("Please enter your password...", "Lütfen parolanızı girin...") else tr("Password", "Parola"), color = Color(0xB3FFFFFF), fontSize = 14.sp)
                            BasicTextField(pass, { pass = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 14.sp), cursorBrush = SolidColor(Color.White),
                                visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { MintSession.logout = false; onUnlock() }))
                        }
                        Box(Modifier.size(32.dp).clip(CircleShape).background(if (pass.isEmpty()) Color(0x33FFFFFF) else MintY.green).clickable { MintSession.logout = false; onUnlock() }, contentAlignment = Alignment.Center) {
                            PIcon("chevron", Color.White, 14.dp)
                        }
                    }
                    if (lock) Text(tr("Switch User", "Kullanıcı Değiştir"), color = Color(0xB3FFFFFF), fontSize = 13.sp,
                        modifier = Modifier.padding(top = 12.dp).clip(RoundedCornerShape(4.dp)).clickable { MintSession.logout = true }.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
        }
    }
}

/** One of Nemo's desktop icons on Mint (Computer, Home, Trash), in Mint's own icon theme, with its white name over the wallpaper. */
@Composable
internal fun MintDeskCell(app: LaunchApp, iconDp: Int, modifier: Modifier) {
    Column(modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        MintIcon(app.pkg.removePrefix("mint:"), iconDp.dp)
        if (LauncherPrefs.labels) Text(app.label, color = Color.White, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            style = TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, blurRadius = 4f)), modifier = Modifier.padding(top = 4.dp))
    }
}

/** What Nemo's desktop icons open. */
internal fun mintDeskOpen(id: String) {
    val root = Environment.getExternalStorageDirectory()
    when (id) {
        "mint:computer" -> mintOpenFolder(root, tr("Computer", "Bilgisayar"))
        "mint:trash" -> DesktopWindows.open("page:recycle", tr("Trash", "Çöp"))
        else -> mintOpenFolder(root, tr("Home", "Ev"))
    }
}

/**
 * The desktop's menu on Cinnamon (nemo-desktop's): Open in Terminal, Open Home Folder, Change Desktop Background, Customize, Desktop Settings and
 * System Settings; then Pulse's own switches (the distribution, Cinnamon or Xfce, widgets) and Lock Screen.
 */
@Composable
internal fun MintDesktopMenu(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val d = Distro.MINT
    var sub by remember { mutableStateOf("") }
    LinuxMenu(onClose) {
        LxItem("terminal", tr("Open in Terminal", "Uçbirimde Aç"), "Ctrl+Alt+T", flat = "terminal") { onClose(); openDesktopItem(ctx, "pulse:x:page:terminal", "linuxmint") }
        LxItem("folder", tr("Open Home Folder", "Ev Klasörünü Aç"), flat = "home") { onClose(); mintOpenFolder(Environment.getExternalStorageDirectory(), tr("Home", "Ev")) }
        LxItem("apps", tr("Add Apps to the Desktop", "Masaüstüne Uygulama Ekle"), flat = "packages") { onClose(); HomeSheetState.pickApp = true }
        LxSep()
        LxItem("image", tr("Change Desktop Background", "Masaüstü Arka Planını Değiştir"), flat = "pictures") { onClose(); LinuxDesk.wallPick = true }
        LxItem("tune", tr("Customize", "Özelleştir"), flat = "desktop") { onClose(); HomeSheetState.sheet = true }
        LxItem("settings", tr("Desktop Settings", "Masaüstü Ayarları"), flat = "settings") { onClose(); DesktopWindows.open("linux:settings:desk", tr("Desktop", "Masaüstü")) }
        LxItem("palette", "Linux Mix") { onClose(); DesktopWindows.open("linux:mix", "Linux Mix") }
        LxItem("settings", tr("System Settings", "Sistem Ayarları"), flat = "cat_prefs") { onClose(); openLinuxSettings(ctx, "linuxmint") }
        LxItem("home", tr("Show Desktop", "Masaüstünü Göster"), "Ctrl+Alt+D") { onClose(); LinuxDesk.showDesktop("linuxmint") }
        LxSep()
        LxItem("sort", tr("Distribution", "Dağıtım"), more = true, open = sub == "distro") { sub = if (sub == "distro") "" else "distro" }
        if (sub == "distro") Column(Modifier.fillMaxWidth().background(Color(0x1AFFFFFF)).padding(start = 12.dp)) {
            Distro.values().forEach { x -> LxItem(null, x.en, checked = x == d) { onClose(); if (x != d) switchLauncherLook(ctx, x.id) } }
        }
        LxItem("tune", tr("Desktop Environment", "Masaüstü Ortamı"), more = true, open = sub == "de") { sub = if (sub == "de") "" else "de" }
        if (sub == "de") Column(Modifier.fillMaxWidth().background(Color(0x1AFFFFFF)).padding(start = 12.dp)) {
            lxDesks(d).forEach { (k, n) -> LxItem(null, n, checked = lxDesk(d) == k) { onClose(); setLxDesk(ctx, d, k) } }
        }
        LxSep()
        LxItem("lock", tr("Lock Screen", "Ekranı Kilitle"), "Ctrl+Alt+L") { onClose(); MintSession.logout = false; LauncherSession.lockOpen = true }
    }
}

/** The picture of a System Settings tile on Mint: Cinnamon's own (cs-themes, cs-panel ...), else the tile's usual one. */
internal fun mintSettingsIcon(id: String, fallback: String): String = when (id) {
    "look" -> "cs_themes"; "desk" -> "cs_backgrounds"; "panel" -> "cs_panel"; "ws" -> "cs_workspaces"; "mouse" -> "cs_mouse"
    "term" -> "terminal"; "session" -> "cs_startup"; "apps" -> "packages"; "about" -> "cs_overview"; else -> fallback
}
