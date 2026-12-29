package com.umutk.pulse.extras.launcher

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The four Linux desktops of the launcher. */
val LINUX_LOOKS = setOf("kali", "debian", "ubuntu", "linuxmint")

/** How each Linux desktop is drawn: where its panel sits, its colours, and which menu it opens. */
internal enum class Distro(val id: String, val en: String, private val bg0: Color, private val panel0: Color, private val accent0: Color, private val text0: Color, private val sub0: Color, val top: Boolean, val gnome: Boolean, val fallback: Brush) {
    // Kali (KDE Plasma): the panel at the foot, dark navy, Kali's blue; the Kickoff menu with its numbered tool groups and its tabs
    KALI("kali", "Kali Linux", Color(0xFF0E1117), Color(0xF21B2230), Color(0xFF367BF0), Color(0xFFE6E8EE), Color(0xFF8A93A6), false, false,
        Brush.radialGradient(listOf(Color(0xFF1B2433), Color(0xFF0B0D12)))),
    // Debian: GNOME 48 by default (DebianGnome.kt), libadwaita's dark greys and GNOME blue for its menus, terminal and windows; Xfce as a choice
    DEBIAN("debian", "Debian", Color(0xFF242428), Color(0xF22E2E32), Color(0xFF3584E4), Color(0xFFFFFFFF), Color(0xFFB0B0B6), false, false,
        Brush.radialGradient(listOf(Color(0xFF5A1028), Color(0xFF2A2A2A), Color(0xFF161616)))),
    // Ubuntu (GNOME with the Ubuntu dock): the top bar, the dock down the left edge with Show Apps at its foot; aubergine and orange, Yaru-like
    UBUNTU("ubuntu", "Ubuntu", Color(0xFF2C001E), Color(0xFF000000), Color(0xFFE95420), Color(0xFFF7F7F7), Color(0xFFB7A6B2), true, true,
        Brush.linearGradient(listOf(Color(0xFF2C001E), Color(0xFF77216F), Color(0xFFE95420)))),
    // Linux Mint (Cinnamon): the panel at the foot with the menu, the pinned apps, the tray and the clock; graphite and mint green, Mint-Y-like
    MINT("linuxmint", "Linux Mint", Color(0xFF2B2B2B), Color(0xF2303030), Color(0xFF35A854), Color(0xFFEDEDED), Color(0xFFA8A8A8), false, false,
        Brush.verticalGradient(listOf(Color(0xFF3B4A3F), Color(0xFF1F2621))));

    /** Kali on Plasma has a colour scheme of its own (KaliDark). */
    private val kde get() = id == "kali" && LauncherPrefs.lxStr("kaliDesk", "xfce") == "kde"
    /** Kali on Xfce wears the theme picked in Appearance: one of nine colours, dark or light. */
    private val e17 get() = id == "kali" && LauncherPrefs.lxStr("kaliDesk", "xfce") == "e17"
    private val xf get() = id == "kali" && !kde && !e17
    private val mix get() = LinuxMix.of(id)
    val bg get() = mix?.down(.35f) ?: if (kde) Plasma.well else if (xf && KaliConf.light()) Color.White else bg0
    val panel get() = mix?.let { if (gnome) Color.Black else it.base } ?: if (kde) Plasma.bg else if (e17) E17.skin().down else if (xf) KaliConf.title else panel0
    val accent get() = mix?.let { LinuxMix.accent(it) } ?: if (kde) Plasma.hi else if (e17) E17.skin().glow else if (xf) KaliConf.accent else accent0
    val text get() = if (mix != null) Color(0xFFF2F2F2) else if (kde) Color.White else if (xf && KaliConf.light()) Color(0xFF454850) else text0
    val sub get() = mix?.up(.55f) ?: if (xf && KaliConf.light()) Color(0xFF7A7F87) else sub0
}

internal fun distro(id: String) = Distro.values().first { it.id == id }

/**
 * The real wallpapers of the distributions (see extras/linux/CREDITS.md): not inside the APK, they are fetched once from Pulse's repository
 * the first time the look shows, a tall one for the upright phone and a wide one for the turned phone. A look without a bundled picture
 * (its licence could not be checked) draws its own gradient in the distribution's colours.
 */
object LinuxWalls {
    private const val BASE = "https://raw.githubusercontent.com/xUmutKx/Pulse/main/extras/linux/"
    /** The looks that have pictures in extras/linux. */
    private val HAS = setOf("kali", "linuxmint", "debian", "ubuntu")
    var rev by mutableIntStateOf(0)
    /** Each look has this many pictures: its own (0) and the distribution's official ones (1..4), each tall and wide. */
    const val COUNT = 10
    /** Kali has ten (its dragons first, the blue blocks last), the others five. */
    fun count(id: String) = if (id == "kali") 10 else 5
    private fun name(id: String) = if (id == "linuxmint") "mint" else id
    fun file(c: Context, id: String, land: Boolean, i: Int = LauncherPrefs.wallIndex(id).coerceIn(0, count(id) - 1)) =
        // linuxwalls3: the upright pictures were redone (no blur, the logo and text whole), so they are fetched again
        java.io.File(com.umutk.pulse.BigFiles.dir(c, "linuxwalls3"), name(id) + (if (i > 0) "_$i" else "") + (if (land) "_land" else "") + ".webp")
    fun has(id: String) = id in HAS

