package com.umutk.pulse.extras.launcher

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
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
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/*
 * Ubuntu's own desktop (GNOME Shell with the Ubuntu Dock and the Yaru theme, as Ubuntu 24.04 / 26.04 ship it): the black top bar with the workspace
 * indicator, the date in the middle and the status menu at the right; the dock down the left edge with Show Apps at its foot; the overview (the
 * workspaces and their windows, or the app grid in pages); the quick settings and the date menu; Yaru's orange folders and app icons; Files
 * (Nautilus); GDM's sign-in, GNOME's lock screen and Ubuntu's boot splash. The Xubuntu edition (Xfce) keeps the shared Xfce desktop.
 */

/** GNOME's colours (Yaru dark). */
internal object Yaru {
    private val mix get() = LinuxMix.of("ubuntu")
    val orange get() = LinuxMix.accentOf("ubuntu") ?: Color(0xFFE95420)
    val bar = Color(0xFF000000)
    val popover get() = mix?.base ?: Color(0xFF2A2A2A)
    val button get() = mix?.up(.1f) ?: Color(0xFF424242)
    val buttonHi get() = mix?.up(.16f) ?: Color(0xFF4E4E4E)
    val text = Color(0xFFF7F7F7)
    val sub = Color(0xFFB0B0B0)
    val view get() = mix?.down(.3f) ?: Color(0xFF1E1E1E)
    val header get() = mix?.up(.02f) ?: Color(0xFF303030)
    val sidebar get() = mix?.down(.12f) ?: Color(0xFF262626)
    val line get() = mix?.up(.08f) ?: Color(0xFF3A3A3A)
    val dock = Color(0xE6161616)
}

/** What GNOME's overview shows: the workspaces and their windows (Activities), or the app grid (Show Apps). */
internal object GnomeShell {
    var grid by mutableStateOf(true)
}

/** Whether the Ubuntu look draws GNOME (its default edition), not the Xubuntu (Xfce) one. */
internal fun ubuntuGnome(lookId: String = LauncherPrefs.look) = lookId == "ubuntu" && !lxXfce(Distro.UBUNTU)

// ---------------------------------------------------------------- pictures

/** Ubuntu's Circle of Friends: three heads round a broken ring. */
@Composable
internal fun UbuntuLogo(size: Dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    if (LinuxMix.of("ubuntu").let { it != null && it.id != "ubuntu" }) { Box(modifier) { MixLogo("ubuntu", size) {} }; return }
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val ring = r * .58f; val stroke = r * .19f; val head = r * .17f; val headAt = r * .80f
        val gap = 32f
        val heads = listOf(60f, 180f, 300f)
        heads.forEachIndexed { i, a ->
            val next = heads[(i + 1) % 3] + if (i == 2) 360f else 0f
            drawArc(color, a + gap, next - a - 2 * gap, false, Offset(center.x - ring, center.y - ring), Size(ring * 2, ring * 2), style = Stroke(stroke))
            val rad = Math.toRadians(a.toDouble())
            drawCircle(color, head, Offset(center.x + headAt * Math.cos(rad).toFloat(), center.y + headAt * Math.sin(rad).toFloat()))
        }
    }
}

/** The Ubuntu logo with its wordmark, as the boot splash and the sign-in screen draw it at their foot. */
@Composable
internal fun UbuntuWordmark(height: Dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        UbuntuLogo(height, color)
        Text("ubuntu", color = color, fontSize = (height.value * .78f).sp, fontWeight = FontWeight.Light, modifier = Modifier.padding(start = height * .3f))
    }
}

/** The Yaru picture of a desktop item or one of the Ubuntu apps, by the item; null when Yaru has none of its own (the app's icon is drawn then). */
internal fun yaruKey(pkg: String): String? = when (pkg) {
    "pulse:files" -> "home"; "pulse:recycle" -> "trash"; "pulse:x:page:terminal" -> "terminal"; "pulse:x:page:filestabs" -> "files"
    "pulse:x:win:notepad", "pulse:x:linux:edit" -> "editor"; "pulse:x:linux:store", "pulse:x:linux:updates" -> "appcenter"; "pulse:x:linux:sysmon" -> "sysmon"; "pulse:x:linux:apps" -> "appcenter"
    "pulse:settings", "pulse:winsettings", "pulse:control" -> "settings"
    else -> null
}

/** The folder a file-manager item is, as Yaru names its folder pictures. */
internal fun yaruFolderKey(f: File): String = when (f.name.lowercase()) {
    "desktop" -> "desktop"; "documents" -> "documents"; "download", "downloads" -> "downloads"; "music" -> "music"
    "pictures" -> "pictures"; "movies", "videos" -> "videos"; "dcim" -> "camera"; "public" -> "public"; else -> "folder"
}

