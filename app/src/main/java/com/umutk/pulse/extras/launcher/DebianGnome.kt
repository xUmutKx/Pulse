package com.umutk.pulse.extras.launcher

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/*
 * Debian 13 "trixie" as it comes out of the installer with the "Debian desktop environment" task: GNOME 48 with no extensions (no dock, no desktop
 * icons), the black top bar (the workspace dots of Activities at the left, the date and time in the middle, the status icons at the right that open
 * the quick settings), the overview with the search, the app grid and the dash at its foot, libadwaita's dark windows with the title in the middle
 * and round buttons, Debian 13's Ceratopsian wallpaper, the GDM sign-in with the Debian logo at its foot, and GNOME's lock screen.
 * Debian's Xfce desktops stay as choices of the look (Desktop Environment in the desktop menu).
 */

/** Debian shows GNOME, its default desktop (the other choices are Xfce). */
internal fun debGnome(): Boolean = lxDesk(Distro.DEBIAN) == "gnome"

/** The Debian look on its default GNOME desktop. */
internal fun isDebGnome(lookId: String): Boolean = lookId == "debian" && debGnome()

/** libadwaita's dark palette (GNOME 48) and GNOME Shell's. */
internal object Adw {
    private val mix get() = LinuxMix.of("debian")
    val accent get() = LinuxMix.accentOf("debian") ?: Color(0xFF3584E4)
    val bar = Color(0xFF000000)
    val headerbar get() = mix?.base ?: Color(0xFF2E2E32)
    val window get() = mix?.down(.2f) ?: Color(0xFF222226)
    val view get() = mix?.down(.3f) ?: Color(0xFF1D1D20)
    val popover get() = mix?.base ?: Color(0xFF2E2E32)
    val button get() = mix?.up(.07f) ?: Color(0xFF3A3A3F)
    val buttonOn get() = mix?.up(.15f) ?: Color(0xFF4A4A50)
    val ink = Color(0xFFFFFFFF)
    val sub = Color(0xFFB0B0B6)
    val red get() = LinuxMix.accentOf("debian") ?: Color(0xFFD70A53)
}

/** The Debian logo pictures (the swirl, and the swirl with the "debian" word), taken from the Debian artwork in extras/linux. */
internal object DebianArt {
    private val cache = HashMap<String, ImageBitmap?>()
    fun bitmap(ctx: Context, name: String): ImageBitmap? = synchronized(cache) {
        cache.getOrPut(name) { runCatching { ctx.assets.open("debian/$name.png").use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull() }
    }
}

/** The swirl ([white] for the white one GNOME puts on dark grey), or the whole logo with the word ([word]). */
@Composable
internal fun DebianLogo(height: Dp, modifier: Modifier = Modifier, word: Boolean = false, white: Boolean = false) {
    val ctx = LocalContext.current
    if (LinuxMix.of("debian") != null) { Box(modifier) { MixLogo("debian", height) {} }; return }
    val b = remember(word, white) { DebianArt.bitmap(ctx, if (word) "logo" else if (white) "swirl_white" else "swirl") }
    if (b != null) Image(b, null, modifier.height(height).aspectRatio(b.width / b.height.toFloat()), contentScale = ContentScale.Fit)
}

/** Debian 13's own wallpaper (Ceratopsian) is the picture the look starts on. */
internal const val DEBIAN_DEFAULT_WALL = 1

/** "Dec 18  16:23", as GNOME's clock reads (the locale's short month and day, the time in the phone's 12/24 h). */
private fun gnomeClock(now: Long): String {
    val loc = Locale.getDefault()
    val day = SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(loc, "MMMd"), loc).format(Date(now))
    val t = SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm" else "h:mm a", loc).format(Date(now))
    return "$day  $t"
}

@Composable
private fun rememberNow(step: Long = 10_000L): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedVisible(step) { while (true) { now = System.currentTimeMillis(); delay(step) } }
    return now
}