    /** Fetches the look's two pictures (of picture [i]) when they are not there yet (quietly; the gradient shows meanwhile). */
    suspend fun ensure(c: Context, id: String, i: Int = LauncherPrefs.wallIndex(id).coerceIn(0, count(id) - 1), wide: Boolean = true) {
        if (id !in HAS) return
        withContext(Dispatchers.IO) {
            java.io.File(c.filesDir, "linuxwalls2").takeIf { it.exists() }?.deleteRecursively()   // the older pictures
            var got = false
            for (land in if (wide) listOf(false, true) else listOf(false)) {
                val f = file(c, id, land, i)
                if (f.isFile && f.length() > 0) continue
                runCatching {
                    f.parentFile?.mkdirs()
                    val tmp = java.io.File(f.path + ".part")
                    val conn = java.net.URL(BASE + f.name).openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 15000; conn.readTimeout = 30000
                    conn.inputStream.use { inp -> tmp.outputStream().use { inp.copyTo(it) } }
                    if (conn.responseCode == 200 && tmp.length() > 1000) { tmp.renameTo(f); got = true } else tmp.delete()
                }
            }
            if (got) withContext(Dispatchers.Main) { rev++ }
        }
    }

    fun bitmap(c: Context, id: String, land: Boolean, maxSide: Int, i: Int = LauncherPrefs.wallIndex(id).coerceIn(0, count(id) - 1)): ImageBitmap? = runCatching {
        // a mix paints its own; the small pictures of the picker stay the distribution's
        if (maxSide > 300) LinuxMix.wall(c, id, land, maxSide)?.let { return it }
        val f = file(c, id, land, i).takeIf { it.isFile } ?: file(c, id, !land, i).takeIf { it.isFile } ?: return null
        val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, b)
        var step = 1
        while (b.outWidth / (step * 2) >= maxSide && b.outHeight / (step * 2) >= maxSide) step *= 2
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = step })?.asImageBitmap()
    }.getOrNull()
}

/** The background of a Linux look: the person's own picture when they chose one, else the distribution's wallpaper, else its gradient. */
@Composable
private fun LinuxBackground(d: Distro, modifier: Modifier, content: @Composable () -> Unit) {
    if (SpaceKit.wall()) { Box(modifier.fillMaxSize().background(Color(0xFF02040A))) { SpaceBackground(d.id)
        if (LauncherPrefs.wallDim > 0) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = LauncherPrefs.wallDim / 100f))); DeskWeatherLayer(d.id); content() }; return }
    if (LauncherPrefs.wallFile.isNotEmpty() || LauncherPrefs.wallFileLand.isNotEmpty()) { LauncherWallpaper(d.id, d.fallback, modifier) { DeskWeatherLayer(d.id); content() }; return }
    if (E17.on(d.id) && E17.dragon()) { Box(modifier.fillMaxSize()) { E17Wall()
        if (LauncherPrefs.wallDim > 0) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = LauncherPrefs.wallDim / 100f))); DeskWeatherLayer(d.id); content() }; return }
    val ctx = LocalContext.current
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val wi = LauncherPrefs.wallIndex(d.id)
    LaunchedEffect(d.id, wi) { LinuxWalls.ensure(ctx, d.id) }
    val bmp = remember(d.id, land, LinuxWalls.rev, wi) {
        val dm = ctx.resources.displayMetrics
        LinuxWalls.bitmap(ctx, d.id, land, maxOf(dm.widthPixels, dm.heightPixels))
    }
    Box(modifier.fillMaxSize().background(d.bg)) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Box(Modifier.fillMaxSize().background(d.fallback))
        if (LauncherPrefs.wallDim > 0) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = LauncherPrefs.wallDim / 100f)))
        DeskWeatherLayer(d.id)
        content()
    }
}

/** The clock of a panel, in the distribution's format (GNOME: "Dec 16  22:31" in the middle; Xfce and Cinnamon: the time). */
@Composable
private fun PanelClock(color: Color, gnome: Boolean, modifier: Modifier = Modifier, xfce: Boolean = false) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedVisible(Unit) { while (true) { delay(15_000L); now = System.currentTimeMillis() } }
    val t = SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm" else "h:mm a", Locale.getDefault()).format(Date(now))
    val s = if (gnome) SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(now)) + "  " + t else if (xfce) SimpleDateFormat("EEE. d MMMM", Locale.getDefault()).format(Date(now)) + " - " + t else t
    Text(s, color = color, fontSize = 13.sp, fontWeight = if (gnome) FontWeight.SemiBold else null, maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(50)).clickable { LauncherSession.clockOpen = !LauncherSession.clockOpen }.padding(horizontal = 8.dp, vertical = 3.dp))
}

