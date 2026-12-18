package com.umutk.pulse.extras.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.BuildConfig
import com.umutk.pulse.features.TermMono
import com.umutk.pulse.tr

/**
 * Xfce's Settings Manager for the Linux desktops: its tiles (Appearance, Desktop, Panel, Workspaces, Mouse and Touchpad, Terminal, Session and Startup,
 * Linux Programs, About this system), each opening its own page in the same window, in the distribution's colours.
 */
@Composable
fun LinuxSettingsManager() {
    val ctx = LocalContext.current
    val look = LauncherPrefs.look.takeIf { it in LINUX_LOOKS } ?: "kali"
    val d = distro(look)
    var page by remember { mutableStateOf("") }
    val bg = Color(0xFF1B1E24); val ink = Color(0xFFEDEDED); val dim = Color(0xFF9A9A9A); val tile = Color(0xFF262A32)

    @Composable fun Toggle(name: String, on: Boolean, set: (Boolean) -> Unit) {
        Row(Modifier.fillMaxWidth().clickable { set(!on) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, color = ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Box(Modifier.size(38.dp, 20.dp).clip(RoundedCornerShape(10.dp)).background(if (on) d.accent else Color(0xFF4A4D55)), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
                Box(Modifier.padding(3.dp).size(14.dp).clip(RoundedCornerShape(7.dp)).background(Color.White))
            }
        }
    }
    @Composable fun Btn(name: String, enabled: Boolean = true, on: Boolean = false, click: () -> Unit) {
        Box(Modifier.padding(end = 6.dp, bottom = 6.dp).clip(RoundedCornerShape(6.dp)).background(if (on) d.accent else Color(0xFF2E3138)).clickable(enabled = enabled, onClick = click)
            .padding(horizontal = 12.dp, vertical = 7.dp)) { Text(name, color = if (enabled) ink else dim, fontSize = 13.sp) }
    }
    fun open(route: String, title: String) = DesktopWindows.open(route, title)

    class Tile(val id: String, val flat: String, val en: String, val trName: String, val enDesc: String, val trDesc: String)
    val tiles = listOf(
        Tile("look", "settings", "Appearance", "Görünüm", "Style, icons, fonts", "Biçem, simgeler, yazı tipleri"),
        Tile("desk", "pictures", "Desktop", "Masaüstü", "Wallpaper and icons", "Duvar kâğıdı ve simgeler"),
        Tile("panel", "desktop", "Panel", "Panel", "Desktop environment, panel and dock", "Masaüstü ortamı, panel ve dok"),
        Tile("ws", "apps", "Workspaces", "Çalışma alanları", "How many desktops", "Kaç masaüstü olacağı"),
        Tile("mouse", "settings", "Mouse and Touchpad", "Fare ve dokunmatik yüzey", "Cursor theme, touchpad", "İmleç teması, dokunmatik yüzey"),
        Tile("term", "terminal", "Terminal", "Uçbirim", "Colours, see-through, Linux tabs", "Renkler, şeffaflık, Linux sekmeleri"),
        Tile("session", "sysmon", "Session and Startup", "Oturum ve başlangıç", "Boot splash and sign-in", "Açılış ekranı ve oturum açma"),
        Tile("apps", "packages", "Linux Programs", "Linux Programları", "Real Linux apps with windows", "Pencereli gerçek Linux uygulamaları"),
        Tile("about", d.id.takeIf { it != "kali" } ?: "kali", "About this system", "Bu sistem hakkında", "Distribution, kernel, hardware", "Dağıtım, çekirdek, donanım"),
    )

    Column(Modifier.fillMaxSize().background(bg)) {
        Row(Modifier.fillMaxWidth().background(d.panel.copy(alpha = 1f)).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (page.isNotEmpty()) { Text("‹ " + tr("All Settings", "Tüm ayarlar"), color = d.accent, fontSize = 14.sp, modifier = Modifier.clickable { page = "" }.padding(end = 12.dp)) }
            Text(tiles.firstOrNull { it.id == page }?.let { tr(it.en, it.trName) } ?: tr("Settings", "Ayarlar"), color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
            when (page) {
                "" -> {
                    tiles.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { t ->
                                Column(Modifier.weight(1f).padding(bottom = 8.dp).clip(RoundedCornerShape(8.dp)).background(tile).clickable {
                                    when (t.id) {
                                        "look" -> openLinuxLauncherSettings(ctx)
                                        "desk" -> LinuxDesk.wallPick = true
                                        "mouse" -> open("page:pointer", tr("Mouse and Touchpad", "Fare ve dokunmatik yüzey"))
                                        "apps" -> open("linux:apps", tr("Linux Programs", "Linux Programları"))
                                        else -> page = t.id
                                    }
                                }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    FlatRemixIcon(t.flat, 40.dp)
                                    Text(tr(t.en, t.trName), color = ink, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                                    Text(tr(t.enDesc, t.trDesc), color = dim, fontSize = 11.sp, maxLines = 2)
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                "panel" -> {
                    Text(tr("Desktop environment", "Masaüstü ortamı"), color = dim, fontSize = 13.sp)
                    Row(Modifier.padding(top = 6.dp)) { lxDesks(d).forEach { (k, n) -> Btn(n, on = lxDesk(d) == k) { setLxDesk(ctx, d, k) } } }
                    if (lxXfce(d)) Toggle(tr("Bottom dock", "Alt dok"), LauncherPrefs.lxOn("dock", true)) { LauncherPrefs.setLx(ctx, "dock", it) }
                }
                "ws" -> {
                    Text(tr("Number of workspaces", "Çalışma alanı sayısı"), color = dim, fontSize = 13.sp)
                    Row(Modifier.padding(top = 6.dp)) { (1..8).forEach { n -> Btn(n.toString(), on = LinuxDesk.count() == n) { LinuxDesk.setCount(ctx, n) } } }
                }
                "term" -> {
                    Text(tr("Colour scheme", "Renk şeması"), color = dim, fontSize = 13.sp)
                    val prefs = ctx.getSharedPreferences("terminal", android.content.Context.MODE_PRIVATE)
                    var cur by remember { mutableStateOf(prefs.getString("ptyScheme", "").orEmpty()) }
                    var see by remember { mutableStateOf(prefs.getInt("ptySee", 0)) }
                    var lin by remember { mutableStateOf(prefs.getBoolean("linuxFirst", true)) }
                    Column(Modifier.padding(top = 6.dp)) {
                        com.umutk.pulse.features.PtyTerm.PRESETS.chunked(4).forEach { r ->
                            Row { r.forEach { p -> Btn(com.umutk.pulse.features.PtyTerm.presetName(p), on = cur == p) { cur = p; prefs.edit().putString("ptyScheme", p).apply() } } }
                        }
                    }
                    Text(tr("See-through", "Şeffaflık"), color = dim, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
                    Row(Modifier.padding(top = 6.dp)) { listOf(0, 20, 40, 60).forEach { v -> Btn("$v%", on = see == v) { see = v; prefs.edit().putInt("ptySee", v).apply() } } }
                    Toggle(tr("New tabs open in the Linux environment", "Yeni sekmeler Linux ortamında açılsın"), lin) { lin = it; prefs.edit().putBoolean("linuxFirst", it).apply() }
                    Row(Modifier.padding(top = 8.dp)) { Btn(tr("Open the terminal", "Uçbirimi aç")) { open("page:terminal", "Terminal") } }
                }
                "session" -> {
                    PcModeSettings()
                    Toggle(tr("Boot splash", "Açılış ekranı"), LauncherPrefs.bootScreen) { LauncherPrefs.bootScreen = it; LauncherPrefs.save(ctx) }
                    Toggle(tr("Boot splash on every start", "Her başlangıçta açılış ekranı"), LauncherPrefs.bootEvery) { LauncherPrefs.bootEvery = it; LauncherPrefs.save(ctx) }
                    Toggle(tr("Sign-in screen", "Oturum açma ekranı"), LauncherPrefs.loginScreen) { LauncherPrefs.loginScreen = it; LauncherPrefs.save(ctx) }
                    Row(Modifier.padding(top = 8.dp)) { Btn(tr("Lock now", "Şimdi kilitle")) { LauncherSession.lockOpen = true } }
                }
                "about" -> {
                    val rt = Runtime.getRuntime()
                    val am = ctx.getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                    val mi = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
                    val rows = listOf(
                        tr("Distribution", "Dağıtım") to d.en,
                        tr("Desktop", "Masaüstü") to (lxDesks(d).firstOrNull { it.first == lxDesk(d) }?.second ?: ""),
                        tr("Kernel", "Çekirdek") to ("Linux " + (System.getProperty("os.version") ?: "")),
                        tr("Architecture", "Mimari") to (android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: ""),
                        tr("Device", "Aygıt") to "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
                        tr("Processors", "İşlemciler") to rt.availableProcessors().toString(),
                        tr("Memory", "Bellek") to "%.1f GiB".format(mi.totalMem / 1073741824.0),
                        "Android" to "${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})",
                        "Pulse" to BuildConfig.VERSION_NAME,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (d == Distro.KALI) KaliPicture("panel-menu.png", 72.dp) { FlatRemixIcon("kali", 72.dp) } else FlatRemixIcon(d.id, 72.dp)
                        Spacer(Modifier.width(14.dp))
                        Text(d.en, color = ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(12.dp))
                    rows.forEach { (k, v) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(k, color = d.accent, fontSize = 13.sp, fontFamily = TermMono, modifier = Modifier.width(130.dp))
                            Text(v, color = ink, fontSize = 13.sp, fontFamily = TermMono)
                        }
                    }
                }
            }
        }
    }
}

/** The launcher's own settings, from the Linux Settings Manager's Appearance tile. */
private fun openLinuxLauncherSettings(ctx: android.content.Context) = openLauncherSettings(ctx)
