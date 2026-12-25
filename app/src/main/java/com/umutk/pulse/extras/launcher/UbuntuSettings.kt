package com.umutk.pulse.extras.launcher

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.BuildConfig
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private class GcPage(val id: String, val icon: String, val en: String, val trName: String)

/**
 * GNOME Settings as Ubuntu ships it: the list of panels at the left (Wi-Fi, Bluetooth, Displays, Sound, Power, Multitasking, Appearance, Ubuntu Desktop, Apps,
 * Notifications, Mouse & Touchpad, System), the panel's rows in libadwaita's rounded groups at the right. On a narrow window the list and the panel take turns.
 */
@Composable
internal fun UbuntuSettings(start: String = "") {
    val pages = remember {
        listOf(
            GcPage("wifi", "wifi", "Wi-Fi", "Wi-Fi"), GcPage("bt", "bt", "Bluetooth", "Bluetooth"), GcPage("display", "fullscreen", "Displays", "Ekranlar"),
            GcPage("sound", "volume", "Sound", "Ses"), GcPage("power", "battery", "Power", "Güç"), GcPage("multi", "apps", "Multitasking", "Çoklu Görev"),
            GcPage("look", "image", "Appearance", "Görünüm"), GcPage("desk", "ubuntu", "Ubuntu Desktop", "Ubuntu Masaüstü"), GcPage("apps", "apps", "Apps", "Uygulamalar"),
            GcPage("notes", "bell", "Notifications", "Bildirimler"), GcPage("mouse", "pointer", "Mouse & Touchpad", "Fare ve Dokunmatik Yüzey"), GcPage("system", "settings", "System", "Sistem"),
        )
    }
    // the Settings Manager's page names (linux:settings:<page>) land on GNOME's matching panel
    var page by remember { mutableStateOf(when (start) { "" -> null; "desk", "wall", "look" -> "look"; "panel" -> "desk"; "about" -> "system"; else -> start.takeIf { s -> pages.any { it.id == s } } }) }
    BoxWithConstraints(Modifier.fillMaxSize().background(Yaru.view)) {
        val wide = maxWidth >= 600.dp
        val shown = page ?: if (wide) "look" else null
        @Composable fun Sidebar(modifier: Modifier) {
            Column(modifier.background(Yaru.sidebar).verticalScroll(rememberScrollState()).padding(6.dp)) {
                Text(tr("Settings", "Ayarlar"), color = Yaru.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp, top = 6.dp, bottom = 10.dp))
                pages.forEach { p ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp).clip(RoundedCornerShape(8.dp)).background(if (wide && shown == p.id) Color(0x1FFFFFFF) else Color.Transparent)
                        .clickable { page = p.id }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        GcIcon(p.icon)
                        Text(tr(p.en, p.trName), color = Yaru.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 12.dp))
                        if (!wide) PIcon("back", Yaru.sub, 14.dp, Modifier.rotate(180f))
                    }
                }
            }
        }
        @Composable fun Panel(id: String, modifier: Modifier) {
            val p = pages.first { it.id == id }
            Column(modifier) {
                Row(Modifier.fillMaxWidth().background(Yaru.header).padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!wide) Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).clickable { page = null }, contentAlignment = Alignment.Center) { PIcon("back", Yaru.text, 18.dp) }
                    Text(tr(p.en, p.trName), color = Yaru.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = if (wide) 10.dp else 4.dp, end = 40.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(Modifier.widthIn(max = 600.dp).fillMaxWidth()) { GcPanel(id) }
                }
            }
        }
        if (wide) Row(Modifier.fillMaxSize()) {
            Sidebar(Modifier.width(230.dp).fillMaxHeight())
            Box(Modifier.width(1.dp).fillMaxHeight().background(Color(0xFF1A1A1A)))
            Panel(shown ?: "look", Modifier.weight(1f).fillMaxHeight())
        } else if (shown == null) Sidebar(Modifier.fillMaxSize()) else Panel(shown, Modifier.fillMaxSize())
    }
}

@Composable
private fun GcIcon(key: String) {
    Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
        when (key) {
            "ubuntu" -> UbuntuLogo(17.dp, Yaru.text)
            "bt" -> GnSymbol("bluetooth", Yaru.text, 18.dp)
            else -> PIcon(key, Yaru.text, 18.dp)
        }
    }
}

/** A libadwaita boxed list: a rounded group of rows with thin lines between them, its title above it. */
@Composable
private fun GcGroup(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    if (title != null) Text(title, color = Yaru.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF303030)), content = content)
    Spacer(Modifier.height(22.dp))
}