/** The tray: network, sound and battery, and the power button (a tap shows the ways out). */
@Composable
private fun Tray(d: Distro) {
    var sys by remember { mutableStateOf(false) }
    Box {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.clip(RoundedCornerShape(50)).background(if (sys) Color(0x33FFFFFF) else Color.Transparent)
                .clickable { if (d == Distro.UBUNTU) sys = !sys else LauncherSession.quickOpen = !LauncherSession.quickOpen }.padding(horizontal = 6.dp, vertical = 2.dp)) {
            PIcon("volume", d.text, 15.dp); PIcon("wifi", d.text, 15.dp); PIcon("battery", d.text, 16.dp)
            if (d == Distro.UBUNTU) PIcon("down", d.text, 12.dp)
        }
        if (sys) androidx.compose.ui.window.Popup(alignment = Alignment.TopEnd, offset = androidx.compose.ui.unit.IntOffset(0, 90), onDismissRequest = { sys = false },
            properties = androidx.compose.ui.window.PopupProperties(focusable = true)) { GnomeSystemMenu(d) { sys = false } }
    }
    if (d != Distro.UBUNTU) PowerClick(onDone = {}, modifier = Modifier.padding(start = 2.dp).size(26.dp)) { PIcon("power", d.text, 15.dp) }
    Spacer(Modifier.width(2.dp))
}

/** GNOME's system menu (Ubuntu 20.04): the sound and brightness sliders, Wi-Fi, Bluetooth and the battery, then Settings, Lock and Power Off. */
@Composable
private fun GnomeSystemMenu(d: Distro, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager }
    val maxVol = remember { am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableStateOf(am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) / maxVol.toFloat()) }
    var bri by remember { mutableStateOf(runCatching { android.provider.Settings.System.getInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS) / 255f }.getOrDefault(.5f)) }
    val bat = remember { (ctx.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) }
    val menuBg = Color(0xFF2D2D2D); val line = Color(0xFF3D3D3D)
    @Composable fun Slider(icon: String, v: Float, set: (Float) -> Unit) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon(icon, d.text, 16.dp)
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.padding(start = 12.dp).weight(1f).height(22.dp)
                .androidx_pointer { x, w -> set((x / w).coerceIn(0f, 1f)) }) {
                Box(Modifier.align(Alignment.CenterStart).fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF555555)))
                Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(v).height(4.dp).clip(RoundedCornerShape(2.dp)).background(d.accent))
                Box(Modifier.align(Alignment.CenterStart).padding(start = (maxWidth - 18.dp) * v).size(18.dp).clip(CircleShape).background(Color(0xFFEEEEEE)))
            }
        }
    }
    @Composable fun Item(icon: String?, label: String, more: Boolean = false, onClick: () -> Unit) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) PIcon(icon, d.text, 16.dp) else Spacer(Modifier.width(16.dp))
            Text(label, color = d.text, fontSize = 14.sp, modifier = Modifier.padding(start = 12.dp).weight(1f))
            if (more) PIcon("chevron", d.text, 12.dp)
        }
    }
    @Composable fun Sep() { Box(Modifier.padding(horizontal = 40.dp, vertical = 4.dp).fillMaxWidth().height(1.dp).background(line)) }
    Column(Modifier.width(270.dp).clip(RoundedCornerShape(10.dp)).background(menuBg).border(1.dp, Color(0xFF1A1A1A), RoundedCornerShape(10.dp)).padding(vertical = 8.dp)) {
        Slider("volume", vol) { vol = it; runCatching { am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (it * maxVol).toInt(), 0) } }
        Slider("light", bri) { bri = it; runCatching { if (android.provider.Settings.System.canWrite(ctx)) android.provider.Settings.System.putInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, (it * 255).toInt().coerceIn(1, 255)) } }
        Sep()
        Item("wifi", "Wi-Fi", true) { onClose(); runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_WIFI_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
        Item("tool_buds", "Bluetooth", true) { onClose(); runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
        Item("battery", if (bat >= 100) tr("Fully Charged", "Tam dolu") else "$bat %", true) { onClose(); runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_POWER_USAGE_SUMMARY).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
        Sep()
        Item("settings", tr("Settings", "Ayarlar")) { onClose(); openLauncherSettings(ctx) }
        Item("lock", tr("Lock", "Kilitle")) { onClose(); LauncherSession.lockOpen = true }
        PowerClick(onDone = onClose, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("power", d.text, 16.dp)
                Text(tr("Power Off / Log Out", "Kapat / Oturumu kapat"), color = d.text, fontSize = 14.sp, modifier = Modifier.padding(start = 12.dp).weight(1f))
                PIcon("down", d.text, 12.dp)
            }
        }
    }
}

/** A drag or tap on a slider track: x and the width, in pixels. */
private fun Modifier.androidx_pointer(onX: (Float, Float) -> Unit): Modifier = this.then(Modifier.pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(); onX(down.position.x, size.width.toFloat())
        do { val e = awaitPointerEvent(); e.changes.forEach { onX(it.position.x, size.width.toFloat()); it.consume() } } while (e.changes.any { it.pressed })
    }
})