// ---------------------------------------------------------------- the top bar

/** GNOME's top bar: Activities as the workspace dots, the clock in the middle (it opens the calendar), the status icons (they open the quick settings). */
@Composable
internal fun DebianTopBar(modifier: Modifier, edge: Dp, clear: Boolean = false) {
    val now = rememberNow()
    var cal by remember { mutableStateOf(false) }
    var quick by remember { mutableStateOf(false) }
    Box(modifier.background(if (clear) Color.Transparent else Adw.bar.copy(alpha = if (LauncherPrefs.linuxGlass) .75f else 1f)).padding(horizontal = maxOf(4.dp, edge))) {
        // Activities: a pill for the workspace in view, a dot for each other one
        Row(Modifier.align(Alignment.CenterStart).clip(RoundedCornerShape(50)).background(if (LauncherSession.startOpen) Color(0x33FFFFFF) else Color.Transparent)
            .clickable { LauncherSession.startOpen = !LauncherSession.startOpen }.wheelWorkspaces().padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            (0 until LinuxDesk.count()).forEach { i ->
                val on = i == LinuxDesk.ws
                Box(Modifier.size(width = if (on) 30.dp else 7.dp, height = 7.dp).clip(RoundedCornerShape(50)).background(if (on) Adw.ink else Color(0x99FFFFFF)))
            }
        }
        Text(gnomeClock(now), color = Adw.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            modifier = Modifier.align(Alignment.Center).clip(RoundedCornerShape(50)).background(if (cal) Color(0x33FFFFFF) else Color.Transparent)
                .clickable { cal = !cal; quick = false }.padding(horizontal = 12.dp, vertical = 5.dp))
        Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
        if (clear) SpaceDials(distro("debian"), false, SpaceKit.barHeight("debian", 32.dp))
        Row(Modifier.clip(RoundedCornerShape(50)).background(if (quick) Color(0x33FFFFFF) else Color.Transparent)
            .clickable { quick = !quick; cal = false }.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PIcon("wifi", Adw.ink, 15.dp); PIcon("volume", Adw.ink, 15.dp); PIcon("battery", Adw.ink, 16.dp)
        }
        }
        if (cal) Popup(alignment = Alignment.TopCenter, offset = IntOffset(0, 96), onDismissRequest = { cal = false }, properties = PopupProperties(focusable = true)) { DateMenu(now) }
        if (quick) Popup(alignment = Alignment.TopEnd, offset = IntOffset(0, 96), onDismissRequest = { quick = false }, properties = PopupProperties(focusable = true)) { QuickSettings { quick = false } }
    }
}