/** Yaru's icons, drawn: the orange folders with their symbols, the bin, and the Ubuntu apps (Terminal, Files, Text Editor, System Monitor, App Center, Settings). */
@Composable
internal fun YaruIcon(key: String, size: Dp, modifier: Modifier = Modifier) {
    val glyph = when (key) {
        "home" -> "home"; "documents" -> "document"; "downloads" -> "download"; "music" -> "music"; "pictures" -> "image"
        "videos" -> "video"; "camera" -> "camera"; "public" -> "users"; "desktop" -> "apps"; else -> null
    }
    val folder = key == "folder" || glyph != null
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val w = this.size.width; val h = this.size.height
            fun rr(l: Float, t: Float, r: Float, b: Float, c: Color, rad: Float = w * .07f) = drawRoundRect(c, Offset(w * l, h * t), Size(w * (r - l), h * (b - t)), CornerRadius(rad))
            fun rrB(l: Float, t: Float, r: Float, b: Float, br: Brush, rad: Float = w * .07f) = drawRoundRect(br, Offset(w * l, h * t), Size(w * (r - l), h * (b - t)), CornerRadius(rad))
            when {
                folder -> {
                    rr(.06f, .12f, .44f, .30f, Color(0xFFB93E12))
                    rr(.06f, .18f, .94f, .86f, Color(0xFFC8461A))
                    rr(.12f, .24f, .88f, .40f, Color(0xFFF4F1EE), w * .03f)
                    rrB(.06f, .30f, .94f, .86f, Brush.verticalGradient(listOf(Color(0xFFF7894F), Color(0xFFE95420)), h * .30f, h * .86f))
                }
                key == "trash" -> {
                    rr(.40f, .10f, .60f, .20f, Color(0xFF8C8C8C), w * .03f)
                    rr(.18f, .17f, .82f, .29f, Color(0xFFA8A8A8), w * .04f)
                    val p = Path().apply { moveTo(w * .24f, h * .30f); lineTo(w * .76f, h * .30f); lineTo(w * .70f, h * .90f); lineTo(w * .30f, h * .90f); close() }
                    drawPath(p, Brush.verticalGradient(listOf(Color(0xFFEDEDED), Color(0xFFC4C4C4)), h * .30f, h * .90f))
                    for (x in listOf(.38f, .50f, .62f)) drawLine(Color(0xFF9A9A9A), Offset(w * x, h * .38f), Offset(w * (x + (.5f - x) * .12f), h * .82f), w * .035f, StrokeCap.Round)
                }
                key == "terminal" -> {
                    rr(.08f, .12f, .92f, .88f, Color(0xFF2C2C2C), w * .1f)
                    rr(.08f, .12f, .92f, .26f, Color(0xFF454545), w * .1f)
                    drawRect(Color(0xFF454545), Offset(w * .08f, h * .20f), Size(w * .84f, h * .06f))
                    val p = Path().apply { moveTo(w * .22f, h * .42f); lineTo(w * .38f, h * .54f); lineTo(w * .22f, h * .66f) }
                    drawPath(p, Color.White, style = Stroke(w * .055f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawLine(Color.White, Offset(w * .44f, h * .68f), Offset(w * .64f, h * .68f), w * .055f, StrokeCap.Round)
                }
                key == "files" -> {
                    rr(.16f, .10f, .84f, .44f, Color(0xFFE95420), w * .06f)
                    rrB(.08f, .24f, .92f, .88f, Brush.verticalGradient(listOf(Color(0xFFF2F2F2), Color(0xFFCFCFCF)), h * .24f, h * .88f), w * .1f)
                    drawLine(Color(0xFFB5B5B5), Offset(w * .10f, h * .56f), Offset(w * .90f, h * .56f), w * .02f)
                    rr(.38f, .64f, .62f, .71f, Color(0xFF6E6E6E), w * .03f)
                    rr(.38f, .34f, .62f, .41f, Color(0xFF6E6E6E), w * .03f)
                }
                key == "editor" -> {
                    rr(.18f, .08f, .82f, .92f, Color(0xFFFAFAFA), w * .07f)
                    rr(.18f, .08f, .82f, .20f, Yaru.orange, w * .07f)
                    drawRect(Yaru.orange, Offset(w * .18f, h * .14f), Size(w * .64f, h * .06f))
                    for ((i, y) in listOf(.32f, .44f, .56f, .68f).withIndex()) drawLine(Color(0xFF9E9E9E), Offset(w * .28f, h * y), Offset(w * (if (i == 3) .54f else .72f), h * y), w * .035f, StrokeCap.Round)
                }
                key == "sysmon" -> {
                    rr(.08f, .12f, .92f, .88f, Color(0xFF2C2C2C), w * .1f)
                    for (y in listOf(.32f, .50f, .68f)) drawLine(Color(0xFF444444), Offset(w * .14f, h * y), Offset(w * .86f, h * y), w * .015f)
                    val pts = listOf(.16f to .70f, .30f to .58f, .42f to .64f, .56f to .36f, .70f to .50f, .84f to .30f)
                    val fill = Path().apply { moveTo(w * .16f, h * .82f); pts.forEach { (x, y) -> lineTo(w * x, h * y) }; lineTo(w * .84f, h * .82f); close() }
                    drawPath(fill, Yaru.orange.copy(alpha = .3f))
                    val line = Path().apply { pts.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(w * x, h * y) else lineTo(w * x, h * y) } }
                    drawPath(line, Yaru.orange, style = Stroke(w * .05f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                key == "appcenter" -> {
                    rrB(.08f, .08f, .92f, .92f, Brush.verticalGradient(listOf(Color(0xFFF7894F), Color(0xFFE95420))), w * .2f)
                    drawArc(Color.White, 180f, 180f, false, Offset(w * .37f, h * .24f), Size(w * .26f, h * .28f), style = Stroke(w * .05f))
                    rr(.28f, .38f, .72f, .78f, Color.White, w * .06f)
                }
                key == "settings" -> drawCircle(Brush.verticalGradient(listOf(Color(0xFF8E8E8E), Color(0xFF555555))), w * .44f)
                key == "ubuntu" -> drawCircle(Yaru.orange, w * .46f)
            }
        }
        when {
            folder && glyph != null -> PIcon(glyph, Color(0xFF8C2E0B).copy(alpha = .8f), size * .34f, Modifier.offset(y = size * .08f))
            key == "settings" -> PIcon("settings", Color.White, size * .56f)
            key == "ubuntu" -> UbuntuLogo(size * .7f)
        }
    }
}

/** An item of the Ubuntu desktop, dock or app grid: its Yaru picture when Yaru has one, else the app's own icon. */
@Composable
internal fun UbuntuAppPicture(app: LaunchApp, size: Dp) {
    val ctx = LocalContext.current
    val own = rememberOwnIcon(ctx, app.pkg)
    val k = yaruKey(app.pkg)
    when {
        own == null && k != null -> YaruIcon(k, size)
        own == null && app.icon == null && app.iconKey != null -> {
            // Pulse's own apps as Yaru draws an app: a rounded tile in one of Ubuntu's colours, the symbol in white
            val tones = listOf(Color(0xFFE95420) to Color(0xFFF7894F), Color(0xFF77216F) to Color(0xFFA34A9B), Color(0xFF2C6FB7) to Color(0xFF5A9BE0),
                Color(0xFF3A8A4E) to Color(0xFF62B371), Color(0xFF5E5E5E) to Color(0xFF8A8A8A))
            val (lo, hi) = tones[(app.pkg.hashCode() and 0x7fffffff) % tones.size]
            Box(Modifier.size(size), contentAlignment = Alignment.Center) {
                Box(Modifier.size(size * .9f).clip(RoundedCornerShape(size * .22f)).background(Brush.verticalGradient(listOf(hi, lo))), contentAlignment = Alignment.Center) {
                    PIcon(app.iconKey, Color.White, size * .5f)
                }
            }
        }
        else -> LaunchAppPicture(app, size, Yaru.orange, Color.White)
    }
}

/** GNOME's symbolic icons that Pulse's set has no picture for: Bluetooth and the plane. */
@Composable
internal fun GnSymbol(kind: String, tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val s = Stroke(w * .1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            "bluetooth" -> drawPath(Path().apply {
                moveTo(w * .28f, h * .32f); lineTo(w * .70f, h * .68f); lineTo(w * .50f, h * .88f); lineTo(w * .50f, h * .12f); lineTo(w * .70f, h * .32f); lineTo(w * .28f, h * .68f)
            }, tint, style = s)
            "plane" -> {
                drawLine(tint, Offset(w * .5f, h * .10f), Offset(w * .5f, h * .82f), w * .12f, StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * .10f, h * .60f); lineTo(w * .5f, h * .38f); lineTo(w * .90f, h * .60f) }, tint, style = s)
                drawPath(Path().apply { moveTo(w * .32f, h * .90f); lineTo(w * .5f, h * .78f); lineTo(w * .68f, h * .90f) }, tint, style = s)
            }
        }
    }
}