/** An app as a small icon of a panel or a dock, with the distribution's dot under the running one. */
@Composable
private fun PanelApp(state: LauncherState, app: LaunchApp, d: Distro, size: Dp) {
    Box(Modifier.size(size + 10.dp).clip(RoundedCornerShape(6.dp)).appTap(state, app) { state.open(app) }, contentAlignment = Alignment.Center) {
        LaunchAppPicture(app, size, d.accent.copy(alpha = .85f), Color.White)
    }
}

class LinuxLauncherLook(override val id: String) : LauncherLook {
    private val d = distro(id)
    override val nameEn = d.en
    override val nameTr = d.en
    /** Kali on Xfce has its panel at the top, as GNOME does; on Plasma at the foot. */
    /** The Xfce desktop (Kali's default, Debian's, Xubuntu, Mint Xfce): the top panel, the Whisker menu, the dock. */
    private val xfce get() = lxXfce(d)
    /** Debian on GNOME (its default): GNOME's black top bar and overview, see DebianGnome.kt. */
    private val gnomeDeb get() = d == Distro.DEBIAN && debGnome()
    private val kde get() = Plasma.on(id)
    private val top get() = d.top || (xfce && (d != Distro.KALI || KaliConf.panelTop())) || gnomeDeb || (kde && Plasma.atTop()) || (e17 && E17.top())
    private val e17 get() = E17.on(id)
    private val kaliX get() = xfce && d == Distro.KALI
    override val taskbarHeight: Dp get() = if (kde) Plasma.height() else if (e17) E17.height() else SpaceKit.barHeight(id, if (kaliX) KaliConf.panelSize() else if (xfce) 30.dp else if (d.top || gnomeDeb) 32.dp else 44.dp)
    override val taskbarTop get() = top
    override val navFill: Color? get() = if (e17) (if (top) null else E17.skin().low.copy(alpha = 1f - E17.clear())) else if (kde) (if (top || Plasma.floating()) null else if (SpaceKit.bar(id)) SpaceKit.theme().deep else Plasma.bg.copy(alpha = Plasma.solid())) else if (top) null else if (SpaceKit.bar(id)) SpaceKit.theme().deep else d.panel.copy(alpha = 1f)
    override val ownSearch = true

    @Composable
    override fun Background(modifier: Modifier, content: @Composable () -> Unit) = LinuxBackground(d, modifier, content)

    @Composable
    override fun Taskbar(state: LauncherState, modifier: Modifier) {
        val edge = LocalLauncherEdge.current
        val wide = LocalConfiguration.current.screenWidthDp >= 600
        val space = SpaceKit.bar(id)
        if (gnomeDeb) { if (space) Box(modifier.spaceGlass(true)) { DebianTopBar(Modifier.fillMaxSize(), edge, clear = true) } else DebianTopBar(modifier, edge); return }
        if (kde) { PlasmaPanel(state, d, modifier, edge); return }
        if (e17) { E17Shelf(state, d, modifier, edge); return }
        // solid grey by default; the see-through setting lets the wallpaper show through the panel
        Row((if (space) modifier.spaceGlass(top) else modifier.background(d.panel.copy(alpha = if (kaliX && KaliConf.panelAlpha() < 1f) KaliConf.panelAlpha() else if (LauncherPrefs.linuxGlass) .7f else 1f))).padding(horizontal = maxOf(6.dp, edge)), verticalAlignment = Alignment.CenterVertically) {
            when {
                xfce -> {
                    // the panel's row size grows everything on it, as in Xfce
                    val den = androidx.compose.ui.platform.LocalDensity.current
                    val k = if (kaliX && !space) KaliConf.panelScale() else 1f
                    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(den.density * k, den.fontScale)) {
                        KaliXfcePanel(state, d, wide)
                        KaliXfceTray(d, wide)
                    }
                }
                d == Distro.DEBIAN -> {
                    // Xfce's panel: the app finder, the workspaces, the window list, the tray and the long date
                    Box(Modifier.size(30.dp).clip(RoundedCornerShape(4.dp)).background(if (LauncherSession.startOpen) Color(0x33FFFFFF) else Color.Transparent)
                        .clickable { LauncherSession.startOpen = !LauncherSession.startOpen }, contentAlignment = Alignment.Center) { PIcon("search", d.text, 17.dp) }
                    Row(Modifier.fillMaxHeight().wheelWorkspaces()) {
                        (0 until LinuxDesk.count()).forEach { i ->
                            val on = i == LinuxDesk.ws
                            Text("${i + 1}", color = if (on) d.text else d.sub, fontSize = 12.sp, modifier = Modifier.fillMaxHeight().background(if (on) Color(0xFF3A4352) else Color.Transparent)
                                .clickable { LinuxDesk.go(i) }.padding(horizontal = 9.dp).wrapContentHeight())
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    state.dock.take(3).forEach { app ->
                        Row(Modifier.fillMaxHeight().widthIn(max = if (wide) 150.dp else 34.dp).appTap(state, app) { state.open(app) }.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            LaunchAppPicture(app, 16.dp, d.accent, Color.White)
                            if (wide) Text(app.label, color = d.text, fontSize = 12.sp, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 5.dp))
                        }
                    }
                    LinuxWindowList(d, wide)
                    Spacer(Modifier.weight(1f))
                    if (space) SpaceDials(d, wide, taskbarHeight)
                    Tray(d)
                    PanelClock(d.text, false, xfce = wide)
                }
                // GNOME's top bar as Ubuntu draws it (UbuntuGnome.kt)
                d == Distro.UBUNTU -> UbuntuTopBar(state)
                // Cinnamon (Linux Mint): see MintCinnamon.kt
                else -> MintPanel(state, d, wide)
            }
        }
    }