/** GNOME's date menu: the day and the month calendar, and the notifications (Pulse's launcher keeps none: "No Notifications") with Do Not Disturb. */
@Composable
private fun DateMenu(now: Long) {
    val ctx = LocalContext.current
    val loc = Locale.getDefault()
    var month by remember { mutableIntStateOf(0) }
    val c = Calendar.getInstance().apply { timeInMillis = now; add(Calendar.MONTH, month); set(Calendar.DAY_OF_MONTH, 1) }
    val today = Calendar.getInstance().apply { timeInMillis = now }
    var dnd by remember { mutableStateOf(runCatching { (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager).currentInterruptionFilter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL }.getOrDefault(false)) }
    Column(Modifier.padding(8.dp).width(340.dp).shadow(14.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Adw.popover).padding(12.dp)) {
        Text(SimpleDateFormat("EEEE", loc).format(Date(now)), color = Adw.sub, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(loc, "yMMMMd"), loc).format(Date(now)), color = Adw.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x0FFFFFFF)).padding(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(30.dp).clip(CircleShape).clickable { month-- }, contentAlignment = Alignment.Center) { PIcon("back", Adw.ink, 14.dp) }
                Text(SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(loc, "MMMMy"), loc).format(c.time), color = Adw.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Box(Modifier.size(30.dp).clip(CircleShape).clickable { month++ }, contentAlignment = Alignment.Center) { PIcon("forward", Adw.ink, 14.dp) }
            }
            val first = c.firstDayOfWeek
            val names = (0 until 7).map { val k = Calendar.getInstance().apply { set(Calendar.DAY_OF_WEEK, (first - 1 + it) % 7 + 1) }; SimpleDateFormat("EEEEE", loc).format(k.time) }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp)) { names.forEach { Text(it, color = Adw.sub, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) } }
            val lead = (c.get(Calendar.DAY_OF_WEEK) - first + 7) % 7
            val days = c.getActualMaximum(Calendar.DAY_OF_MONTH)
            val cells = lead + days
            for (r in 0 until (cells + 6) / 7) Row(Modifier.fillMaxWidth()) {
                for (k in 0 until 7) {
                    val n = r * 7 + k - lead + 1
                    val isToday = month == 0 && n == today.get(Calendar.DAY_OF_MONTH)
                    Box(Modifier.weight(1f).height(32.dp), contentAlignment = Alignment.Center) {
                        if (n in 1..days) Box(Modifier.size(30.dp).clip(CircleShape).background(if (isToday) Adw.accent else Color.Transparent), contentAlignment = Alignment.Center) {
                            Text("$n", color = Adw.ink, fontSize = 12.sp, fontWeight = if (isToday) FontWeight.Bold else null)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            PIcon("bell", Adw.sub, 34.dp)
            Text(tr("No Notifications", "Bildirim Yok"), color = Adw.sub, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Do Not Disturb", "Rahatsız Etmeyin"), color = Adw.ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
            AdwSwitch(dnd) {
                dnd = !dnd
                QUICK.firstOrNull { it.en == "Quiet hours" }?.run?.invoke(ctx)
            }
            Spacer(Modifier.width(12.dp))
            Text(tr("Clear", "Temizle"), color = Adw.sub, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Adw.button).padding(horizontal = 12.dp, vertical = 6.dp))
        }
    }
}

/** libadwaita's switch: a pill, blue when on, with a white knob. */
@Composable
private fun AdwSwitch(on: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(width = 46.dp, height = 26.dp).clip(RoundedCornerShape(50)).background(if (on) Adw.accent else Adw.buttonOn).clickable(onClick = onClick).padding(3.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
        Box(Modifier.size(20.dp).clip(CircleShape).background(Color.White))
    }
}

/** A symbolic picture GNOME uses that Pulse's icon set lacks: the plane, the Bluetooth rune, the half-moon of Dark Style, the leaf-like power mode. */
@Composable
private fun AdwGlyph(kind: String, tint: Color, size: Dp) {
    when (kind) {
        "wifi" -> PIcon("wifi", tint, size)
        "rotate" -> PIcon("rotate", tint, size)
        "power" -> PIcon("bolt", tint, size)
        "night" -> PIcon("sleep", tint, size)
        else -> Canvas(Modifier.size(size)) {
            val s = this.size.width
            val w = s * .09f
            when (kind) {
                "bt" -> {
                    val p = Path().apply {
                        moveTo(s * .28f, s * .32f); lineTo(s * .72f, s * .68f); lineTo(s * .5f, s * .88f); lineTo(s * .5f, s * .12f); lineTo(s * .72f, s * .32f); lineTo(s * .28f, s * .68f)
                    }
                    drawPath(p, tint, style = Stroke(w, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                }
                "plane" -> {
                    val p = Path().apply {
                        moveTo(s * .5f, s * .06f); lineTo(s * .58f, s * .16f); lineTo(s * .58f, s * .4f); lineTo(s * .94f, s * .6f); lineTo(s * .94f, s * .7f); lineTo(s * .58f, s * .58f)
                        lineTo(s * .58f, s * .8f); lineTo(s * .7f, s * .9f); lineTo(s * .7f, s * .96f); lineTo(s * .5f, s * .9f); lineTo(s * .3f, s * .96f); lineTo(s * .3f, s * .9f)
                        lineTo(s * .42f, s * .8f); lineTo(s * .42f, s * .58f); lineTo(s * .06f, s * .7f); lineTo(s * .06f, s * .6f); lineTo(s * .42f, s * .4f); lineTo(s * .42f, s * .16f); close()
                    }
                    drawPath(p, tint)
                }
                "dark" -> {
                    drawCircle(tint, s * .4f, Offset(s / 2, s / 2), style = Stroke(w))
                    drawArc(tint, 90f, 180f, true, Offset(s * .1f, s * .1f), Size(s * .8f, s * .8f))
                }
                else -> drawCircle(tint, s * .35f, Offset(s / 2, s / 2), style = Stroke(w))
            }
        }
    }
}

/**
 * GNOME 48's quick settings: the battery, Screenshot, Settings, Lock and Power Off at the head, the sound and brightness sliders, then the toggles in two
 * columns (Wi-Fi, Bluetooth, Power Mode, Night Light, Dark Style, Airplane Mode). The toggles switch the phone's own (with root or Shizuku; else the page opens).
 */
@Composable
private fun QuickSettings(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager }
    val maxVol = remember { am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableStateOf(am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) / maxVol.toFloat()) }
    var bri by remember { mutableStateOf(runCatching { android.provider.Settings.System.getInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS) / 255f }.getOrDefault(.5f)) }
    val bat = remember { (ctx.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) }
    var rev by remember { mutableIntStateOf(0) }
    LaunchedVisible(Unit) { while (true) { delay(1500); rev++ } }
    fun tile(en: String) = QUICK.firstOrNull { it.en == en }
    fun isOn(en: String) = runCatching { tile(en)?.state?.invoke(ctx) == true }.getOrDefault(false)
    var night by remember { mutableStateOf(false) }
    @Composable fun Round(icon: String, onClick: () -> Unit) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(Adw.button).clickable(onClick = onClick), contentAlignment = Alignment.Center) { PIcon(icon, Adw.ink, 17.dp) }
    }
    @Composable fun Slider(icon: String, v: Float, set: (Float) -> Unit) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon(icon, Adw.ink, 17.dp)
            BoxWithConstraints(Modifier.padding(start = 12.dp).weight(1f).height(24.dp).pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(); set((down.position.x / size.width).coerceIn(0f, 1f))
                    do { val e = awaitPointerEvent(); e.changes.forEach { set((it.position.x / size.width).coerceIn(0f, 1f)); it.consume() } } while (e.changes.any { it.pressed })
                }
            }) {
                Box(Modifier.align(Alignment.CenterStart).fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Adw.buttonOn))
                Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(v.coerceIn(0f, 1f)).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Adw.accent))
                Box(Modifier.align(Alignment.CenterStart).padding(start = (maxWidth - 20.dp) * v.coerceIn(0f, 1f)).size(20.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(Color.White))
            }
        }
    }
    @Composable fun Toggle(glyph: String, label: String, sub: String?, on: Boolean, more: Boolean, modifier: Modifier, onClick: () -> Unit) {
        Row(modifier.height(52.dp).clip(RoundedCornerShape(50)).background(if (on) Adw.accent else Adw.button).clickable(onClick = onClick).padding(start = 16.dp, end = if (more) 4.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            AdwGlyph(glyph, Adw.ink, 17.dp)
            Column(Modifier.padding(start = 10.dp).weight(1f)) {
                Text(label, color = Adw.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (sub != null) Text(sub, color = Adw.ink.copy(alpha = .8f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (more) Box(Modifier.padding(start = 4.dp).size(width = 1.dp, height = 28.dp).background(Color(0x33FFFFFF)))
            if (more) Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { PIcon("forward", Adw.ink, 13.dp) }
        }
    }
    val wifi = rev >= 0 && isOn("Wi-Fi"); val bt = isOn("Bluetooth"); val saver = isOn("Battery saver"); val air = isOn("Airplane mode")
    val dark = isOn("Dark mode"); val rot = !isOn("Rotation lock")
    Column(Modifier.padding(8.dp).width(340.dp).shadow(14.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp)).background(Adw.popover).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.clip(RoundedCornerShape(50)).background(Adw.button).clickable {
                onClose(); runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_POWER_USAGE_SUMMARY).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("battery", Adw.ink, 16.dp)
                Text("$bat %", color = Adw.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
            }
            Spacer(Modifier.weight(1f))
            Round("screenshot") { onClose(); QUICK.firstOrNull { it.en == "Screenshot" }?.run?.invoke(ctx) }
            Spacer(Modifier.width(8.dp))
            Round("settings") { onClose(); openLauncherSettings(ctx) }
            Spacer(Modifier.width(8.dp))
            Round("lock") { onClose(); LauncherSession.lockOpen = true }
            Spacer(Modifier.width(8.dp))
            PowerClick(onDone = onClose, modifier = Modifier.size(38.dp).clip(CircleShape).background(Adw.button)) { PIcon("power", Adw.ink, 17.dp) }
        }
        Spacer(Modifier.height(10.dp))
        Slider("volume", vol) { vol = it; runCatching { am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (it * maxVol).toInt(), 0) } }
        Slider("light", bri) { bri = it; runCatching { if (android.provider.Settings.System.canWrite(ctx)) android.provider.Settings.System.putInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, (it * 255).toInt().coerceIn(1, 255)) } }
        Spacer(Modifier.height(10.dp))
        val rows = listOf(
            listOf(Triple("wifi", "Wi-Fi", wifi), Triple("bt", "Bluetooth", bt)),
            listOf(Triple("power", tr("Power Mode", "Güç Kipi"), saver), Triple("night", tr("Night Light", "Gece Işığı"), night)),
            listOf(Triple("dark", tr("Dark Style", "Koyu Biçem"), dark), Triple("plane", tr("Airplane Mode", "Uçak Kipi"), air)),
            listOf(Triple("rotate", tr("Auto Rotate", "Otomatik Döndür"), rot)),
        )
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (g, label, on) ->
                    val sub = when (g) {
                        "wifi" -> if (on) (wifiName(ctx) ?: tr("Connected", "Bağlı")) else null
                        "power" -> if (on) tr("Power Saver", "Güç Tasarrufu") else tr("Balanced", "Dengeli")
                        else -> null
                    }
                    Toggle(g, label, sub, on, g == "wifi" || g == "bt" || g == "power", Modifier.weight(1f)) {
                        when (g) {
                            "wifi" -> tile("Wi-Fi")?.run?.invoke(ctx)
                            "bt" -> tile("Bluetooth")?.run?.invoke(ctx)
                            "power" -> tile("Battery saver")?.run?.invoke(ctx)
                            "night" -> { night = !night; runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                            "dark" -> tile("Dark mode")?.run?.invoke(ctx)
                            "plane" -> tile("Airplane mode")?.run?.invoke(ctx)
                            "rotate" -> tile("Rotation lock")?.run?.invoke(ctx)
                        }
                        rev++
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

// ---------------------------------------------------------------- the overview

/**
 * GNOME's overview: the search at the top, the windows of the workspace in view (a tap brings one up, the cross closes it) or the app grid in pages,
 * and the dash at the foot: the favourites, a line, and Show Apps. It opens on the app grid when no window is open.
 */
@Composable
internal fun DebianOverview(state: LauncherState, onClose: () -> Unit, modifier: Modifier) {
    val ctx = LocalContext.current
    var q by remember { mutableStateOf("") }
    val windows = DesktopWindows.list.filter { it.ws == LinuxDesk.ws }
    var apps by remember { mutableStateOf(windows.isEmpty()) }
    val list = remember(q, state.apps) { state.apps.filter { !it.pkg.startsWith("pulse:x:win:fun:") && it.label.contains(q.trim(), true) } }
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val wall = remember(land, LinuxWalls.rev, LauncherPrefs.wallIndex("debian")) { val dm = ctx.resources.displayMetrics; LinuxWalls.bitmap(ctx, "debian", land, maxOf(dm.widthPixels, dm.heightPixels) / 3) }
    Box(modifier.fillMaxSize().background(Color(0xFF242428)).pointerInput(Unit) { detectVerticalDragGestures { _, dy -> if (dy < -30f) apps = true else if (dy > 30f && apps && q.isEmpty()) apps = false } }) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // the search entry
            Row(Modifier.widthIn(max = 420.dp).fillMaxWidth(.84f).clip(RoundedCornerShape(50)).background(Adw.button).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("search", Adw.sub, 16.dp)
                Box(Modifier.padding(start = 10.dp).weight(1f)) {
                    if (q.isEmpty()) Text(tr("Type to search", "Aramak için yazın"), color = Adw.sub, fontSize = 14.sp)
                    BasicTextField(q, { q = it; if (it.isNotEmpty()) apps = true }, singleLine = true, textStyle = TextStyle(color = Adw.ink, fontSize = 14.sp), cursorBrush = SolidColor(Adw.accent), modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { list.firstOrNull()?.let { state.open(it); onClose() } }))
                }
            }
            // the workspaces: the one in view as a card of its wallpaper with its windows, the others as small cards at its sides
            if (!apps) {
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0 until LinuxDesk.count()).forEach { i ->
                        Box(Modifier.size(width = 44.dp, height = 28.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF3A3A3F))
                            .border(if (i == LinuxDesk.ws) 2.dp else 0.dp, if (i == LinuxDesk.ws) Adw.ink else Color.Transparent, RoundedCornerShape(6.dp)).clickable { LinuxDesk.go(i) }) {
                            if (wall != null) Image(wall, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF303034))
                    .clickable { onClose() }) {
                    if (wall != null) Image(wall, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    if (windows.isNotEmpty()) LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(windows, key = { it.id }) { w ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.fillMaxWidth().height(120.dp).shadow(8.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(Adw.window)
                                    .clickable { w.min = false; DesktopWindows.front(w); onClose() }) {
                                    Box(Modifier.fillMaxWidth().height(26.dp).background(Adw.headerbar), contentAlignment = Alignment.Center) {
                                        Text(w.title, color = Adw.ink, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 26.dp))
                                    }
                                    Box(Modifier.align(Alignment.TopEnd).padding(3.dp).size(20.dp).clip(CircleShape).background(Color(0x33FFFFFF)).clickable { DesktopWindows.close(w) }, contentAlignment = Alignment.Center) {
                                        PIcon("close", Adw.ink, 11.dp)
                                    }
                                    val key = FlatRemix.keyOf("pulse:x:" + w.start)
                                    Box(Modifier.align(Alignment.Center).padding(top = 20.dp)) { if (key != null) FlatRemixIcon(key, 40.dp) else PIcon("apps", Adw.sub, 34.dp) }
                                }
                                Text(w.title, color = Adw.ink, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(50)).background(Color(0x99000000)).padding(horizontal = 8.dp, vertical = 2.dp))
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(GridCells.Adaptive(92.dp), Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp)) {
                    items(list, key = { it.pkg }) { app ->
                        Column(Modifier.padding(4.dp).clip(RoundedCornerShape(14.dp)).appTap(state, app) { state.open(app); onClose() }.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            LaunchAppPicture(app, 56.dp, Adw.accent, Color.White)
                            Text(app.label, color = Adw.ink, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
            }
            // the dash
            Row(Modifier.padding(bottom = 12.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF38383D)).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                LazyRow(Modifier.widthIn(max = 420.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(state.dock, key = { it.pkg }) { app ->
                        Box(Modifier.size(54.dp).clip(RoundedCornerShape(14.dp)).appTap(state, app) { state.open(app); onClose() }, contentAlignment = Alignment.Center) {
                            LaunchAppPicture(app, 44.dp, Adw.accent, Color.White)
                        }
                    }
                }
                if (state.dock.isNotEmpty()) Box(Modifier.padding(horizontal = 6.dp).size(width = 1.dp, height = 36.dp).background(Color(0x44FFFFFF)))
                Box(Modifier.size(54.dp).clip(RoundedCornerShape(14.dp)).background(if (apps) Color(0x33FFFFFF) else Color.Transparent).clickable { apps = !apps; q = "" }, contentAlignment = Alignment.Center) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { repeat(3) { Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { repeat(3) { Box(Modifier.size(6.dp).clip(CircleShape).background(Adw.ink)) } } } }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- GNOME's background menu

/** The menu of GNOME's empty desktop: Change Background…, Display Settings, Settings (and Debian's other desktops). */
@Composable
internal fun DebianDeskMenu(onClose: () -> Unit) {
    val ctx = LocalContext.current
    var sub by remember { mutableStateOf(false) }
    LinuxMenu(onClose, 240.dp) {
        LxItem(null, tr("Change Background…", "Arka Planı Değiştir…")) { onClose(); LinuxDesk.wallPick = true }
        LxSep()
        LxItem(null, tr("Display Settings", "Ekran Ayarları")) { onClose(); runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
        LxItem(null, tr("Settings", "Ayarlar")) { onClose(); openLinuxSettings(ctx, "debian") }
        LxSep()
        LxItem(null, tr("Desktop Environment", "Masaüstü ortamı"), more = true, open = sub) { sub = !sub }
        if (sub) lxDesks(Distro.DEBIAN).forEach { (k, n) -> LxItem(null, "   $n", checked = lxDesk(Distro.DEBIAN) == k) { onClose(); setLxDesk(ctx, Distro.DEBIAN, k) } }
    }
}

// ---------------------------------------------------------------- boot, sign-in and lock

/** Debian 13's boot splash: the Ceratopsian picture, the Debian logo in its middle and a thin bar filling under it. A tap skips it. */
@Composable
internal fun DebianPlymouth(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val bmp = remember(land) { val dm = ctx.resources.displayMetrics; LinuxWalls.bitmap(ctx, "debian", land, maxOf(dm.widthPixels, dm.heightPixels) / 2, DEBIAN_DEFAULT_WALL) }
    val p = remember { Animatable(0f) }
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        fade.animateTo(1f, tween(400))
        p.animateTo(1f, tween(2800, easing = LinearEasing))
        fade.animateTo(0f, tween(300))
        onDone()
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF1B2A3A)).clickable(remember { MutableInteractionSource() }, null) { onDone() }) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }) {
            if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                DebianLogo(70.dp, word = true)
                Box(Modifier.padding(top = 34.dp).size(width = 160.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x40FFFFFF))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(p.value).background(Color.White))
                }
            }
        }
    }
}

