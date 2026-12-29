package com.umutk.pulse.extras.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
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
fun LinuxSettingsManager(start: String = "") {
    if (ubuntuGnome()) { UbuntuSettings(start); return }
    val ctx = LocalContext.current
    val look = LauncherPrefs.look.takeIf { it in LINUX_LOOKS } ?: "kali"
    val d = distro(look)
    var page by remember { mutableStateOf(start) }
    // Mint's System Settings are Mint-Y-Dark grey; the others keep the dark blue-grey
    val mint = look == "linuxmint"
    // Kali on Xfce: its own Settings Manager (KaliSettings.kt), in the picked theme
    val kaliX = look == "kali" && lxXfce(d)
    if (kaliX) KALI_OLD[page]?.let { page = it }
    val bg = if (mint) Color(0xFF2B2B2B) else if (kaliX) xfBody() else if (Plasma.on(look)) Plasma.bg else Color(0xFF1B1E24); val ink = if (kaliX) xfInk() else Color(0xFFEDEDED); val dim = if (kaliX) xfDim() else Color(0xFF9A9A9A); val tile = if (mint) Color(0xFF353535) else Color(0xFF262A32)

    @Composable fun Toggle(name: String, on: Boolean, set: (Boolean) -> Unit) {
        Row(Modifier.fillMaxWidth().clickable { set(!on) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, color = ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Box(Modifier.size(38.dp, 20.dp).clip(RoundedCornerShape(10.dp)).background(if (on) d.accent else Color(0xFF4A4D55)), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
                Box(Modifier.padding(3.dp).size(14.dp).clip(RoundedCornerShape(7.dp)).background(Color.White))
            }
        }
    }
    @Composable fun Btn(name: String, enabled: Boolean = true, on: Boolean = false, click: () -> Unit) {
        Box(Modifier.padding(end = 6.dp, bottom = 6.dp).clip(RoundedCornerShape(6.dp)).background(if (on) d.accent else (if (d == Distro.KALI && lxXfce(d)) xfButton() else Color(0xFF2E3138))).clickable(enabled = enabled, onClick = click)
            .padding(horizontal = 12.dp, vertical = 7.dp)) { Text(name, color = if (enabled) ink else dim, fontSize = 13.sp) }
    }
    fun open(route: String, title: String) = DesktopWindows.open(route, title)

    class Tile(val id: String, val flat: String, val en: String, val trName: String, val enDesc: String, val trDesc: String)
    val tiles = listOf(
        Tile("look", "settings", "Appearance", "Görünüm", "Distribution, desktop, clock", "Dağıtım, masaüstü, saat"),
        Tile("mix", "packages", "Linux Mix", "Linux Mix", "Twenty distributions, tools, library", "Yirmi dağıtım, araçlar, kitaplık"),
        Tile("desk", "pictures", "Desktop", "Masaüstü", "Wallpaper and icons", "Duvar kâğıdı ve simgeler"),
        Tile("panel", "desktop", "Panel", "Panel", "Desktop environment, panel and dock", "Masaüstü ortamı, panel ve dok"),
        Tile("ws", "apps", "Workspaces", "Çalışma alanları", "How many desktops", "Kaç masaüstü olacağı"),
        Tile("bird", "bird", "Desktop bird", "Masaüstü kuşu", "Sits, sings and flies", "Oturur, öter, uçar").takeIf { d.id == "kali" },
        Tile("sky", "sky", "Satellite and drone", "Uydu ve drone", "They fly over the desktop", "Masaüstünde uçarlar"),
        Tile("mouse", "settings", "Mouse and Touchpad", "Fare ve dokunmatik yüzey", "Cursor theme, touchpad", "İmleç teması, dokunmatik yüzey"),
        Tile("term", "terminal", "Terminal", "Uçbirim", "Colours, see-through, Linux tabs", "Renkler, şeffaflık, Linux sekmeleri"),
        Tile("session", "sysmon", "Session and Startup", "Oturum ve başlangıç", "Boot splash and sign-in", "Açılış ekranı ve oturum açma"),
        Tile("apps", "packages", "Linux Programs", "Linux Programları", "Real Linux apps with windows", "Pencereli gerçek Linux uygulamaları"),
        Tile("about", d.id.takeIf { it != "kali" } ?: "kali", "About this system", "Bu sistem hakkında", "Distribution, kernel, hardware", "Dağıtım, çekirdek, donanım"),
    ).filterNotNull()

    Column(Modifier.fillMaxSize().background(bg)) {
        Row(Modifier.fillMaxWidth().background(d.panel.copy(alpha = 1f)).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (page.isNotEmpty()) { Text("‹ " + tr("All Settings", "Tüm ayarlar"), color = d.accent, fontSize = 14.sp, modifier = Modifier.clickable { page = "" }.padding(end = 12.dp)) }
            Text(tiles.firstOrNull { it.id == page }?.let { tr(it.en, it.trName) } ?: kaliPageTitle(page) ?: if (mint) tr("System Settings", "Sistem Ayarları") else tr("Settings", "Ayarlar"), color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        @Composable fun TilePicture(t: Tile, size0: androidx.compose.ui.unit.Dp) {
                                    if (t.id == "bird") androidx.compose.foundation.Canvas(Modifier.size(size0)) { with(DeskBird) { bird(DeskBird.kind(), DeskBird.Pose(), this@Canvas.size.width / 112f, true) } }
                                    else if (t.id == "sky") androidx.compose.foundation.Canvas(Modifier.size(size0)) { translate(size.width / 2, size.height / 2) { scale(size.width / 104f, size.width / 104f, Offset.Zero) { with(DeskSky) { satellite(d.accent, -14f, 0f, true, 0f) } } } }
                                    else FlatRemixIcon(if (mint) mintSettingsIcon(t.id, t.flat) else t.flat, size0)
        }
        @Composable fun Page(p: String) {
            when (p) {
                "" -> if (kaliX) KaliSettingsHome(tiles.filter { it.id in setOf("mix", "bird", "sky", "term", "apps", "about") }.map { t ->
                    KaliExtra(tr(t.en, t.trName), { TilePicture(t, 34.dp) }) { if (t.id == "mix") open("linux:mix", "Linux Mix") else if (t.id == "apps") open("linux:apps", tr("Linux Programs", "Linux Programları")) else page = t.id }
                }) { page = it } else {
                    tiles.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { t ->
                                Column(Modifier.weight(1f).padding(bottom = 8.dp).clip(RoundedCornerShape(8.dp)).background(tile).clickable {
                                    when (t.id) {
                                        "mouse" -> open("page:pointer", tr("Mouse and Touchpad", "Fare ve dokunmatik yüzey"))
                                        "mix" -> open("linux:mix", "Linux Mix")
                                        "apps" -> open("linux:apps", tr("Linux Programs", "Linux Programları"))
                                        else -> page = t.id
                                    }
                                }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    TilePicture(t, 40.dp)
                                    Text(tr(t.en, t.trName), color = ink, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                                    Text(tr(t.enDesc, t.trDesc), color = dim, fontSize = 11.sp, maxLines = 2)
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                "look" -> {
                    Text(tr("Distribution", "Dağıtım"), color = dim, fontSize = 13.sp)
                    Row(Modifier.padding(top = 6.dp)) {
                        listOf("kali" to "Kali", "debian" to "Debian", "ubuntu" to "Ubuntu", "linuxmint" to "Mint").forEach { (id, n) -> Btn(n, on = look == id) { switchLauncherLook(ctx, id) } }
                    }
                    Text(tr("Desktop environment", "Masaüstü ortamı"), color = dim, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
                    Row(Modifier.padding(top = 6.dp)) { lxDesks(d).forEach { (k, n) -> Btn(n, on = lxDesk(d) == k) { setLxDesk(ctx, d, k) } } }
                    Toggle(tr("24-hour clock", "24 saatlik saat"), LauncherPrefs.clock24) { LauncherPrefs.clock24 = it; LauncherPrefs.save(ctx) }
                    Toggle(tr("Apps in windows", "Uygulamalar pencerede"), LauncherPrefs.windowedApps) { LauncherPrefs.windowedApps = it; LauncherPrefs.save(ctx) }
                    Row(Modifier.padding(top = 8.dp)) {
                        Btn(tr("Desktop and wallpaper", "Masaüstü ve duvar kağıdı")) { page = "desk" }
                        Btn(tr("All launcher settings", "Tüm başlatıcı ayarları")) { openLinuxLauncherSettings(ctx) }
                    }
                }
                "desk" -> LinuxDeskPage(look, d, ink, dim)
                "bird" -> DeskBirdSettings(d, ink, dim)
                "sky" -> DeskSkySettings(d, ink, dim)
                "panel" -> {
                    Text(tr("Desktop environment", "Masaüstü ortamı"), color = dim, fontSize = 13.sp)
                    Row(Modifier.padding(top = 6.dp)) { lxDesks(d).forEach { (k, n) -> Btn(n, on = lxDesk(d) == k) { setLxDesk(ctx, d, k) } } }
                    if (lxXfce(d)) Toggle(tr("Bottom dock", "Alt dok"), LauncherPrefs.lxOn("dock", true)) { LauncherPrefs.setLx(ctx, "dock", it) }
                    if (E17.on(look)) E17Settings()
                    if (Plasma.on(look)) PlasmaPanelSettings(d, ink, dim, { n, on, click -> Btn(n, on = on, click = click) }, { n, on, set -> Toggle(n, on, set) })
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
                    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { u -> if (u != null) LinuxUser.setPhoto(ctx, u) }
                    var uname by remember { mutableStateOf(LauncherPrefs.lxStr("user.name", "")) }
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.clickable { pick.launch("image/*") }) { LinuxUser.Avatar(56.dp) }
                        Column(Modifier.padding(start = 12.dp).weight(1f)) {
                            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background((if (d == Distro.KALI && lxXfce(d)) xfButton() else Color(0xFF2E3138))).padding(horizontal = 10.dp, vertical = 8.dp)) {
                                if (uname.isEmpty()) Text(LinuxUser.name(look), color = dim, fontSize = 14.sp)
                                androidx.compose.foundation.text.BasicTextField(uname, { uname = it.take(32); LinuxUser.setName(ctx, uname) }, singleLine = true,
                                    textStyle = androidx.compose.ui.text.TextStyle(color = ink, fontSize = 14.sp), cursorBrush = androidx.compose.ui.graphics.SolidColor(d.accent), modifier = Modifier.fillMaxWidth())
                            }
                            Row(Modifier.padding(top = 6.dp)) {
                                Btn(tr("Picture", "Fotoğraf")) { pick.launch("image/*") }
                                if (LinuxUser.photo(ctx) != null) Btn(tr("Remove", "Kaldır")) { LinuxUser.clearPhoto(ctx) }
                            }
                        }
                    }
                    PcModeSettings()
                    Toggle(tr("Lite mode", "Hafif mod"), LauncherPrefs.lxOn("lite", false)) {
                        LauncherPrefs.setLx(ctx, "lite", it)
                        if (it) {
                            LauncherPrefs.linuxGlass = false; LauncherPrefs.bootScreen = false; LauncherPrefs.bootEvery = false; LauncherPrefs.loginScreen = false
                            LauncherPrefs.save(ctx)
                            LauncherPrefs.setLx(ctx, "buddy.on", false)
                        }
                    }
                    Toggle(tr("Matrix rain on the desktop", "Masaüstünde Matrix yağmuru"), LauncherPrefs.lxOn("matrix", false)) { LauncherPrefs.setLx(ctx, "matrix", it) }
                    Toggle(tr("Boot splash", "Açılış ekranı"), LauncherPrefs.bootScreen) { LauncherPrefs.bootScreen = it; LauncherPrefs.save(ctx) }
                    Toggle(tr("Boot splash on every start", "Her başlangıçta açılış ekranı"), LauncherPrefs.bootEvery) { LauncherPrefs.bootEvery = it; LauncherPrefs.save(ctx) }
                    Toggle(tr("Sign-in screen", "Oturum açma ekranı"), LauncherPrefs.loginScreen) { LauncherPrefs.loginScreen = it; LauncherPrefs.save(ctx) }
                    Row(Modifier.padding(top = 8.dp)) { Btn(tr("Lock now", "Şimdi kilitle")) { LauncherSession.lockOpen = true } }
                }
                "about" -> if (Plasma.on(look)) PlasmaAbout() else {
                    val rt = Runtime.getRuntime()
                    val am = ctx.getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                    val mi = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
                    val rows = listOf(
                        tr("Distribution", "Dağıtım") to (LinuxMix.of(look)?.name ?: d.en),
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
                        Text(LinuxMix.of(look)?.name ?: d.en, color = ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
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
        if (Plasma.on(look)) {
            // Plasma's System Settings: the list stays at the left; in a narrow window it is the first page
            val heads = mapOf("look" to 0, "desk" to 0, "panel" to 0, "ws" to 0, "bird" to 1, "sky" to 1, "mix" to 1, "mouse" to 2, "term" to 3, "apps" to 3, "session" to 3, "about" to 3); val names = listOf(tr("Appearance & Style", "Görünüm ve biçem"), tr("Desktop life", "Masaüstü yaşamı"), tr("Input", "Giriş"), tr("System", "Sistem"))
            val lines = tiles.map { t -> KdeLine(t.id, tr(t.en, t.trName), names[heads[t.id] ?: 3]) { TilePicture(t, 20.dp) } }.sortedBy { names.indexOf(it.head) }
            fun go(id: String) { when (id) { "mouse" -> open("page:pointer", tr("Mouse and Touchpad", "Fare ve dokunmatik yüzey")); "mix" -> open("linux:mix", "Linux Mix"); "apps" -> open("linux:apps", tr("Linux Programs", "Linux Programları")); else -> page = id } }
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) { val wide = maxWidth >= 520.dp
                Row(Modifier.fillMaxSize()) {
                    if (wide || page.isEmpty()) PlasmaSettingsList(lines, page.ifEmpty { "about" }, if (wide) Modifier.width(206.dp) else Modifier.weight(1f)) { go(it) }
                    if (wide) Box(Modifier.width(1.dp).fillMaxHeight().background(Plasma.line))
                    if (wide || page.isNotEmpty()) { val now = page.ifEmpty { "about" }; val scroll = remember(now) { androidx.compose.foundation.ScrollState(0) }; Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(scroll).padding(14.dp)) { Page(now) } }
                }
            }
            return@Column
        }
        val listScroll = rememberScrollState(); val pageScroll = remember(page) { androidx.compose.foundation.ScrollState(0) }
        Column(Modifier.fillMaxSize().verticalScroll(if (page.isEmpty()) listScroll else pageScroll).padding(14.dp)) {
            if (page.startsWith("xf:")) KaliSettingsPage(page) { Page(it) } else Page(page)
        }
    }
}

/** The launcher's own page names, as the menus open them, in Kali's dialogs. */
private val KALI_OLD = mapOf("look" to "xf:appearance", "desk" to "xf:desktop", "panel" to "xf:panel", "ws" to "xf:workspaces", "session" to "xf:session")

/** All of the launcher's settings, as a screen of their own (the windowed one is drawn as Windows' Personalization). */
private fun openLinuxLauncherSettings(ctx: android.content.Context) {
    runCatching { ctx.startActivity(android.content.Intent(ctx, LauncherSettingsActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/**
 * Xfce's Desktop settings, Background tab: the distribution's own wallpapers to pick from (Kali's dragons and the rest), a picture of the person's own,
 * and how dark the wallpaper is. Each look keeps its own choice.
 */
@Composable
private fun LinuxDeskPage(look: String, d: Distro, ink: Color, dim: Color) {
    val ctx = LocalContext.current
    val sel = LauncherPrefs.wallIndex(look)
    val own = LauncherPrefs.wallFile.isNotEmpty() || LauncherPrefs.wallFileLand.isNotEmpty()
    androidx.compose.runtime.LaunchedEffect(look) { for (i in 0 until LinuxWalls.count(look)) LinuxWalls.ensure(ctx, look, i, wide = false) }
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) Thread {
            runCatching {
                val out = java.io.File(ctx.filesDir, "launcher_custom_wall_" + System.currentTimeMillis() + ".img")
                ctx.contentResolver.openInputStream(uri)?.use { i -> out.outputStream().use { o -> i.copyTo(o) } }
                val prev = LauncherPrefs.wallFile
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    LauncherPrefs.wallFile = out.path; LauncherPrefs.wallFileLand = ""; LauncherPrefs.setLx(ctx, "sky.wall", false); LauncherPrefs.save(ctx); PhoneWall.sync(ctx, look)
                    if (prev.contains("launcher_custom_wall_") && prev != out.path) runCatching { java.io.File(prev).delete() }
                }
            }
        }.start()
    }
    fun choose(i: Int) { LauncherPrefs.setWallIndex(look, i); LauncherPrefs.wallFileLand = ""; LauncherPrefs.save(ctx); PhoneWall.sync(ctx, look) }

    // the size of the desktop's icons
    Text(tr("Icon size", "Simge boyutu"), color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    Row(Modifier.padding(top = 6.dp, bottom = 14.dp)) {
        listOf(36 to tr("Small", "Küçük"), 48 to tr("Medium", "Orta"), 60 to tr("Large", "Büyük"), 76 to tr("Extra large", "Çok büyük")).forEach { (v, n) ->
            Box(Modifier.padding(end = 6.dp).clip(RoundedCornerShape(6.dp)).background(if (LauncherPrefs.iconDp == v) d.accent else (if (d == Distro.KALI && lxXfce(d)) xfButton() else Color(0xFF2E3138))).clickable { LauncherPrefs.iconDp = v; LauncherPrefs.save(ctx) }
                .padding(horizontal = 12.dp, vertical = 7.dp)) { Text(n, color = ink, fontSize = 13.sp) }
        }
    }
    Text(tr("Background", "Arka plan"), color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    Text(d.en, color = dim, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp, bottom = 8.dp))
    // the live one: space
    Box(Modifier.fillMaxWidth().padding(bottom = 8.dp).height(110.dp).clip(RoundedCornerShape(6.dp)).then(if (SpaceKit.wall()) Modifier.border(3.dp, d.accent, RoundedCornerShape(6.dp)) else Modifier).clickable { LauncherPrefs.setLx(ctx, "sky.wall", true) }) { SpacePicture() }
    (0 until LinuxWalls.count(look)).chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { i ->
                val bmp = remember(look, i, LinuxWalls.rev) { LinuxWalls.bitmap(ctx, look, false, 300, i) }
                val on = !own && !SpaceKit.wall() && i == sel
                Box(Modifier.weight(1f).height(150.dp).clip(RoundedCornerShape(6.dp)).background(d.fallback)
                    .then(if (on) Modifier.border(3.dp, d.accent, RoundedCornerShape(6.dp)) else Modifier).clickable { choose(i) }) {
                    if (bmp != null) androidx.compose.foundation.Image(bmp, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                }
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.padding(end = 6.dp).clip(RoundedCornerShape(6.dp)).background(if (own) d.accent else (if (d == Distro.KALI && lxXfce(d)) xfButton() else Color(0xFF2E3138))).clickable { pick.launch("image/*") }
            .padding(horizontal = 12.dp, vertical = 7.dp)) { Text(tr("Own picture…", "Kendi resmin…"), color = ink, fontSize = 13.sp) }
        if (own) Box(Modifier.clip(RoundedCornerShape(6.dp)).background((if (d == Distro.KALI && lxXfce(d)) xfButton() else Color(0xFF2E3138))).clickable { choose(sel) }
            .padding(horizontal = 12.dp, vertical = 7.dp)) { Text(tr("Back to the distribution's", "Dağıtımınkine dön"), color = ink, fontSize = 13.sp) }
    }
    Text("${tr("Darken", "Karart")}: ${LauncherPrefs.wallDim}%", color = dim, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
    androidx.compose.material3.Slider(LauncherPrefs.wallDim / 70f, { LauncherPrefs.wallDim = (it * 70).toInt() }, onValueChangeFinished = { LauncherPrefs.save(ctx) },
        colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = d.accent, activeTrackColor = d.accent))
}