@Composable
private fun GcRow(title: String, sub: String? = null, first: Boolean = false, onClick: (() -> Unit)? = null, end: @Composable () -> Unit = {}) {
    if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF242424)))
    Row(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Yaru.text, fontSize = 14.sp)
            if (sub != null) Text(sub, color = Yaru.sub, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        end()
    }
}

@Composable
private fun GcArrow() = PIcon("back", Yaru.sub, 14.dp, Modifier.rotate(180f))

/** A row of choices, the one on in orange (libadwaita's linked buttons). */
@Composable
private fun GcChoice(items: List<Pair<String, String>>, on: String, set: (String) -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(8.dp)).background(Yaru.button)) {
        items.forEach { (k, l) ->
            Text(l, color = if (k == on) Color.White else Yaru.text, fontSize = 13.sp, fontWeight = if (k == on) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.background(if (k == on) Yaru.orange else Color.Transparent).clickable { set(k) }.padding(horizontal = 12.dp, vertical = 7.dp))
        }
    }
}

@Composable
private fun GcPanel(id: String) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var rev by remember { mutableIntStateOf(0) }
    fun page(a: String) = runCatching { ctx.startActivity(Intent(a).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    fun tile(en: String) = QUICK.firstOrNull { it.en == en }
    fun isOn(en: String) = runCatching { tile(en)?.state?.invoke(ctx) == true }.getOrDefault(false)
    fun flip(en: String) { tile(en)?.run?.invoke(ctx); scope.launch { delay(600); rev++; delay(1200); rev++ } }
    fun save() = LauncherPrefs.save(ctx)
    when (id) {
        "wifi" -> {
            val on = remember(rev) { isOn("Wi-Fi") }
            GcGroup {
                GcRow("Wi-Fi", first = true) { GnSwitch(on) { flip("Wi-Fi") } }
                if (on) GcRow(remember(rev) { wifiName(ctx) } ?: tr("Connected", "Bağlı"), tr("Connected", "Bağlı")) { PIcon("wifi", Yaru.text, 18.dp) }
            }
            GcGroup(tr("Networks", "Ağlar")) { GcRow(tr("Visible Networks", "Görünür Ağlar"), first = true, onClick = { page(android.provider.Settings.ACTION_WIFI_SETTINGS) }) { GcArrow() } }
        }
        "bt" -> {
            val on = remember(rev) { isOn("Bluetooth") }
            GcGroup { GcRow("Bluetooth", if (on) tr("Visible as this device", "Bu aygıt olarak görünür") else null, first = true) { GnSwitch(on) { flip("Bluetooth") } } }
            GcGroup(tr("Devices", "Aygıtlar")) { GcRow(tr("Paired and nearby devices", "Eşleşmiş ve yakındaki aygıtlar"), first = true, onClick = { page(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS) }) { GcArrow() } }
        }
        "display" -> {
            var bri by remember { mutableStateOf(runCatching { android.provider.Settings.System.getInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS) / 255f }.getOrDefault(.5f)) }
            GcGroup(tr("Brightness", "Parlaklık")) {
                Box(Modifier.padding(horizontal = 8.dp)) {
                    GnSlider(bri, { PIcon("light", Yaru.text, 18.dp) }) { bri = it; runCatching { if (android.provider.Settings.System.canWrite(ctx)) android.provider.Settings.System.putInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, (it * 255).toInt().coerceIn(1, 255)) } }
                }
            }
            GcGroup {
                GcRow(tr("Night Light", "Gece Işığı"), tr("Makes the screen warmer at night", "Ekranı geceleri daha sıcak yapar"), first = true, onClick = { page("android.settings.NIGHT_DISPLAY_SETTINGS") }) { GcArrow() }
                GcRow(tr("Display Settings", "Ekran Ayarları"), onClick = { page(android.provider.Settings.ACTION_DISPLAY_SETTINGS) }) { GcArrow() }
            }
        }
        "sound" -> {
            val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager }
            @Composable fun Vol(title: String, stream: Int) {
                val max = remember { am.getStreamMaxVolume(stream).coerceAtLeast(1) }
                var v by remember { mutableStateOf(am.getStreamVolume(stream) / max.toFloat()) }
                Text(title, color = Yaru.sub, fontSize = 12.sp, modifier = Modifier.padding(start = 14.dp, top = 10.dp))
                Box(Modifier.padding(horizontal = 8.dp)) { GnSlider(v, { PIcon("volume", Yaru.text, 18.dp) }) { v = it; runCatching { am.setStreamVolume(stream, (it * max).toInt(), 0) } } }
            }
            GcGroup(tr("Output", "Çıkış")) {
                Vol(tr("Media", "Medya"), android.media.AudioManager.STREAM_MUSIC)
                Vol(tr("Alerts", "Uyarılar"), android.media.AudioManager.STREAM_RING)
                Vol(tr("Alarms", "Alarmlar"), android.media.AudioManager.STREAM_ALARM)
            }
            GcGroup { GcRow(tr("Sound Settings", "Ses Ayarları"), first = true, onClick = { page(android.provider.Settings.ACTION_SOUND_SETTINGS) }) { GcArrow() } }
        }
        "power" -> {
            val bm = remember { ctx.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager }
            val bat = remember(rev) { bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) }
            val saver = remember(rev) { isOn("Battery saver") }
            GcGroup(tr("Battery", "Pil")) {
                Column(Modifier.padding(14.dp)) {
                    Row { Text("$bat %", color = Yaru.text, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                    Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(8.dp).clip(CircleShape).background(Color(0xFF5A5A5A))) {
                        Box(Modifier.fillMaxWidth(bat / 100f).fillMaxHeight().clip(CircleShape).background(if (bat <= 15) Color(0xFFE01B24) else Yaru.orange))
                    }
                }
            }
            GcGroup(tr("Power Mode", "Güç Kipi")) {
                GcRow(tr("Balanced", "Dengeli"), tr("Standard performance and power usage", "Olağan başarım ve güç kullanımı"), first = true, onClick = { if (saver) flip("Battery saver") }) { GcRadio(!saver) }
                GcRow(tr("Power Saver", "Güç Tasarrufu"), tr("Reduced performance and power usage", "Düşük başarım ve güç kullanımı"), onClick = { if (!saver) flip("Battery saver") }) { GcRadio(saver) }
            }
            GcGroup { GcRow(tr("Battery Usage", "Pil Kullanımı"), first = true, onClick = { page(Intent.ACTION_POWER_USAGE_SUMMARY) }) { GcArrow() } }
        }
        "multi" -> {
            GcGroup(tr("Workspaces", "Çalışma Alanları")) {
                GcRow(tr("Number of Workspaces", "Çalışma Alanı Sayısı"), first = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GcStep("−", LinuxDesk.count() > 1) { LinuxDesk.setCount(ctx, LinuxDesk.count() - 1) }
                        Text("${LinuxDesk.count()}", color = Yaru.text, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 12.dp))
                        GcStep("+", LinuxDesk.count() < 8) { LinuxDesk.setCount(ctx, LinuxDesk.count() + 1) }
                    }
                }
            }
            GcGroup(tr("Desktop Mode", "Masaüstü Kipi")) { Column(Modifier.padding(14.dp)) { PcModeSettings() } }
        }
        "look" -> {
            val dark = remember(rev) { isOn("Dark mode") }
            GcGroup(tr("Style", "Biçem")) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    listOf(false to tr("Default", "Varsayılan"), true to tr("Dark", "Koyu")).forEach { (k, l) ->
                        Column(Modifier.weight(1f).clickable { if (dark != k) flip("Dark mode") }, horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().aspectRatio(1.6f).clip(RoundedCornerShape(10.dp)).border(if (dark == k) 3.dp else 0.dp, Yaru.orange, RoundedCornerShape(10.dp))
                                .background(if (k) Color(0xFF242424) else Color(0xFFEDEDED)).padding(10.dp)) {
                                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)).background(if (k) Color(0xFF383838) else Color.White)) {
                                    Box(Modifier.fillMaxWidth().height(10.dp).background(if (k) Color(0xFF303030) else Color(0xFFE0E0E0)))
                                }
                            }
                            Text(l, color = Yaru.text, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
            GcGroup(tr("Background", "Arka Plan")) {
                val sel = LauncherPrefs.wallIndex("ubuntu")
                LaunchedEffect(Unit) { for (i in 0 until LinuxWalls.count("ubuntu")) LinuxWalls.ensure(ctx, "ubuntu", i, wide = false) }
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    (0 until LinuxWalls.count("ubuntu")).chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { i ->
                                val bmp = remember(i, LinuxWalls.rev) { LinuxWalls.bitmap(ctx, "ubuntu", false, 240, i) }
                                Box(Modifier.weight(1f).aspectRatio(.62f).clip(RoundedCornerShape(8.dp)).background(Distro.UBUNTU.fallback)
                                    .border(if (i == sel && LauncherPrefs.wallFile.isEmpty()) 3.dp else 0.dp, Yaru.orange, RoundedCornerShape(8.dp))
                                    .clickable { LauncherPrefs.setWallIndex("ubuntu", i); save() }) {
                                    if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            GcGroup { GcRow(tr("Launcher Settings", "Başlatıcı Ayarları"), tr("Icons, fonts, layout", "Simgeler, yazı tipleri, yerleşim"), first = true, onClick = { openLauncherSettings(ctx) }) { GcArrow() } }
        }
        "desk" -> {
            GcGroup(tr("Dock", "Rıhtım")) {
                GcRow(tr("Show the Dock", "Rıhtımı göster"), first = true) { GnSwitch(LauncherPrefs.dockShown) { LauncherPrefs.dockShown = !LauncherPrefs.dockShown; save() } }
                GcRow(tr("See-Through Top Bar and Dock", "Şeffaf üst çubuk ve rıhtım")) { GnSwitch(LauncherPrefs.linuxGlass) { LauncherPrefs.linuxGlass = !LauncherPrefs.linuxGlass; save() } }
            }
            GcGroup(tr("Desktop", "Masaüstü")) {
                GcRow(tr("Desktop Environment", "Masaüstü ortamı"), first = true) {
                    GcChoice(lxDesks(Distro.UBUNTU), lxDesk(Distro.UBUNTU)) { setLxDesk(ctx, Distro.UBUNTU, it) }
                }
                GcRow(tr("Widgets", "Pencere öğeleri"), onClick = { HomeSheetState.sheet = true }) { GcArrow() }
            }
        }
        "apps" -> {
            GcGroup {
                GcRow(tr("Linux Programs", "Linux Programları"), tr("Real Linux apps in windows", "Pencerede gerçek Linux uygulamaları"), first = true,
                    onClick = { DesktopWindows.open("linux:apps", tr("Linux Programs", "Linux Programları")) }) { GcArrow() }
                GcRow(tr("Terminal", "Uçbirim"), onClick = { DesktopWindows.open("page:terminal", "Terminal") }) { GcArrow() }
                GcRow(tr("Default Apps", "Varsayılan Uygulamalar"), onClick = { page(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS) }) { GcArrow() }
                GcRow(tr("All Apps", "Tüm Uygulamalar"), onClick = { page(android.provider.Settings.ACTION_APPLICATION_SETTINGS) }) { GcArrow() }
            }
        }
        "notes" -> {
            val dnd = remember(rev) { isOn("Quiet hours") }
            GcGroup {
                GcRow(tr("Do Not Disturb", "Rahatsız Etmeyin"), first = true) { GnSwitch(dnd) { flip("Quiet hours") } }
                GcRow(tr("App Notifications", "Uygulama Bildirimleri"), onClick = { page("android.settings.ALL_APPS_NOTIFICATION_SETTINGS") }) { GcArrow() }
            }
        }
        "mouse" -> {
            GcGroup { GcRow(tr("Mouse & Touchpad", "Fare ve Dokunmatik Yüzey"), first = true, onClick = { DesktopWindows.open("page:pointer", tr("Mouse and Touchpad", "Fare ve dokunmatik yüzey")) }) { GcArrow() } }
        }
        "system" -> {
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            val mi = remember { android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) } }
            Column(Modifier.fillMaxWidth().padding(bottom = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                YaruIcon("ubuntu", 96.dp)
                Text("Ubuntu 26.04 LTS", color = Yaru.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
            }
            GcGroup(tr("About", "Hakkında")) {
                GcRow(tr("Device Name", "Aygıt Adı"), first = true) { Text("${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}", color = Yaru.sub, fontSize = 13.sp) }
                GcRow(tr("Memory", "Bellek")) { Text("%.1f GiB".format(mi.totalMem / 1073741824.0), color = Yaru.sub, fontSize = 13.sp) }
                GcRow(tr("Processor", "İşlemci")) { Text("${Runtime.getRuntime().availableProcessors()} × ${android.os.Build.SUPPORTED_ABIS.firstOrNull().orEmpty()}", color = Yaru.sub, fontSize = 13.sp) }
                GcRow(tr("Windowing System", "Pencere Sistemi")) { Text("Wayland", color = Yaru.sub, fontSize = 13.sp) }
                GcRow(tr("Kernel Version", "Çekirdek Sürümü")) { Text("Linux " + (System.getProperty("os.version") ?: ""), color = Yaru.sub, fontSize = 13.sp) }
                GcRow("Android") { Text("${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})", color = Yaru.sub, fontSize = 13.sp) }
                GcRow("Pulse") { Text(BuildConfig.VERSION_NAME, color = Yaru.sub, fontSize = 13.sp) }
            }
            GcGroup(tr("Session", "Oturum")) {
                GcRow(tr("Boot Splash", "Açılış Ekranı"), first = true) { GnSwitch(LauncherPrefs.bootScreen) { LauncherPrefs.bootScreen = !LauncherPrefs.bootScreen; save() } }
                GcRow(tr("Boot Splash on Every Start", "Her Başlangıçta Açılış Ekranı")) { GnSwitch(LauncherPrefs.bootEvery) { LauncherPrefs.bootEvery = !LauncherPrefs.bootEvery; save() } }
                GcRow(tr("Sign-In Screen", "Oturum Açma Ekranı")) { GnSwitch(LauncherPrefs.loginScreen) { LauncherPrefs.loginScreen = !LauncherPrefs.loginScreen; save() } }
                GcRow(tr("Lock Screen Now", "Ekranı Şimdi Kilitle"), onClick = { LauncherSession.lockOpen = true }) { PIcon("lock", Yaru.text, 16.dp) }
            }
            GcGroup(tr("Distribution", "Dağıtım")) {
                Distro.values().forEachIndexed { i, x ->
                    GcRow(x.en, first = i == 0, onClick = { if (x != Distro.UBUNTU) switchLauncherLook(ctx, x.id) }) { GcRadio(x == Distro.UBUNTU) }
                }
            }
        }
    }
}

@Composable
private fun GcRadio(on: Boolean) {
    Box(Modifier.size(20.dp).clip(CircleShape).background(if (on) Yaru.orange else Color.Transparent).border(2.dp, if (on) Yaru.orange else Color(0xFF6A6A6A), CircleShape),
        contentAlignment = Alignment.Center) { if (on) Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White)) }
}