/** The person's picture of GNOME: a grey disc with the outline of a person. */
@Composable
private fun AdwAvatar(size: Dp) {
    Canvas(Modifier.size(size).clip(CircleShape).background(Color(0xFF5E5C64))) {
        val s = this.size.width
        val ink = Color(0xFFDEDDDA)
        drawCircle(ink, s * .17f, Offset(s / 2, s * .4f))
        drawArc(ink, 180f, 180f, true, Offset(s * .22f, s * .62f), Size(s * .56f, s * .5f))
    }
}

/** The password entry of GDM and the lock screen: a dark rounded box, the dots, and the arrow that signs in. */
@Composable
private fun AdwPassword(onGo: () -> Unit) {
    var pass by remember { mutableStateOf("") }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
    Row(Modifier.widthIn(max = 300.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(Color(0x26FFFFFF)).padding(horizontal = 12.dp, vertical = 11.dp)) {
            if (pass.isEmpty()) Text(tr("Password", "Parola"), color = Color(0x99FFFFFF), fontSize = 14.sp)
            BasicTextField(pass, { pass = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 14.sp), cursorBrush = SolidColor(Color.White),
                visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth().focusRequester(fr),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { onGo() }))
        }
        Box(Modifier.padding(start = 8.dp).size(40.dp).clip(CircleShape).background(if (pass.isEmpty()) Color(0x26FFFFFF) else Adw.accent).clickable { onGo() }, contentAlignment = Alignment.Center) {
            PIcon("forward", Color.White, 16.dp)
        }
    }
}