// ---------------------------------------------------------------- the top bar

/** GNOME's top bar: the workspace indicator (Activities), the date and time in the middle, the status icons at the right. */
@Composable
internal fun UbuntuTopBar(state: LauncherState) {
    var date by remember { mutableStateOf(false) }
    var quick by remember { mutableStateOf(false) }
    val barPx = with(LocalDensity.current) { SpaceKit.barHeight("ubuntu", 32.dp).roundToPx() }
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { WorkspaceIndicator() }
        Box {
            GnomeClock(on = date) { date = !date; quick = false }
            if (date) Popup(alignment = Alignment.TopCenter, offset = IntOffset(0, barPx), onDismissRequest = { date = false }, properties = PopupProperties(focusable = true)) {
                GnomeDateMenu(state) { date = false }
            }
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            Row(verticalAlignment = Alignment.CenterVertically) {
            if (SpaceKit.bar("ubuntu")) SpaceDials(distro("ubuntu"), false, SpaceKit.barHeight("ubuntu", 32.dp))
            Row(Modifier.clip(RoundedCornerShape(50)).background(if (quick) Color(0x40FFFFFF) else Color.Transparent).clickable { quick = !quick; date = false }
                .padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                PIcon("wifi", Yaru.text, 15.dp); PIcon("volume", Yaru.text, 15.dp); PIcon("battery", Yaru.text, 15.dp); PIcon("power", Yaru.text, 14.dp)
            }
            }
            if (quick) Popup(alignment = Alignment.TopEnd, offset = IntOffset(0, barPx), onDismissRequest = { quick = false }, properties = PopupProperties(focusable = true)) {
                GnomeQuickSettings { quick = false }
            }
        }
    }
}

/** The workspace indicator of GNOME 45+: the workspace in view a long pill, the others dots; a tap opens the overview, a tap on a dot goes there first. */
@Composable
private fun WorkspaceIndicator() {
    val open = LauncherSession.startOpen && !GnomeShell.grid
    Row(Modifier.clip(RoundedCornerShape(50)).background(if (open) Color(0x40FFFFFF) else Color.Transparent)
        .clickable { if (open) LauncherSession.startOpen = false else { GnomeShell.grid = false; LauncherSession.startOpen = true } }
        .wheelWorkspaces().padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        (0 until LinuxDesk.count()).forEach { i ->
            val on = i == LinuxDesk.ws
            val w by animateDpAsState(if (on) 30.dp else 7.dp, label = "ws")
            Box(Modifier.size(width = w, height = 7.dp).clip(CircleShape).background(if (on) Yaru.text else Yaru.text.copy(alpha = .5f)))
        }
    }
}

@Composable
private fun GnomeClock(on: Boolean, onClick: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedVisible(Unit) { while (true) { now = System.currentTimeMillis(); delay(15_000L) } }
    val t = SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm" else "h:mm a", Locale.getDefault()).format(Date(now))
    Text(SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(now)) + "  " + t, color = Yaru.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) Color(0x40FFFFFF) else Color.Transparent).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 5.dp))
}

/** A drag or tap on a slider track: x and the width, in pixels. */
private fun Modifier.gnSlide(onX: (Float, Float) -> Unit): Modifier = this.then(Modifier.pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(); onX(down.position.x, size.width.toFloat())
        do { val e = awaitPointerEvent(); e.changes.forEach { onX(it.position.x, size.width.toFloat()); it.consume() } } while (e.changes.any { it.pressed })
    }
})

@Composable
internal fun GnSlider(v: Float, icon: @Composable () -> Unit, set: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { icon() }
        BoxWithConstraints(Modifier.padding(start = 6.dp, end = 8.dp).weight(1f).height(24.dp).gnSlide { x, w -> set((x / w).coerceIn(0f, 1f)) }) {
            Box(Modifier.align(Alignment.CenterStart).fillMaxWidth().height(5.dp).clip(CircleShape).background(Color(0xFF5A5A5A)))
            Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(v.coerceIn(0f, 1f)).height(5.dp).clip(CircleShape).background(Yaru.orange))
            Box(Modifier.align(Alignment.CenterStart).padding(start = (maxWidth - 20.dp) * v.coerceIn(0f, 1f)).size(20.dp).clip(CircleShape).background(Color(0xFFF2F2F2)))
        }
    }
}