    /** Ubuntu's dock down the left edge: the favourite apps with the orange dot, Show Apps at its foot. The other looks draw none. */
    @Composable
    override fun SideDock(state: LauncherState, modifier: Modifier) {
        if (d != Distro.UBUNTU || xfce || !LauncherPrefs.dockShown) return
        UbuntuDock(state, taskbarHeight, modifier)
    }

    @Composable
    override fun StartMenu(state: LauncherState, onClose: () -> Unit, modifier: Modifier) {
        if (xfce) { KaliWhiskerMenu(state, onClose, modifier, if (top) taskbarHeight else 0.dp, d, if (top) 0.dp else taskbarHeight); return }
        if (gnomeDeb) { DebianOverview(state, onClose, modifier); return }
        if (e17) { E17Menu(state, d, onClose, modifier); return }
        when (d) {
            Distro.UBUNTU -> UbuntuOverview(state, onClose, modifier, if (LauncherPrefs.dockShown) taskbarHeight else 0.dp)
            Distro.KALI -> PlasmaMenu(state, d, onClose, modifier)
            Distro.DEBIAN -> XfceFinder(state, onClose, modifier)
            Distro.MINT -> MintMenu(state, onClose, modifier, taskbarHeight)
        }
    }

    /** GNOME's app grid (Debian and Ubuntu): the search at the top, the apps in pages of a grid, the dash of favourites at the foot (Debian). */
    @Composable
    private fun GnomeOverview(state: LauncherState, onClose: () -> Unit, modifier: Modifier) {
        var q by remember { mutableStateOf("") }
        val list = remember(q, state.apps) { state.apps.filter { !it.pkg.startsWith("pulse:x:win:fun:") && it.label.contains(q.trim(), true) } }
        Column(modifier.fillMaxSize().background(Color(0xF01A1A1A)).statusBarsPadding().navigationBarsPadding().padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            SearchPill(q, { q = it }, tr("Type to search", "Aramak için yazın"), Modifier.widthIn(max = 420.dp).fillMaxWidth(.82f), Color(0xFF3A3A3A), d)
            LazyVerticalGrid(GridCells.Adaptive(86.dp), Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp)) {
                items(list, key = { it.pkg }) { app ->
                    Column(Modifier.padding(4.dp).clip(RoundedCornerShape(12.dp)).appTap(state, app) { state.open(app); onClose() }.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        LaunchAppPicture(app, 52.dp, d.accent, Color.White)
                        Text(app.label, color = d.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
            if (d == Distro.DEBIAN && state.dock.isNotEmpty()) Row(Modifier.padding(bottom = 10.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xCC2E2E2E)).padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                state.dock.forEach { app ->
                    Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).appTap(state, app) { state.open(app); onClose() }, contentAlignment = Alignment.Center) { LaunchAppPicture(app, 42.dp, d.accent, Color.White) }
                }
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClose), contentAlignment = Alignment.Center) { PIcon("close", d.text, 20.dp) }
            }
        }
    }

    /**
     * The panel menu (Kali's Whisker menu, Mint's Cinnamon menu): favourites and the app groups on one side, the apps on the other, the search,
     * and Settings, Lock and the power button. Kali's search is a shell prompt, like its terminal.
     */
    @Composable
    private fun PanelMenu(state: LauncherState, onClose: () -> Unit, modifier: Modifier) {
        val ctx = LocalContext.current
        var q by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf(if (state.dock.isNotEmpty()) "fav" else "all") }
        val groups = remember(state.apps) { groupedApps(state.apps) }
        val shown = remember(q, cat, state.apps, groups) {
            when {
                q.isNotBlank() -> state.apps.filter { !it.pkg.startsWith("pulse:x:win:fun:") && it.label.contains(q.trim(), true) }
                cat == "fav" -> state.dock
                cat == "all" -> state.apps.filter { !it.pkg.startsWith("pulse:x:win:fun:") }
                else -> groups.firstOrNull { it.first.name == cat }?.second.orEmpty()
            }
        }
        val kali = d == Distro.KALI
        val mono = if (kali) com.umutk.pulse.features.TermMono else FontFamily.Default
        val menuBg = if (kali) Color(0xF5141820) else Color(0xF5353535)
        Box(modifier.fillMaxSize().background(Color(0x55000000)).clickable(onClick = onClose).statusBarsPadding().navigationBarsPadding()
            .padding(top = if (top) taskbarHeight else 0.dp, bottom = if (top) 0.dp else taskbarHeight), contentAlignment = if (top) Alignment.TopStart else Alignment.BottomStart) {
            Column(Modifier.padding(4.dp).widthIn(max = 460.dp).fillMaxWidth(.96f).fillMaxHeight(.82f).clip(RoundedCornerShape(if (kali) 4.dp else 6.dp))
                .background(menuBg).border(1.dp, if (kali) d.accent.copy(alpha = .5f) else Color(0xFF4A4A4A), RoundedCornerShape(if (kali) 4.dp else 6.dp)).clickable(enabled = false) {}.padding(8.dp)) {
                // the head: the user, and Settings / Lock / power (Kali's Whisker menu; Cinnamon has these in its left column)
                if (kali) Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(d.accent.copy(alpha = .3f)), contentAlignment = Alignment.Center) { if (LinuxUser.photo(ctx) != null) LinuxUser.Avatar(30.dp) else PIcon("person", d.text, 18.dp) }
                    Text(LinuxUser.name(if (kali) "kali" else ""), color = d.text, fontSize = 14.sp, fontFamily = mono, modifier = Modifier.padding(start = 8.dp).weight(1f))
                    Box(Modifier.size(32.dp).clip(CircleShape).clickable { onClose(); openLauncherSettings(ctx) }, contentAlignment = Alignment.Center) { PIcon("settings", d.text, 18.dp) }
                    Box(Modifier.size(32.dp).clip(CircleShape).clickable { onClose(); LauncherSession.lockOpen = true }, contentAlignment = Alignment.Center) { PIcon("lock", d.text, 18.dp) }
                    Box(Modifier.size(32.dp).clip(CircleShape).clickable { onClose(); LinuxLogout.open = true }, contentAlignment = Alignment.Center) { PIcon("power", d.text, 18.dp) }
                }
                Spacer(Modifier.height(6.dp))
                if (kali) {
                    // the search as Kali's two-line zsh prompt
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).background(Color(0xFF0B0D12)).border(1.dp, d.accent.copy(alpha = .4f), RoundedCornerShape(3.dp)).padding(horizontal = 8.dp, vertical = 5.dp)) {
                        Row {
                            Text("┌──(", color = d.accent, fontFamily = mono, fontSize = 12.sp)
                            Text("kali㉿pulse", color = Color(0xFF5FB3FF), fontFamily = mono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(")-[", color = d.accent, fontFamily = mono, fontSize = 12.sp); Text("~", color = d.text, fontFamily = mono, fontSize = 12.sp, fontWeight = FontWeight.Bold); Text("]", color = d.accent, fontFamily = mono, fontSize = 12.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("└─", color = d.accent, fontFamily = mono, fontSize = 12.sp); Text("$ ", color = Color(0xFF5FB3FF), fontFamily = mono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = d.text, fontFamily = mono, fontSize = 13.sp), cursorBrush = SolidColor(d.accent), modifier = Modifier.weight(1f),
                                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { shown.firstOrNull()?.let { state.open(it); onClose() } }),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done, autoCorrect = false))
                        }
                    }
                } else SearchPill(q, { q = it }, tr("Search", "Ara"), Modifier.fillMaxWidth(), Color(0xFF262626), d)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.weight(1f)) {
                    // Mint keeps the groups on the left of the apps, Kali's Whisker menu on the right
                    @Composable fun Cats() {
                        LazyColumn(Modifier.width(128.dp).fillMaxHeight()) {
                            val rows = listOf("fav" to tr("Favorites", "Sık kullanılanlar"), "all" to tr("All applications", "Tüm uygulamalar")) + groups.map { it.first.name to tr(it.first.en, it.first.tr) }
                            items(rows) { (k, label) ->
                                val sel = k == cat && q.isBlank()
                                Text(label, color = if (sel) Color.White else d.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(if (sel) (if (kali) d.accent.copy(alpha = .85f) else Color(0xFF4A4A4A)) else Color.Transparent)
                                        .clickable { cat = k; q = "" }.padding(horizontal = 8.dp, vertical = 9.dp))
                            }
                        }
                    }
                    if (!kali) {
                        // Cinnamon's favourites down the left side, Lock, Log out and Quit at their foot
                        Column(Modifier.width(48.dp).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(Color(0xFF2A2A2A)).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            state.dock.take(6).forEach { app ->
                                Box(Modifier.padding(vertical = 3.dp).size(38.dp).clip(RoundedCornerShape(6.dp)).appTap(state, app) { state.open(app); onClose() }, contentAlignment = Alignment.Center) { LaunchAppPicture(app, 28.dp, d.accent, Color.White) }
                            }
                            Spacer(Modifier.weight(1f))
                            Box(Modifier.size(38.dp).clip(RoundedCornerShape(6.dp)).clickable { onClose(); LauncherSession.lockOpen = true }, contentAlignment = Alignment.Center) { PIcon("lock", d.text, 20.dp) }
                            Box(Modifier.size(38.dp).clip(RoundedCornerShape(6.dp)).clickable { onClose() }, contentAlignment = Alignment.Center) { PIcon("signout", d.text, 20.dp) }
                            PowerClick(onDone = onClose, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFD9352B))) { PIcon("power", Color.White, 20.dp) }
                        }
                        Spacer(Modifier.width(6.dp)); Cats(); Spacer(Modifier.width(6.dp))
                    }
                    LazyColumn(Modifier.weight(1f).fillMaxHeight()) {
                        items(shown, key = { it.pkg }) { app ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).appTap(state, app) { state.open(app); onClose() }.padding(horizontal = 6.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                LaunchAppPicture(app, 26.dp, d.accent, Color.White)
                                Text(app.label, color = d.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp))
                            }
                        }
                    }
                    if (kali) { Spacer(Modifier.width(6.dp)); Cats() }
                }
            }
        }
    }

    /** Xfce's app finder (the Debian look): a dark rounded box in the middle, the words typed big, the apps with a line under each name and Alt+1 … Alt+9. */
    @Composable
    private fun XfceFinder(state: LauncherState, onClose: () -> Unit, modifier: Modifier) {
        val ctx = LocalContext.current
        var q by remember { mutableStateOf("") }
        val list = remember(q, state.apps) { (if (q.isBlank()) state.dock + state.apps.filter { it !in state.dock } else state.apps.filter { it.label.contains(q.trim(), true) }).filter { !it.pkg.startsWith("pulse:x:win:fun:") }.take(40) }
        val fr = remember { androidx.compose.ui.focus.FocusRequester() }
        LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
        Box(modifier.fillMaxSize().background(Color(0x44000000)).clickable(onClick = onClose).statusBarsPadding().navigationBarsPadding().padding(bottom = taskbarHeight), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 440.dp).fillMaxWidth(.92f).fillMaxHeight(.7f).clip(RoundedCornerShape(10.dp)).background(Color(0xF0262C38)).border(1.dp, Color(0xFF3A4352), RoundedCornerShape(10.dp)).clickable(enabled = false) {}.padding(vertical = 10.dp)) {
                Row(Modifier.padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        if (q.isEmpty()) Text(tr("Type to search", "Aramak için yaz"), color = d.sub, fontSize = 24.sp)
                        BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = d.text, fontSize = 24.sp), cursorBrush = SolidColor(d.accent), modifier = Modifier.fillMaxWidth().focusRequester(fr),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { list.firstOrNull()?.let { state.open(it); onClose() } }),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done))
                    }
                    PIcon("settings", d.sub, 16.dp, Modifier.clickable { onClose(); openLauncherSettings(ctx) })
                }
                LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp)) {
                    items(list.size) { i ->
                        val app = list[i]
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(if (i == 0) Color(0xFF353D4C) else Color.Transparent).appTap(state, app) { state.open(app); onClose() }
                            .padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            LaunchAppPicture(app, 30.dp, d.accent, Color.White)
                            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                                val k = q.trim(); val at = if (k.isEmpty()) -1 else app.label.indexOf(k, ignoreCase = true)
                                Text(if (at < 0) androidx.compose.ui.text.AnnotatedString(app.label) else androidx.compose.ui.text.buildAnnotatedString {
                                    append(app.label.substring(0, at))
                                    pushStyle(androidx.compose.ui.text.SpanStyle(color = Color(0xFFFF7A7A))); append(app.label.substring(at, at + k.length)); pop()
                                    append(app.label.substring(at + k.length))
                                }, color = d.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(tr(startGroup(app).en, startGroup(app).tr), color = d.sub, fontSize = 10.sp, maxLines = 1)
                            }
                            if (i < 9) Text("Alt+${i + 1}", color = d.sub, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    /** An app on the desktop: its icon and its name in white with a soft shadow, as the Linux desktops draw them. */
    @Composable
    override fun IconCell(app: LaunchApp, iconDp: Int, modifier: Modifier) {
        DeskShape.of(id).let { if (it != "plain") { ShapedCell(it, app, iconDp, d.accent, modifier); return } }
        if (d == Distro.UBUNTU && !xfce) { UbuntuIconCell(app, iconDp, modifier); return }
        val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        val hover by src.collectIsHoveredAsState()
        Column(modifier.then(if (kde) Modifier.hoverable(src).plasmaPick(hover) else Modifier).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            LaunchAppPicture(app, iconDp.dp, d.accent, Color.White)
            if (LauncherPrefs.labels && LauncherPrefs.lxOn("desk.names", true)) Text(app.label, color = Color.White, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                style = TextStyle(shadow = Shadow(Color.Black, blurRadius = 4f)), modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** A rounded search field of the menus. */
@Composable
private fun SearchPill(q: String, onQ: (String) -> Unit, hint: String, modifier: Modifier, fill: Color, d: Distro) {
    Row(modifier.clip(RoundedCornerShape(50)).background(fill).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon("search", d.sub, 16.dp)
        Box(Modifier.padding(start = 8.dp).weight(1f)) {
            if (q.isEmpty()) Text(hint, color = d.sub, fontSize = 14.sp)
            BasicTextField(q, onQ, singleLine = true, textStyle = TextStyle(color = d.text, fontSize = 14.sp), cursorBrush = SolidColor(d.accent), modifier = Modifier.fillMaxWidth())
        }
    }
}

/** The picture of a Linux look in the look pickers: the distribution's wallpaper when it is here, its panel, menu button and a few icons. */
@Composable
internal fun LinuxLookPicture(id: String, modifier: Modifier) {
    val d = distro(id)
    val ctx = LocalContext.current
    LaunchedEffect(id) { LinuxWalls.ensure(ctx, id) }
    val bmp = remember(id, LinuxWalls.rev) { LinuxWalls.bitmap(ctx, id, false, 360) }
    Box(modifier.clip(RoundedCornerShape(4.dp)).background(d.fallback)) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        val gnomeDeb = d == Distro.DEBIAN && debGnome()
        Row(Modifier.fillMaxWidth().height(9.dp).align(if (d.top || gnomeDeb) Alignment.TopStart else Alignment.BottomStart).background(if (gnomeDeb) Color.Black else d.panel).padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(5.dp).clip(RoundedCornerShape(1.dp)).background(d.accent))
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(width = 10.dp, height = 3.dp).background(d.text.copy(alpha = .7f)))
        }
        if (d == Distro.UBUNTU) Column(Modifier.padding(top = 9.dp).width(9.dp).fillMaxHeight().background(Color(0xD91D1D1D)).padding(vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(4) { Box(Modifier.size(5.dp).clip(RoundedCornerShape(1.dp)).background(if (it == 0) d.accent else Color(0xFF9A9A9A))) }
        }
        if (!gnomeDeb) Column(Modifier.padding(start = if (d == Distro.UBUNTU) 13.dp else 5.dp, top = if (d.top) 13.dp else 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(2) { Box(Modifier.size(9.dp).clip(RoundedCornerShape(2.dp)).background(if (it == 0) d.accent else Color.White.copy(alpha = .85f))) }
        }
    }
}

/** The pictures of a Linux look to choose from: the distribution's own wallpapers, each with its tall and wide form. */
@Composable
internal fun LinuxWallDialog(id: String, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val ctx = LocalContext.current
    val sel = LauncherPrefs.wallIndex(id)
    LaunchedEffect(id) { for (i in 0 until LinuxWalls.count(id)) LinuxWalls.ensure(ctx, id, i, wide = false) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF1C1C1E)).padding(14.dp)) {
            Text(tr("Wallpaper", "Duvar kağıdı"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            LazyVerticalGrid(GridCells.Fixed(3), Modifier.height(420.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items((0 until LinuxWalls.count(id)).toList()) { i ->
                    val bmp = remember(i, LinuxWalls.rev) { LinuxWalls.bitmap(ctx, id, false, 300, i) }
                    Box(Modifier.height(190.dp).clip(RoundedCornerShape(8.dp)).background(distro(id).fallback)
                        .border(if (i == sel) 3.dp else 0.dp, if (i == sel) distro(id).accent else Color.Transparent, RoundedCornerShape(8.dp)).clickable { onPick(i) }) {
                        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                }
            }
        }
    }
}


/** The open windows on a Linux panel: a button each (the name when there is room, else its first letter), the front one underlined in the accent; a tap brings it up, minimises it when it is already in front. */
@Composable
internal fun LinuxWindowList(d: Distro, wide: Boolean, modifier: Modifier = Modifier) {
    // Xfce and the others list the windows of the workspace in view
    val list = DesktopWindows.list.filter { it.ws == LinuxDesk.ws }
    if (list.isEmpty()) { Spacer(modifier); return }
    val topZ = list.filter { !it.min }.maxOfOrNull { it.z }
    Row(modifier.fillMaxHeight().padding(start = 4.dp).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
        list.forEach { w ->
            val front = !w.min && w.z == topZ
            Box(Modifier.fillMaxHeight().padding(horizontal = 2.dp).clip(RoundedCornerShape(3.dp))
                .background(if (front) d.accent.copy(alpha = .22f) else Color.Transparent)
                .clickable { if (front) DesktopWindows.minimize(w) else { w.min = false; DesktopWindows.front(w) } }
                .padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                if (wide) Text(w.title, color = if (w.min) d.sub else d.text, fontSize = 12.sp, maxLines = 1, softWrap = false, modifier = Modifier.widthIn(max = 140.dp))
                else Box(Modifier.size(22.dp).clip(RoundedCornerShape(5.dp)).background(d.accent.copy(alpha = if (w.min) .35f else .8f)), contentAlignment = Alignment.Center) {
                    Text(w.title.take(1).uppercase(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                if (front) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth(.7f).height(2.dp).background(d.accent))
            }
        }
    }
}