/**
 * Debian's sign-in (GDM, [lock] false): GNOME's dark grey, the clock and the status icons on the bar, the user in the middle, the Debian logo at the foot;
 * a tap on the user asks for the password. The lock screen ([lock] true): the blurred wallpaper with the date and the big time, a tap or a swipe up asks.
 */
@Composable
internal fun DebianGdm(lock: Boolean, onUnlock: () -> Unit) {
    val ctx = LocalContext.current
    val now = rememberNow()
    val loc = Locale.getDefault()
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val bmp = remember(land, LauncherPrefs.wallIndex("debian")) { if (!lock) null else { val dm = ctx.resources.displayMetrics; LinuxWalls.bitmap(ctx, "debian", land, maxOf(dm.widthPixels, dm.heightPixels) / 2) } }
    var ask by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color(0xFF222226)).clickable(remember { MutableInteractionSource() }, null) { if (lock) ask = true }
        .pointerInput(lock) { if (lock) detectVerticalDragGestures { _, dy -> if (dy < -20f) ask = true } }) {
        if (lock) {
            if (bmp != null) Image(bmp, null, Modifier.fillMaxSize().blur(if (ask) 40.dp else 26.dp), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (ask) .5f else .32f)))
        }
        // the bar: the clock in the middle, the status icons at the right
        Box(Modifier.fillMaxWidth().statusBarsPadding().height(32.dp).padding(horizontal = 12.dp)) {
            if (!lock || ask) Text(gnomeClock(now), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center))
            Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("wifi", Color.White, 15.dp); PIcon("volume", Color.White, 15.dp); PIcon("battery", Color.White, 16.dp)
                if (!lock) PowerClick(onDone = {}, modifier = Modifier.size(24.dp)) { PIcon("power", Color.White, 15.dp) }
            }
        }
        if (lock && !ask) {
            Column(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 90.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(loc, "EEEEMMMMd"), loc).format(Date(now)), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm" else "h:mm", loc).format(Date(now)), color = Color.White, fontSize = 88.sp, fontWeight = FontWeight.ExtraBold)
            }
            Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PIcon("back", Color(0xCCFFFFFF), 20.dp, Modifier.rotate(90f))
                Text(tr("Swipe up to unlock", "Kilidi açmak için yukarı kaydırın"), color = Color(0xCCFFFFFF), fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
            }
        } else {
            // the user, then the password once picked
            var picked by remember { mutableStateOf(lock) }
            Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(Modifier.clip(RoundedCornerShape(16.dp)).clickable(enabled = !picked) { picked = true }.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    AdwAvatar(if (picked) 128.dp else 96.dp)
                    Text("user", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
                }
                if (picked) {
                    Spacer(Modifier.height(16.dp))
                    AdwPassword(onUnlock)
                    Spacer(Modifier.height(18.dp))
                    Text(tr("Cancel", "İptal"), color = Color.White, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0x26FFFFFF))
                        .clickable { if (lock) ask = false else picked = false }.padding(horizontal = 18.dp, vertical = 8.dp))
                } else Text(tr("Not listed?", "Listede yok mu?"), color = Color(0xB3FFFFFF), fontSize = 13.sp, modifier = Modifier.padding(top = 26.dp))
            }
        }
        // Debian puts its logo at the foot of GDM
        if (!lock) Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 28.dp)) { DebianLogo(46.dp, word = true) }
    }
}