/** GNOME's switch: a pill with its knob, orange when on. */
@Composable
internal fun GnSwitch(on: Boolean, onClick: () -> Unit) {
    val x by animateDpAsState(if (on) 20.dp else 2.dp, label = "sw")
    Box(Modifier.size(width = 44.dp, height = 24.dp).clip(CircleShape).background(if (on) Yaru.orange else Color(0xFF555555)).clickable(onClick = onClick)) {
        Box(Modifier.offset(x = x, y = 2.dp).size(20.dp).clip(CircleShape).background(Color.White))
    }
}

/** GNOME's quick settings (GNOME 46): the battery and the round buttons, the sound and brightness sliders, the toggle pills two to a row. */
@Composable
internal fun GnomeQuickSettings(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var rev by remember { mutableIntStateOf(0) }
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager }
    val maxVol = remember { am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableStateOf(am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) / maxVol.toFloat()) }
    var bri by remember { mutableStateOf(runCatching { android.provider.Settings.System.getInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS) / 255f }.getOrDefault(.5f)) }
    val bm = remember { ctx.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager }
    val bat = remember(rev) { bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) }
    fun page(a: String) { onClose(); runCatching { ctx.startActivity(Intent(a).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    fun tile(en: String) = QUICK.firstOrNull { it.en == en }
    fun isOn(en: String) = runCatching { tile(en)?.state?.invoke(ctx) == true }.getOrDefault(false)
    fun flip(en: String) { tile(en)?.run?.invoke(ctx); scope.launch { delay(600); rev++; delay(1200); rev++ } }
    val night = remember(rev) { runCatching { android.provider.Settings.Secure.getInt(ctx.contentResolver, "night_display_activated", 0) == 1 }.getOrDefault(false) }
    @Composable fun RoundBtn(onClick: () -> Unit, content: @Composable () -> Unit) {
        Box(Modifier.padding(start = 8.dp).size(40.dp).clip(CircleShape).background(Yaru.button).clickable(onClick = onClick), contentAlignment = Alignment.Center) { content() }
    }
    @Composable fun Pill(on: Boolean, title: String, sub: String?, icon: @Composable (Color) -> Unit, more: (() -> Unit)?, modifier: Modifier, onClick: () -> Unit) {
        val bg = if (on) Yaru.orange else Yaru.button
        val ink = if (on) Color.White else Yaru.text
        Row(modifier.height(52.dp).clip(CircleShape).background(bg), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).fillMaxHeight().clickable(onClick = onClick).padding(start = 14.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                icon(ink)
                Column(Modifier.padding(start = 10.dp)) {
                    Text(title, color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (sub != null) Text(sub, color = ink.copy(alpha = .8f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (more != null) {
                Box(Modifier.width(1.dp).height(28.dp).background(ink.copy(alpha = .25f)))
                Box(Modifier.width(40.dp).fillMaxHeight().clickable(onClick = more), contentAlignment = Alignment.Center) { PIcon("chevron", ink, 14.dp, Modifier.offset(x = (-2).dp)) }
            }
        }
    }
    val wifi = remember(rev) { isOn("Wi-Fi") }
    val bt = remember(rev) { isOn("Bluetooth") }
    val saver = remember(rev) { isOn("Battery saver") }
    val dark = remember(rev) { isOn("Dark mode") }
    val air = remember(rev) { isOn("Airplane mode") }
    val ssid = remember(rev) { if (wifi) wifiName(ctx) else null }
    Column(Modifier.padding(horizontal = 6.dp).widthIn(max = 380.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Yaru.popover)
        .border(1.dp, Color(0xFF3A3A3A), RoundedCornerShape(26.dp)).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.clip(CircleShape).background(Yaru.button).clickable { page(Intent.ACTION_POWER_USAGE_SUMMARY) }.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                PIcon("battery", Yaru.text, 16.dp)
                Text("$bat %", color = Yaru.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
            }
            Spacer(Modifier.weight(1f))
            RoundBtn({ onClose(); openLauncherSettings(ctx) }) { PIcon("settings", Yaru.text, 18.dp) }
            RoundBtn({ onClose(); LauncherSession.lockOpen = true }) { PIcon("lock", Yaru.text, 18.dp) }
            Box(Modifier.padding(start = 8.dp)) {
                PowerClick(onDone = onClose, modifier = Modifier.size(40.dp).clip(CircleShape).background(Yaru.button)) { PIcon("power", Yaru.text, 18.dp) }
            }
        }
        Spacer(Modifier.height(10.dp))
        GnSlider(vol, { PIcon("volume", Yaru.text, 18.dp) }) { vol = it; runCatching { am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (it * maxVol).toInt(), 0) } }
        GnSlider(bri, { PIcon("light", Yaru.text, 18.dp) }) { bri = it; runCatching { if (android.provider.Settings.System.canWrite(ctx)) android.provider.Settings.System.putInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, (it * 255).toInt().coerceIn(1, 255)) } }
        Spacer(Modifier.height(10.dp))
        val gap = Arrangement.spacedBy(10.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
            Pill(wifi, "Wi-Fi", ssid ?: if (wifi) tr("On", "Açık") else tr("Off", "Kapalı"), { PIcon("wifi", it, 18.dp) }, { page(android.provider.Settings.ACTION_WIFI_SETTINGS) }, Modifier.weight(1f)) { flip("Wi-Fi") }
            Pill(bt, "Bluetooth", if (bt) tr("On", "Açık") else tr("Off", "Kapalı"), { GnSymbol("bluetooth", it, 18.dp) }, { page(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS) }, Modifier.weight(1f)) { flip("Bluetooth") }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
            Pill(saver, tr("Power Mode", "Güç Kipi"), if (saver) tr("Power Saver", "Güç Tasarrufu") else tr("Balanced", "Dengeli"), { PIcon("bolt", it, 18.dp) },
                { page(android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS) }, Modifier.weight(1f)) { flip("Battery saver") }
            Pill(night, tr("Night Light", "Gece Işığı"), null, { PIcon("light", it, 18.dp) }, null, Modifier.weight(1f)) { page("android.settings.NIGHT_DISPLAY_SETTINGS") }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
            Pill(dark, tr("Dark Style", "Koyu Biçem"), null, { PIcon("sleep", it, 18.dp) }, null, Modifier.weight(1f)) { flip("Dark mode") }
            Pill(air, tr("Airplane Mode", "Uçak Kipi"), null, { GnSymbol("plane", it, 18.dp) }, null, Modifier.weight(1f)) { flip("Airplane mode") }
        }
    }
}

/** GNOME's date menu: the notifications, the day and the month's calendar, Do Not Disturb and Clear. */
@Composable
internal fun GnomeDateMenu(state: LauncherState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var rev by remember { mutableIntStateOf(0) }
    var month by remember { mutableIntStateOf(0) }
    val dndTile = remember { QUICK.firstOrNull { it.en == "Quiet hours" } }
    val dnd = remember(rev) { runCatching { dndTile?.state?.invoke(ctx) == true }.getOrDefault(false) }
    var cleared by remember { mutableStateOf(false) }
    val notes = remember(LauncherBadges.counts, state.apps, cleared) {
        if (cleared) emptyList() else LauncherBadges.counts.filterValues { it > 0 }.mapNotNull { (pkg, n) -> state.apps.firstOrNull { it.pkg == pkg }?.let { it to n } }.take(6)
    }
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    @Composable fun Notifications(modifier: Modifier) {
        Column(modifier) {
            if (notes.isEmpty()) Column(Modifier.fillMaxWidth().padding(vertical = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PIcon("bell", Yaru.sub, 46.dp)
                Text(tr("No Notifications", "Bildirim Yok"), color = Yaru.sub, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
            } else notes.forEach { (app, n) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(Yaru.button).clickable { onClose(); state.open(app) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    UbuntuAppPicture(app, 32.dp)
                    Column(Modifier.padding(start = 10.dp).weight(1f)) {
                        Text(app.label, color = Yaru.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(tr("$n new", "$n yeni"), color = Yaru.sub, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Do Not Disturb", "Rahatsız Etmeyin"), color = Yaru.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                GnSwitch(dnd) { dndTile?.run?.invoke(ctx); scope.launch { delay(600); rev++; delay(1200); rev++ } }
                Text(tr("Clear", "Temizle"), color = if (notes.isEmpty()) Yaru.sub else Yaru.text, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 12.dp).clip(RoundedCornerShape(8.dp)).background(Yaru.button).clickable(enabled = notes.isNotEmpty()) { cleared = true }.padding(horizontal = 14.dp, vertical = 8.dp))
            }
        }
    }
    @Composable fun Cal(modifier: Modifier) {
        val now = remember { Calendar.getInstance() }
        val shown = remember(month) { (now.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, month) } }
        Column(modifier) {
            Text(SimpleDateFormat("EEEE", Locale.getDefault()).format(now.time), color = Yaru.sub, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(SimpleDateFormat("MMMM d yyyy", Locale.getDefault()).format(now.time), color = Yaru.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF333333)).padding(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).clip(CircleShape).clickable { month-- }, contentAlignment = Alignment.Center) { PIcon("back", Yaru.text, 16.dp) }
                    Text(SimpleDateFormat(if (shown.get(Calendar.YEAR) == now.get(Calendar.YEAR)) "MMMM" else "MMMM yyyy", Locale.getDefault()).format(shown.time),
                        color = Yaru.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f).clickable { month = 0 })
                    Box(Modifier.size(30.dp).clip(CircleShape).clickable { month++ }, contentAlignment = Alignment.Center) { PIcon("back", Yaru.text, 16.dp, Modifier.rotate(180f)) }
                }
                val first = shown.firstDayOfWeek
                val names = remember(first) {
                    val c = Calendar.getInstance(); (0 until 7).map { i -> c.set(Calendar.DAY_OF_WEEK, (first - 1 + i) % 7 + 1); SimpleDateFormat("EEEEE", Locale.getDefault()).format(c.time) }
                }
                Row(Modifier.fillMaxWidth().padding(top = 6.dp)) { names.forEach { Text(it, color = Yaru.sub, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) } }
                val lead = (shown.get(Calendar.DAY_OF_WEEK) - first + 7) % 7
                val start = (shown.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -lead) }
                repeat(6) { r ->
                    Row(Modifier.fillMaxWidth()) {
                        repeat(7) { c ->
                            val day = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, r * 7 + c) }
                            val inMonth = day.get(Calendar.MONTH) == shown.get(Calendar.MONTH)
                            val today = day.get(Calendar.YEAR) == now.get(Calendar.YEAR) && day.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
                            Box(Modifier.weight(1f).aspectRatio(1.15f).padding(2.dp).clip(CircleShape).background(if (today) Yaru.orange else Color.Transparent), contentAlignment = Alignment.Center) {
                                Text("${day.get(Calendar.DAY_OF_MONTH)}", color = if (today) Color.White else if (inMonth) Yaru.text else Yaru.sub.copy(alpha = .45f),
                                    fontSize = 12.sp, fontWeight = if (today) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        }
    }
    Box(Modifier.padding(horizontal = 6.dp).widthIn(max = if (wide) 720.dp else 400.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Yaru.popover)
        .border(1.dp, Color(0xFF3A3A3A), RoundedCornerShape(26.dp)).padding(16.dp)) {
        if (wide) Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { Notifications(Modifier.weight(1f)); Cal(Modifier.weight(1f)) }
        else Column { Cal(Modifier.fillMaxWidth()); Spacer(Modifier.height(10.dp)); Box(Modifier.fillMaxWidth().height(1.dp).background(Yaru.line)); Notifications(Modifier.fillMaxWidth()) }
    }
}

// ---------------------------------------------------------------- the dock

/** The Ubuntu Dock down the left edge: the favourites, the running windows with their orange dots, the bin, and Show Apps at its foot. */
@Composable
internal fun UbuntuDock(state: LauncherState, topBar: Dp, modifier: Modifier) {
    val ctx = LocalContext.current
    val wins = DesktopWindows.list.toList()
    val topZ = wins.filter { !it.min && LinuxDesk.shows(it, "ubuntu") }.maxOfOrNull { it.z }
    val others = wins.filter { w -> state.dock.none { it.label == w.title } }.distinctBy { it.start }
    @Composable fun Item(running: Int, focused: Boolean, tap: Modifier, content: @Composable () -> Unit) {
        Box(Modifier.padding(vertical = 2.dp).size(width = 58.dp, height = 52.dp)) {
            if (running > 0) Column(Modifier.align(Alignment.CenterStart).padding(start = 2.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(running.coerceAtMost(3)) { Box(Modifier.size(5.dp).clip(CircleShape).background(Yaru.orange)) }
            }
            Box(Modifier.align(Alignment.Center).size(48.dp).clip(RoundedCornerShape(10.dp)).background(if (focused) Color(0x33FFFFFF) else Color.Transparent)
                .then(tap), contentAlignment = Alignment.Center) { content() }
        }
    }
    fun bring(list: List<DWin>) {
        val front = list.firstOrNull { !it.min && it.z == topZ }
        if (front != null) DesktopWindows.minimize(front) else list.maxByOrNull { it.z }?.let { if (it.ws != LinuxDesk.ws) LinuxDesk.ws = it.ws; it.min = false; DesktopWindows.front(it) }
    }
    Column(modifier.width(60.dp)) {
        // the top bar runs over the whole width of the screen: its black reaches over the dock's column
        Box(Modifier.fillMaxWidth().height(topBar).background(Yaru.bar.copy(alpha = if (LauncherPrefs.linuxGlass) .7f else 1f)))
        Column(Modifier.weight(1f).fillMaxWidth().background(Yaru.dock).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                state.dock.forEach { app ->
                    val mine = wins.filter { it.title == app.label }
                    Item(mine.size, mine.any { !it.min && it.z == topZ }, Modifier.appTap(state, app) { if (mine.isEmpty()) state.open(app) else bring(mine) }) { UbuntuAppPicture(app, 40.dp) }
                }
                others.forEach { w ->
                    val mine = wins.filter { it.start == w.start }
                    val app = state.apps.firstOrNull { it.label == w.title } ?: LinuxApps.entries("ubuntu").firstOrNull { it.pkg.removePrefix("pulse:x:") == w.start }
                    Item(mine.size, mine.any { !it.min && it.z == topZ }, Modifier.clickable { bring(mine) }) {
                        if (app != null) UbuntuAppPicture(app, 40.dp)
                        else Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF4A4A4A)), contentAlignment = Alignment.Center) {
                            Text(w.title.take(1).uppercase(), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Box(Modifier.padding(vertical = 4.dp).size(width = 36.dp, height = 1.dp).background(Color(0x55FFFFFF)))
                Item(0, false, Modifier.clickable { openDesktopItem(ctx, "pulse:recycle", "ubuntu") }) { YaruIcon("trash", 40.dp) }
            }
            // Show Apps: the grid of nine dots
            val gridOpen = LauncherSession.startOpen && GnomeShell.grid
            Item(0, gridOpen, Modifier.clickable { if (gridOpen) LauncherSession.startOpen = false else { GnomeShell.grid = true; LauncherSession.startOpen = true } }) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { repeat(3) { Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { repeat(3) { Box(Modifier.size(5.dp).clip(CircleShape).background(Yaru.text)) } } } }
            }
        }
    }
}

/** A desktop icon as Ubuntu's desktop draws it: the Yaru picture, the name in white with a soft shadow under it. */
@Composable
internal fun UbuntuIconCell(app: LaunchApp, iconDp: Int, modifier: Modifier) {
    Column(modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        UbuntuAppPicture(app, iconDp.dp)
        if (LauncherPrefs.labels && LauncherPrefs.lxOn("desk.names", true)) Text(app.label, color = Color.White, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            style = TextStyle(shadow = Shadow(Color.Black, blurRadius = 5f)), modifier = Modifier.padding(top = 4.dp))
    }
}

// ---------------------------------------------------------------- the overview

/**
 * GNOME's overview with the Ubuntu Dock beside it: the search at the top, the workspaces as thumbnails, and either the windows of the workspace in
 * view (Activities) or the app grid in pages with its dots (Show Apps). The top bar and the dock stay where they are.
 */
@Composable
internal fun UbuntuOverview(state: LauncherState, onClose: () -> Unit, modifier: Modifier, topBar: Dp) {
    var q by remember { mutableStateOf("") }
    val dockW = if (LauncherPrefs.dockShown) 60.dp else 0.dp
    val apps = remember(state.apps) { state.apps.filter { !it.pkg.startsWith("pulse:x:win:fun:") } }
    val found = remember(q, apps) { if (q.isBlank()) emptyList() else apps.filter { it.label.contains(q.trim(), true) } }
    val fr = remember { FocusRequester() }
    Box(modifier.fillMaxSize().statusBarsPadding().padding(top = topBar, start = dockW)) {
        Column(Modifier.fillMaxSize().background(Color(0xF0202020)).clickable(remember { MutableInteractionSource() }, null, onClick = onClose).padding(top = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.widthIn(max = 420.dp).fillMaxWidth(.84f).clip(CircleShape).background(Color(0xFF3A3A3A)).padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically) {
                PIcon("search", Yaru.sub, 16.dp)
                Box(Modifier.padding(start = 8.dp).weight(1f)) {
                    if (q.isEmpty()) Text(tr("Type to search", "Aramak için yazın"), color = Yaru.sub, fontSize = 14.sp)
                    BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = Yaru.text, fontSize = 14.sp), cursorBrush = SolidColor(Yaru.orange),
                        modifier = Modifier.fillMaxWidth().focusRequester(fr),
                        keyboardActions = KeyboardActions(onDone = { found.firstOrNull()?.let { state.open(it); onClose() } }), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done))
                }
            }
            Spacer(Modifier.height(12.dp))
            when {
                q.isNotBlank() -> LazyVerticalGrid(GridCells.Adaptive(88.dp), Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp)) {
                    items(found, key = { it.pkg }) { app -> GridApp(state, app, onClose) }
                }
                GnomeShell.grid -> {
                    WorkspaceStrip(small = true, onClose = onClose)
                    AppPages(state, apps, onClose, Modifier.weight(1f).fillMaxWidth())
                }
                else -> {
                    WorkspaceStrip(small = false, onClose = onClose)
                    WindowPicker(state, onClose, Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun GridApp(state: LauncherState, app: LaunchApp, onClose: () -> Unit) {
    Column(Modifier.padding(4.dp).clip(RoundedCornerShape(16.dp)).appTap(state, app) { state.open(app); onClose() }.padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        UbuntuAppPicture(app, 56.dp)
        Text(app.label, color = Yaru.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
    }
}

/** The app grid in pages, swiped sideways, with a dot for each page under it. */
@Composable
private fun AppPages(state: LauncherState, apps: List<LaunchApp>, onClose: () -> Unit, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    BoxWithConstraints(modifier) {
        val cols = if (maxWidth >= 600.dp) 6 else 4
        val rows = ((maxHeight.value - 40f) / 104f).toInt().coerceIn(2, 6)
        val pages = remember(apps, cols, rows) { apps.chunked(cols * rows).ifEmpty { listOf(emptyList()) } }
        val pager = rememberPagerState(pageCount = { pages.size })
        Column(Modifier.fillMaxSize()) {
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { p ->
                Column(Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
                    pages[p].chunked(cols).forEach { row ->
                        Row(Modifier.fillMaxWidth()) {
                            row.forEach { app -> Box(Modifier.weight(1f)) { GridApp(state, app, onClose) } }
                            repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            if (pages.size > 1) Row(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pages.indices.forEach { i ->
                    Box(Modifier.size(9.dp).clip(CircleShape).background(if (i == pager.currentPage) Yaru.text else Yaru.text.copy(alpha = .35f))
                        .clickable { scope.launch { pager.animateScrollToPage(i) } })
                }
            }
        }
    }
}

/** The workspaces side by side: the one in view outlined; a tap goes to it (the window picker shows its windows). */
@Composable
private fun WorkspaceStrip(small: Boolean, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val bmp = remember(LinuxWalls.rev, land) { LinuxWalls.bitmap(ctx, "ubuntu", land, 360) }
    val h = if (small) 64.dp else 110.dp
    Row(Modifier.padding(bottom = 10.dp).height(h), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        (0 until LinuxDesk.count()).forEach { i ->
            val on = i == LinuxDesk.ws
            val wins = DesktopWindows.list.filter { it.ws == i && !it.min }
            Box(Modifier.fillMaxHeight().aspectRatio(if (land) 1.7f else .56f).clip(RoundedCornerShape(8.dp)).background(Color(0xFF3A3A3A))
                .border(if (on) 2.dp else 0.dp, if (on) Color.White else Color.Transparent, RoundedCornerShape(8.dp))
                .clickable { if (on && !small) onClose() else LinuxDesk.go(i) }) {
                if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Column(Modifier.align(Alignment.Center).padding(4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    wins.take(3).forEach { Box(Modifier.size(width = h * .32f, height = h * .16f).clip(RoundedCornerShape(2.dp)).background(Color(0xFF303030)).border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(2.dp))) }
                }
            }
        }
    }
}

/** The windows of the workspace in view, as cards with their title and a close button; a tap brings the window up. */
@Composable
private fun WindowPicker(state: LauncherState, onClose: () -> Unit, modifier: Modifier) {
    val wins = DesktopWindows.list.filter { it.ws == LinuxDesk.ws }.sortedByDescending { it.z }
    if (wins.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) { Text(tr("No open windows", "Açık pencere yok"), color = Yaru.sub, fontSize = 14.sp) }
        return
    }
    LazyVerticalGrid(GridCells.Adaptive(150.dp), modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        items(wins, key = { it.id }) { w ->
            val app = state.apps.firstOrNull { it.label == w.title } ?: LinuxApps.entries("ubuntu").firstOrNull { it.pkg.removePrefix("pulse:x:") == w.start }
            Column(Modifier.clickable { w.min = false; DesktopWindows.front(w); onClose() }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().aspectRatio(1.1f).clip(RoundedCornerShape(12.dp)).background(Yaru.view).border(1.dp, Color(0xFF444444), RoundedCornerShape(12.dp))) {
                    Box(Modifier.fillMaxWidth().height(26.dp).background(Yaru.header))
                    Box(Modifier.align(Alignment.Center)) { if (app != null) UbuntuAppPicture(app, 56.dp) else YaruIcon("folder", 56.dp) }
                    Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp).clip(CircleShape).background(Color(0xFF555555)).clickable { DesktopWindows.close(w) },
                        contentAlignment = Alignment.Center) { PIcon("close", Color.White, 12.dp) }
                }
                Text(w.title, color = Yaru.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

// ---------------------------------------------------------------- boot, sign-in, lock

/** Ubuntu's boot splash: on black, the spinner in the middle and the Ubuntu logo with its name at the foot; a tap skips it. */
@Composable
internal fun UbuntuPlymouth(onDone: () -> Unit) {
    val spin = remember { androidx.compose.animation.core.Animatable(0f) }
    val fade = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        fade.animateTo(1f, androidx.compose.animation.core.tween(400))
        spin.animateTo(3f, androidx.compose.animation.core.tween(2700, easing = androidx.compose.animation.core.LinearEasing))
        fade.animateTo(0f, androidx.compose.animation.core.tween(300))
        onDone()
    }
    Box(Modifier.fillMaxSize().background(Color.Black).clickable(remember { MutableInteractionSource() }, null) { onDone() }) {
        Canvas(Modifier.align(Alignment.Center).size(40.dp)) {
            val r = size.minDimension / 2f; val dot = r * .15f
            val head = ((spin.value % 1f) * 12).toInt()
            for (i in 0 until 12) {
                val a = Math.toRadians(i * 30.0 - 90.0)
                val age = (head - i + 12) % 12
                drawCircle(Color.White.copy(alpha = ((1f - age / 12f).coerceIn(.15f, 1f)) * fade.value), dot,
                    Offset(size.width / 2f + (r - dot) * Math.cos(a).toFloat(), size.height / 2f + (r - dot) * Math.sin(a).toFloat()))
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 64.dp)) { UbuntuWordmark(34.dp, Color.White.copy(alpha = fade.value)) }
    }
}

/**
 * GDM as Ubuntu draws it (the sign-in), and GNOME's lock screen: the lock shows the picture blurred with the big clock and the date, a tap or a swipe
 * up brings the password; the sign-in shows the user list on Yaru's dark background, the Ubuntu logo at the foot.
 */
@Composable
internal fun UbuntuGreeter(onUnlock: () -> Unit) {
    val ctx = LocalContext.current
    val lock = LauncherSession.lockOpen
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val bmp = remember(land, LinuxWalls.rev) { val dm = ctx.resources.displayMetrics; LinuxWalls.bitmap(ctx, "ubuntu", land, maxOf(dm.widthPixels, dm.heightPixels) / 2) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedVisible(Unit) { while (true) { now = System.currentTimeMillis(); delay(10_000) } }
    var ask by remember { mutableStateOf(false) }
    var pass by remember { mutableStateOf("") }
    val fr = remember { FocusRequester() }
    LaunchedEffect(ask) { if (ask) runCatching { delay(150); fr.requestFocus() } }
    val time = SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm" else "h:mm", Locale.getDefault()).format(Date(now))
    Box(Modifier.fillMaxSize().background(Color(0xFF1B1B1B)).pointerInput(ask) {
        if (!ask) awaitEachGesture { awaitFirstDown(); ask = true }
    }) {
        if (lock || ask) {
            if (bmp != null) Image(bmp, null, Modifier.fillMaxSize().blur(if (ask || !lock) 40.dp else 0.dp), contentScale = ContentScale.Crop)
            else Box(Modifier.fillMaxSize().background(distro("ubuntu").fallback))
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (ask) .45f else .2f)))
        } else Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF2C1A28), Color(0xFF1A1016), Color(0xFF141014)))))
        // the top bar of the lock and sign-in screens: the clock in the middle, the status at the right
        Row(Modifier.fillMaxWidth().statusBarsPadding().height(32.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            Text(SimpleDateFormat("MMM d  ", Locale.getDefault()).format(Date(now)) + SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm" else "h:mm a", Locale.getDefault()).format(Date(now)),
                color = Yaru.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                PIcon("wifi", Yaru.text, 15.dp); Spacer(Modifier.width(7.dp)); PIcon("volume", Yaru.text, 15.dp); Spacer(Modifier.width(7.dp)); PIcon("battery", Yaru.text, 15.dp)
                Spacer(Modifier.width(7.dp))
                PowerClick(onDone = {}, modifier = Modifier.size(24.dp)) { PIcon("power", Yaru.text, 14.dp) }
            }
        }
        if (lock && !ask) {
            Column(Modifier.align(Alignment.TopCenter).padding(top = 150.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(time, color = Color.White, fontSize = 88.sp, fontWeight = FontWeight.Light, style = TextStyle(shadow = Shadow(Color(0x66000000), blurRadius = 12f)))
                Text(SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(now)), color = Color.White, fontSize = 22.sp, style = TextStyle(shadow = Shadow(Color(0x66000000), blurRadius = 8f)))
            }
            Text(tr("Swipe up to unlock", "Kilidi açmak için yukarı kaydırın"), color = Color.White.copy(alpha = .85f), fontSize = 15.sp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 70.dp))
        } else {
            Column(Modifier.align(Alignment.Center).padding(horizontal = 24.dp).widthIn(max = 340.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(96.dp).clip(CircleShape).background(Color(0xFF5E5E5E)).clickable { ask = true }, contentAlignment = Alignment.Center) { PIcon("users", Color(0xFFDADADA), 56.dp) }
                Text(System.getProperty("user.name")?.takeIf { it.isNotBlank() && it != "root" } ?: tr("User", "Kullanıcı"), color = Yaru.text, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 14.dp, bottom = 16.dp))
                if (ask) Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).clip(CircleShape).background(Color(0x33FFFFFF)).border(1.dp, if (pass.isEmpty()) Color(0x33FFFFFF) else Yaru.orange, CircleShape).padding(horizontal = 16.dp, vertical = 11.dp)) {
                        if (pass.isEmpty()) Text(tr("Password", "Parola"), color = Color(0xB3FFFFFF), fontSize = 14.sp)
                        BasicTextField(pass, { pass = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 14.sp), cursorBrush = SolidColor(Color.White),
                            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth().focusRequester(fr),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { onUnlock() }))
                    }
                    Box(Modifier.padding(start = 10.dp).size(42.dp).clip(CircleShape).background(if (pass.isEmpty()) Color(0x33FFFFFF) else Yaru.orange).clickable { onUnlock() },
                        contentAlignment = Alignment.Center) { PIcon("back", Color.White, 18.dp, Modifier.rotate(180f)) }
                }
                if (!lock && !ask) Text(tr("Not listed?", "Listede yok mu?"), color = Yaru.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 18.dp).clickable { ask = true })
                if (ask) Text(tr("Cancel", "Vazgeç"), color = Yaru.sub, fontSize = 13.sp,
                    modifier = Modifier.padding(top = 18.dp).clip(RoundedCornerShape(8.dp)).clickable { ask = false; pass = "" }.padding(horizontal = 12.dp, vertical = 6.dp))
            }
            if (!lock) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp)) { UbuntuWordmark(30.dp) }
        }
    }
}