@Composable
private fun GcStep(t: String, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(32.dp).clip(CircleShape).background(Yaru.button).clickable(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) {
        Text(t, color = if (enabled) Yaru.text else Yaru.sub.copy(alpha = .4f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * Ubuntu's desktop menu (the Desktop Icons extension's): no pictures, GNOME's rounded popover; a new folder, the desktop in Files, the terminal, the background,
 * the settings, and Pulse's own choices (the workspaces, the edition, the distribution) at the foot.
 */
@Composable
internal fun UbuntuDesktopMenu(lookId: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var sub by remember { mutableStateOf("") }
    fun toggle(k: String) { sub = if (sub == k) "" else k }
    LinuxMenu(onClose, 270.dp) {
        LxItem(null, tr("Show Applications", "Uygulamaları Göster")) { onClose(); GnomeShell.grid = true; LauncherSession.startOpen = true }
        LxItem(null, tr("Show Desktop in Files", "Masaüstünü Dosyalar'da Göster")) { onClose(); openDesktopItem(ctx, "pulse:x:page:filestabs", lookId) }
        LxItem(null, tr("Open in Terminal", "Uçbirimde Aç")) { onClose(); openDesktopItem(ctx, "pulse:x:page:terminal", lookId) }
        LxSep()
        LxItem(null, tr("Change Background…", "Arka Planı Değiştir…")) { onClose(); LinuxDesk.wallPick = true }
        LxItem(null, tr("Widgets…", "Pencere Öğeleri…")) { onClose(); HomeSheetState.sheet = true }
        LxItem(null, "Linux Mix") { onClose(); DesktopWindows.open("linux:mix", "Linux Mix") }
        LxItem(null, tr("Settings", "Ayarlar")) { onClose(); openLinuxSettings(ctx, lookId) }
        LxSep()
        LxItem(null, tr("Workspaces", "Çalışma Alanları"), more = true, open = sub == "ws") { toggle("ws") }
        if (sub == "ws") (0 until LinuxDesk.count()).forEach { i -> LxItem(null, tr("Workspace ${i + 1}", "Çalışma Alanı ${i + 1}"), checked = i == LinuxDesk.ws) { onClose(); LinuxDesk.go(i) } }
        LxItem(null, tr("Edition", "Sürüm"), more = true, open = sub == "de") { toggle("de") }
        if (sub == "de") lxDesks(Distro.UBUNTU).forEach { (k, n) -> LxItem(null, n, checked = lxDesk(Distro.UBUNTU) == k) { onClose(); setLxDesk(ctx, Distro.UBUNTU, k) } }
        LxItem(null, tr("Distribution", "Dağıtım"), more = true, open = sub == "distro") { toggle("distro") }
        if (sub == "distro") Distro.values().forEach { x -> LxItem(null, x.en, checked = x.id == lookId) { onClose(); if (x.id != lookId) switchLauncherLook(ctx, x.id) } }
        LxSep()
        LxItem(null, tr("Lock", "Kilitle"), "Super+L") { onClose(); LauncherSession.lockOpen = true }
    }
}
