@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.umutk.pulse.extras.launcher

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr

/*
 * What every Linux desktop of the launcher shares (Kali, Debian, Ubuntu, Mint): the workspaces, the desktop's own menu (a long press or a right click on the
 * wallpaper), the window menu of the title bars, and the switcher on the panels. Each distribution keeps only its own look: its colours, its panel and its menu.
 */

/** The setting that keeps each distribution's desktop. */
private fun deskKey(d: Distro) = when (d) { Distro.KALI -> "kaliDesk"; Distro.DEBIAN -> "debianDesk"; Distro.UBUNTU -> "ubuntuDesk"; Distro.MINT -> "mintDesk" }

/** The desktops each distribution ships as editions, its own default first: Kali Xfce or KDE Plasma, Debian GNOME or Xfce, Ubuntu GNOME or Xubuntu, Mint Cinnamon or Xfce. */
internal fun lxDesks(d: Distro): List<Pair<String, String>> = when (d) {
    Distro.KALI -> listOf("xfce" to "Xfce", "kde" to "KDE Plasma", "e17" to "Enlightenment")
    Distro.DEBIAN -> listOf("gnome" to "GNOME", "xfce" to "Xfce", "classic" to tr("Xfce, one panel", "Xfce, tek panel"))
    Distro.UBUNTU -> listOf("gnome" to "GNOME", "xfce" to "Xfce (Xubuntu)")
    Distro.MINT -> listOf("cinnamon" to "Cinnamon", "xfce" to "Xfce")
}

/** The desktop a Linux look shows now. */
internal fun lxDesk(d: Distro): String = LauncherPrefs.lxStr(deskKey(d), lxDesks(d).first().first)
internal fun setLxDesk(ctx: android.content.Context, d: Distro, v: String) = LauncherPrefs.setLx(ctx, deskKey(d), v)

/**
 * Whether a look shows the full Xfce desktop Kali brought (the top panel in default.xml's order, the Whisker menu, the bottom dock, the directory menu,
 * the CPU graph): Kali's default, Debian's, and the Xfce editions of Ubuntu and Mint, each in its own colours and logo.
 */
internal fun lxXfce(d: Distro) = lxDesk(d) == "xfce"
internal fun lxXfce(lookId: String) = lookId in LINUX_LOOKS && lxXfce(distro(lookId))

/** Kali's desktop: Xfce (Kali's default since 2019.4, the top panel, the Whisker menu, the bottom dock) or KDE Plasma (the panel at the foot, Kickoff). */
internal fun kaliXfce() = lxXfce(Distro.KALI)

/** The Xfce bottom dock (Show Desktop, the terminal, the files, the browser, the app finder, the home folder): on unless turned off. */
internal fun linuxDockOn(lookId: String) = !RingBar.on(lookId) && !FloatBar.on(lookId) && lxXfce(lookId) && LauncherPrefs.lxOn("dock", true) && LauncherPrefs.dockShown

/** The room the bottom dock takes. */
internal fun linuxDockH(lookId: String): Dp = if (FloatBar.on(lookId)) FloatBar.height else if (RingBar.on(lookId)) (if (DesktopWindows.list.any { it.max && !it.min }) 0.dp else RingBar.height + RingBar.lift().dp) else if (linuxDockOn(lookId)) 54.dp else 0.dp

/** The workspaces of the Linux desktops: each window lives on one, the panels show the one in view, and the desktop menu or Ctrl+Alt+arrows go to another. */
object LinuxDesk {
    /** The workspace in view, from 0. */
    var ws by mutableIntStateOf(0)
    /** The desktop menu is open (where the finger or the pointer was: LauncherSession.pressAt). */
    var deskMenu by mutableStateOf(false)
    /** The window whose window menu is open (the title bar held or right-clicked). */
    var winMenu by mutableStateOf<DWin?>(null)
    /** The picture picker of the desktop is open. */
    var wallPick by mutableStateOf(false)

    fun count() = LauncherPrefs.lxInt("ws", 4).coerceIn(1, 8)
    /** When and which way the last switch went (the windows of Plasma slide in from there). */
    var movedAt = 0L; var movedDir = 0
    fun go(i: Int) { val n = count(); val to = ((i % n) + n) % n; if (to != ws) { movedAt = android.os.SystemClock.uptimeMillis(); movedDir = if (i > ws) 1 else -1 }; ws = to }
    /** Whether [w] is on the workspace in view; the Windows looks have one desktop, every window shows. */
    fun shows(w: DWin, lookId: String) = lookId !in LINUX_LOOKS || w.stick || w.ws == ws
    fun moveTo(w: DWin, i: Int) { w.ws = i.coerceIn(0, count() - 1) }
    fun front(lookId: String): DWin? = DesktopWindows.list.filter { !it.min && shows(it, lookId) }.maxByOrNull { it.z }
    /** Show Desktop: every window of this workspace is minimised; a second press brings them back. */
    fun showDesktop(lookId: String) {
        val here = DesktopWindows.list.filter { shows(it, lookId) }
        if (here.any { !it.min }) here.forEach { it.min = true } else here.forEach { it.min = false }
    }
    fun setCount(c: android.content.Context, n: Int) {
        val k = n.coerceIn(1, 8)
        LauncherPrefs.setLx(c, "ws", k)
        DesktopWindows.list.forEach { if (it.ws >= k) it.ws = k - 1 }
        if (ws >= k) ws = k - 1
    }
}

/** A swipe across the empty desktop goes to the workspace beside it. */
internal fun Modifier.workspaceSwipe(): Modifier = this.then(Modifier.pointerInput(Unit) {
    var sum = 0f
    detectHorizontalDragGestures(onDragStart = { sum = 0f }, onDragEnd = {
        val lim = 110.dp.toPx()
        if (sum < -lim) LinuxDesk.go(LinuxDesk.ws + 1) else if (sum > lim) LinuxDesk.go(LinuxDesk.ws - 1)
        sum = 0f
    }) { _, dx -> sum += dx }
})

/** The mouse wheel over a panel's switcher moves through the workspaces, as on Xfce. */
internal fun Modifier.wheelWorkspaces(): Modifier = this.then(Modifier.pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val e = awaitPointerEvent()
            if (e.type == PointerEventType.Scroll) {
                val dy = e.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                if (dy > 0f) LinuxDesk.go(LinuxDesk.ws + 1) else if (dy < 0f) LinuxDesk.go(LinuxDesk.ws - 1)
                e.changes.forEach { it.consume() }
            }
        }
    }
})

/**
 * The workspace switcher of a panel: a small box for each workspace with the windows on it drawn as little frames ([numbers]: the number inside, as Kali's
 * Xfce panel shows it). A tap goes there, the wheel goes through them.
 */
@Composable
internal fun LinuxPager(d: Distro, numbers: Boolean, cellW: Dp = 26.dp, cellH: Dp = 18.dp) {
    val cfg = LocalConfiguration.current
    val sw = cfg.screenWidthDp.toFloat().coerceAtLeast(1f); val sh = cfg.screenHeightDp.toFloat().coerceAtLeast(1f)
    Row(Modifier.wheelWorkspaces().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        (0 until LinuxDesk.count()).forEach { i ->
            val on = i == LinuxDesk.ws
            Box(Modifier.padding(horizontal = 1.dp).size(cellW, cellH).clip(RoundedCornerShape(2.dp))
                .background(if (on) d.accent.copy(alpha = .38f) else Color(0x22FFFFFF)).border(1.dp, if (on) d.accent else Color(0x44FFFFFF), RoundedCornerShape(2.dp))
                .clickable { LinuxDesk.go(i) }, contentAlignment = Alignment.Center) {
                val wins = DesktopWindows.list.filter { it.ws == i && !it.min }
                Canvas(Modifier.fillMaxSize()) {
                    wins.forEach { w ->
                        val fx = if (w.max) 0f else (w.x / sw).coerceIn(0f, .9f)
                        val fy = if (w.max) 0f else (w.y / sh).coerceIn(0f, .9f)
                        val fw = if (w.max) 1f else (if (w.wDp > 0f) w.wDp / sw else .6f).coerceIn(.15f, 1f)
                        val fh = if (w.max) 1f else (if (w.hDp in 1f..9999f) w.hDp / sh else .5f).coerceIn(.15f, 1f)
                        drawRect(Color(0x66FFFFFF), Offset(fx * size.width, fy * size.height), androidx.compose.ui.geometry.Size(fw * size.width, fh * size.height),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f))
                    }
                }
                if (numbers) Text("${i + 1}", color = if (on) Color.White else d.sub, fontSize = 10.sp, fontWeight = if (on) FontWeight.Bold else null)
            }
        }
    }
}

// ---------------------------------------------------------------- menus

/** Places a menu at a point of the screen: right and below it, or flipped to the left and up where there is no room (as a GTK menu). */
private class AtPoint(val x: Int, val y: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val px = if (x + popupContentSize.width <= windowSize.width) x else (x - popupContentSize.width).coerceAtLeast(0)
        val py = if (y + popupContentSize.height <= windowSize.height) y else (windowSize.height - popupContentSize.height).coerceAtLeast(0)
        return IntOffset(px, py)
    }
}

private fun lxDistro(): Distro = distro(LauncherPrefs.look.takeIf { it in LINUX_LOOKS } ?: "kali")

/** A menu of the Linux desktops in the distribution's colours, at the place that was held or right-clicked. */
@Composable
internal fun LinuxMenu(onDismiss: () -> Unit, width: Dp = 250.dp, content: @Composable ColumnScope.() -> Unit) {
    val d = lxDistro()
    val at = LauncherSession.pressAt
    val mint = d == Distro.MINT
    val gnome = d == Distro.UBUNTU && ubuntuGnome()
    val radius = if (gnome) 14.dp else if (d == Distro.UBUNTU) 10.dp else if (d == Distro.DEBIAN && debGnome()) 12.dp else 4.dp
    Popup(popupPositionProvider = remember(at) { AtPoint(at.x.toInt(), at.y.toInt()) }, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        Column(Modifier.widthIn(min = 180.dp, max = width).shadow(10.dp, RoundedCornerShape(radius)).clip(RoundedCornerShape(radius)).background(if (gnome) Yaru.popover else if (mint) MintY.menu else d.panel.copy(alpha = 1f))
            .border(1.dp, if (Plasma.on(d.id)) Plasma.line else if (d == Distro.KALI) d.accent.copy(alpha = .45f) else if (mint) MintY.line else Color(0x33FFFFFF), RoundedCornerShape(radius))
            .verticalScroll(rememberScrollState()).padding(vertical = 4.dp, horizontal = if (gnome) 6.dp else 0.dp), content = content)
    }
}

/** A row of a Linux menu: its picture, the words, the shortcut at the right, an arrow for a sub-menu (it opens under the row), a tick. */
@Composable
internal fun LxItem(icon: String?, label: String, keys: String = "", more: Boolean = false, open: Boolean = false, checked: Boolean = false, enabled: Boolean = true, flat: String? = null, onClick: () -> Unit) {
    val d = lxDistro()
    val ink = if (enabled) d.text else d.sub.copy(alpha = .6f)
    if (d == Distro.UBUNTU && ubuntuGnome()) {
        // GNOME's popover menu: words only, a rounded shade on the row, the tick and the arrow at the right
        Row(Modifier.fillMaxWidth().height(36.dp).clip(RoundedCornerShape(8.dp)).background(if (open) Color(0x1FFFFFFF) else Color.Transparent).clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = if (enabled) Yaru.text else Yaru.sub.copy(alpha = .5f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (keys.isNotEmpty()) Text(keys, color = Yaru.sub, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(start = 10.dp))
            if (checked) PIcon("check", Yaru.text, 16.dp)
            if (more) PIcon(if (open) "chevron" else "forward", Yaru.sub, 13.dp)
        }
        return
    }
    Row(Modifier.fillMaxWidth().then(if (Plasma.on(d.id)) Modifier.padding(horizontal = 4.dp).height(32.dp).plasmaPick(open) else Modifier.height(34.dp).background(if (open) d.accent.copy(alpha = .3f) else Color.Transparent)).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(26.dp), contentAlignment = Alignment.CenterStart) {
            when {
                checked -> PIcon("check", d.accent, 16.dp)
                flat != null && FlatRemix.bitmap(LocalContext.current, flat) != null -> FlatRemixIcon(flat, 18.dp)
                icon != null -> PIcon(icon, ink, 16.dp)
            }
        }
        Text(label, color = ink, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (keys.isNotEmpty()) Text(keys, color = d.sub, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(start = 10.dp))
        if (more) PIcon(if (open) "chevron" else "forward", d.sub, 13.dp)
    }
}

@Composable
internal fun LxSep() { Box(Modifier.padding(vertical = 3.dp).fillMaxWidth().height(1.dp).background(Color(0x22FFFFFF))) }

/** The rows of a sub-menu, set in under its row. */
@Composable
internal fun LxSub(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Color(0x1AFFFFFF)).padding(start = 12.dp), content = content)
}

/**
 * The desktop's menu (xfdesktop's, the same on every distribution here): open a terminal or the home folder, the applications, the workspaces, Show Desktop,
 * the wallpaper, widgets, the settings, the other distributions and (on Kali) Xfce or Plasma.
 */
@Composable
internal fun LinuxDesktopMenu(lookId: String, onClose: () -> Unit) {
    if (lookId == "linuxmint" && !lxXfce(lookId)) { MintDesktopMenu(onClose); return }
    if (ubuntuGnome(lookId)) { UbuntuDesktopMenu(lookId, onClose); return }
    if (isDebGnome(lookId)) { DebianDeskMenu(onClose); return }
    if (Plasma.on(lookId)) { PlasmaDesktopMenu(lookId, onClose); return }
    if (E17.on(lookId)) { LaunchedEffect(Unit) { onClose(); E17.menu(LauncherSession.pressAt) }; return }
    val ctx = LocalContext.current
    var sub by remember { mutableStateOf("") }
    fun toggle(k: String) { sub = if (sub == k) "" else k }
    val apps = remember(lookId, LauncherPrefs.lx) { LinuxApps.of(lookId) }
    LinuxMenu(onClose) {
        LxItem("terminal", tr("Open Terminal Here", "Uçbirimi burada aç"), "Ctrl+Alt+T", flat = "terminal") { onClose(); openDesktopItem(ctx, "pulse:x:page:terminal", lookId) }
        LxItem("folder", tr("Open Home Folder", "Ev klasörünü aç"), flat = "home") { onClose(); openDesktopItem(ctx, "pulse:x:page:filestabs", lookId) }
        LxSep()
        LxItem("apps", tr("Applications", "Uygulamalar"), more = true, open = sub == "apps", flat = if (lookId == "kali") "kali" else null) { toggle("apps") }
        if (sub == "apps") LxSub {
            apps.forEach { a -> LxItem(a.icon, tr(a.en, a.trName), flat = FlatRemix.keyOf("pulse:x:" + a.route)) { onClose(); openDesktopItem(ctx, "pulse:x:" + a.route, lookId) } }
            LxItem("apps", tr("All Applications", "Tüm uygulamalar"), "Alt+F1") { onClose(); LauncherSession.startOpen = true }
        }
        LxItem("apps", tr("Workspaces", "Çalışma alanları"), more = true, open = sub == "ws") { toggle("ws") }
        if (sub == "ws") LxSub {
            (0 until LinuxDesk.count()).forEach { i -> LxItem(null, tr("Workspace ${i + 1}", "Çalışma alanı ${i + 1}"), "Ctrl+F${i + 1}".takeIf { i < 4 }.orEmpty(), checked = i == LinuxDesk.ws) { onClose(); LinuxDesk.go(i) } }
            LxSep()
            LxItem("add", tr("Add Workspace", "Çalışma alanı ekle"), enabled = LinuxDesk.count() < 8) { LinuxDesk.setCount(ctx, LinuxDesk.count() + 1) }
            LxItem("close", tr("Remove Last Workspace", "Son çalışma alanını kaldır"), enabled = LinuxDesk.count() > 1) { LinuxDesk.setCount(ctx, LinuxDesk.count() - 1) }
        }
        LxItem("home", tr("Show Desktop", "Masaüstünü göster"), "Ctrl+Alt+D") { onClose(); LinuxDesk.showDesktop(lookId) }
        LxSep()
        LxItem("plus", tr("Add apps to the desktop…", "Masaüstüne uygulama ekle…")) { onClose(); HomeSheetState.pickApp = true }
        LxItem("image", tr("Desktop Settings…", "Masaüstü ayarları…"), flat = "pictures") {
            onClose()
            if (LauncherPrefs.windowedApps) DesktopWindows.open("linux:settings:desk", tr("Desktop", "Masaüstü")) else LinuxDesk.wallPick = true
        }
        LxItem("tune", tr("Widgets…", "Pencere öğeleri…")) { onClose(); HomeSheetState.sheet = true }
        LxItem("palette", "Linux Mix") { onClose(); DesktopWindows.open("linux:mix", "Linux Mix") }
        LxItem("settings", tr("Settings Manager", "Ayarlar yöneticisi"), flat = "settings") { onClose(); openLinuxSettings(ctx, lookId) }
        LxItem("pointer", tr("Mouse and Touchpad…", "Fare ve dokunmatik yüzey…")) { onClose(); DesktopWindows.open("page:pointer", tr("Mouse and Touchpad", "Fare ve dokunmatik yüzey")) }
        if (lookId == "kali") LxItem("bird", tr("Desktop bird…", "Masaüstü kuşu…")) { onClose(); DesktopWindows.open("linux:settings:bird", tr("Desktop bird", "Masaüstü kuşu")) }
        LxItem("pointer", tr("Desktop assistant…", "Masaüstü asistanı…")) { onClose(); DesktopWindows.open("page:buddy", tr("Desktop assistant", "Masaüstü asistanı")) }
        LxSep()
        LxItem("sort", tr("Distribution", "Dağıtım"), more = true, open = sub == "distro") { toggle("distro") }
        if (sub == "distro") LxSub {
            Distro.values().forEach { x -> LxItem(null, x.en, checked = x.id == lookId && LinuxMix.of(lookId) == null) { onClose(); if (x.id != lookId) switchLauncherLook(ctx, x.id); LinuxMix.off(ctx) } }
        }
        val dd = distro(lookId)
        LxItem("tune", tr("Desktop Environment", "Masaüstü ortamı"), more = true, open = sub == "kde") { toggle("kde") }
        if (sub == "kde") LxSub {
            lxDesks(dd).forEach { (k, n) -> LxItem(null, n, checked = lxDesk(dd) == k) { onClose(); setLxDesk(ctx, dd, k) } }
            if (Plasma.on(lookId)) LxItem(null, tr("Panel…", "Panel…")) { onClose(); DesktopWindows.open("linux:settings:panel", "Panel") }
            if (lxXfce(dd)) LxItem(null, tr("Bottom Dock", "Alt dok"), checked = LauncherPrefs.lxOn("dock", true)) { LauncherPrefs.setLx(ctx, "dock", !LauncherPrefs.lxOn("dock", true)) }
        }
        LxSep()
        LxItem("lock", tr("Lock Screen", "Ekranı kilitle"), "Ctrl+Alt+L") { onClose(); LauncherSession.lockOpen = true }
    }
}

/** xfwm4's window menu (the title bar held, right-clicked, or the button at its left): minimise, maximise, always on top, another workspace, close. */
@Composable
internal fun LinuxWindowMenu(w: DWin, onClose: () -> Unit) {
    if (Plasma.on(LauncherPrefs.look)) { PlasmaWindowMenu(w, onClose); return }
    var sub by remember { mutableStateOf(false) }
    LinuxMenu(onClose, 240.dp) {
        LxItem(null, tr("Minimize", "Simge durumuna küçült"), "Alt+F9") { onClose(); DesktopWindows.minimize(w) }
        LxItem(null, if (w.max) tr("Unmaximize", "Önceki boyut") else tr("Maximize", "Ekranı kapla"), "Alt+F10") { onClose(); w.max = !w.max }
        LxItem(null, tr("Shade", "Topla"), checked = w.shade) { onClose(); w.shade = !w.shade }
        LxItem(null, tr("Always on Visible Workspace", "Her zaman görünen çalışma alanında"), checked = w.stick) { onClose(); w.stick = !w.stick; w.ws = LinuxDesk.ws }
        LxItem(null, tr("Always on Top", "Her zaman üstte"), checked = w.above) { onClose(); w.above = !w.above; DesktopWindows.front(w) }
        if (LinuxDesk.count() > 1) {
            LxItem("forward", tr("Move to Another Workspace", "Başka çalışma alanına taşı"), more = true, open = sub) { sub = !sub }
            if (sub) LxSub {
                (0 until LinuxDesk.count()).forEach { i -> LxItem(null, if (LauncherPrefs.look == "kali") KaliConf.workspace(i) else tr("Workspace ${i + 1}", "Çalışma alanı ${i + 1}"), checked = i == w.ws, enabled = i != w.ws) { onClose(); LinuxDesk.moveTo(w, i) } }
            }
        }
        LxSep()
        LxItem("close", tr("Close", "Kapat"), "Alt+F4") { onClose(); DesktopWindows.close(w) }
    }
}

/** What the Linux desktops draw over everything else: the open desktop or window menu and the picture picker. */
@Composable
internal fun LinuxDeskOverlays(lookId: String) {
    val ctx = LocalContext.current
    PlasmaFlyouts(lookId)
    if (Plasma.on(lookId)) PlasmaRunner(lookId)
    DiscFlight(lookId)
    if (LinuxDesk.deskMenu) LinuxDesktopMenu(lookId) { LinuxDesk.deskMenu = false }
    LinuxDesk.winMenu?.let { w -> if (w in DesktopWindows.list) LinuxWindowMenu(w) { LinuxDesk.winMenu = null } else LinuxDesk.winMenu = null }
    if (LinuxDesk.wallPick) LinuxWallDialog(lookId, onDismiss = { LinuxDesk.wallPick = false }) { i -> LauncherPrefs.setWallIndex(lookId, i); LauncherPrefs.save(ctx); LinuxDesk.wallPick = false }
}

/** The Linux settings: Pulse's launcher settings until the Linux settings manager has its own window. */
internal fun openLinuxSettings(@Suppress("UNUSED_PARAMETER") ctx: android.content.Context, lookId: String) {
    DesktopWindows.open("linux:settings", if (lookId == "linuxmint" || Plasma.on(lookId)) tr("System Settings", "Sistem Ayarları") else if (ubuntuGnome(lookId)) tr("Settings", "Ayarlar") else tr("Settings Manager", "Ayarlar yöneticisi"))
}

// ---------------------------------------------------------------- Xfce (Kali's, and the other distributions' Xfce desktops)

/** The menu button's picture: Kali's own panel-menu picture, the other distributions' logos. */
@Composable
internal fun XfceMenuPicture(d: Distro, size: Dp) {
    // with the voice helper on, Kali's menu key is the helper's own dragon
    if (d == Distro.KALI && Holo.on("kali")) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.umutk.pulse.R.drawable.holo_dragon), null, Modifier.size(size), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFF38C8FF)))
    else if (d == Distro.KALI) KaliPicture("panel-menu.png", size) { DockPicture("kali", "apps", size, d) } else DockPicture(d.id, "apps", size, d)
}

/** An app's picture on an Xfce panel or dock: the Flat Remix one when the theme has it. */
@Composable
private fun DockPicture(key: String, fallback: String, size: Dp, d: Distro) {
    if (FlatRemix.bitmap(LocalContext.current, key) != null) FlatRemixIcon(key, size) else PIcon(fallback, d.text, size * .8f)
}

/**
 * Opens [url] (the browser's home page when null) in Pulse's own browser, in a window of the Linux desktop, as Firefox ESR opens on Kali; with the windows
 * turned off or in a build without the browser, the phone's browser opens it.
 */
internal fun openWebWindow(ctx: android.content.Context, url: String?, lookId: String = LauncherPrefs.look) {
    if (com.umutk.pulse.BuildConfig.APP_BROWSER && lookId in WINDOWED_LOOKS && LauncherPrefs.windowedApps) {
        if (url != null) com.umutk.pulse.extras.browser.BrowserNav.pendingUrl = url
        DesktopWindows.open("browser", if (lookId == "kali") "Firefox ESR" else tr("Web Browser", "Web Tarayıcısı"))
        return
    }
    if (com.umutk.pulse.BuildConfig.APP_BROWSER && url == null) { runCatching { ctx.startActivity(android.content.Intent(ctx, com.umutk.pulse.ExtraToolActivity::class.java).putExtra("route", "browser").putExtra("look", lookId).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }; return }
    runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url ?: "https://www.kali.org/")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** The web browser of the phone (Firefox, IronFox, Chrome ...): the first app that reads as one. */
private fun browserOf(state: LauncherState): LaunchApp? = state.apps.firstOrNull { FlatRemix.keyOf(it.pkg) == "browser" } ?: state.apps.firstOrNull { FlatRemix.keyOf(it.pkg) == "chrome" }

/**
 * Kali's Xfce top panel, in the order of Kali's own panel default.xml: the Whisker menu, Show Desktop, the directory menu, the launchers (editor, browser,
 * terminal with the root terminal), the numbered workspaces, the window buttons as icons; [KaliXfceTray] draws the right end.
 */
@Composable
internal fun androidx.compose.foundation.layout.RowScope.KaliXfcePanel(state: LauncherState, d: Distro, wide: Boolean) {
    // Kali's own Panel dialog takes items off and puts them back; the other distributions' panels are whole
    fun has(p: String) = d != Distro.KALI || KaliConf.item(p)
    val ctx = LocalContext.current
    @Composable fun Sep() = Box(Modifier.padding(horizontal = 3.dp).width(1.dp).fillMaxHeight(.55f).background(Color(0x2EFFFFFF)))
    // 1 the Whisker menu, with Kali's own panel-menu picture
    Box(Modifier.size(30.dp).clip(RoundedCornerShape(3.dp)).background(if (LauncherSession.startOpen) d.accent.copy(alpha = .45f) else Color.Transparent)
        .clickable { LauncherSession.startOpen = !LauncherSession.startOpen }, contentAlignment = Alignment.Center) { XfceMenuPicture(d, 22.dp) }
    Sep()
    @Composable fun Launch(key: String, fb: String, go: () -> Unit) {
        Box(Modifier.size(28.dp).clip(RoundedCornerShape(3.dp)).clickable(onClick = go), contentAlignment = Alignment.Center) { DockPicture(key, fb, 19.dp, d) }
    }
    // 2 Show Desktop, 3 the directory menu, then the launchers: editor, browser, terminal (a long press offers the root terminal, as Kali's dropdown does)
    if (has("showdesktop")) Box(Modifier.size(28.dp).clip(RoundedCornerShape(3.dp)).clickable { LinuxDesk.showDesktop(d.id) }, contentAlignment = Alignment.Center) { KaliPicture("panel/user-desktop.png", 18.dp) { PIcon("home", d.text, 15.dp) } }
    var dirs by remember { mutableStateOf(false) }
    if (has("directorymenu")) Box(Modifier.size(28.dp).clip(RoundedCornerShape(3.dp)).background(if (dirs) d.accent.copy(alpha = .35f) else Color.Transparent).clickable { dirs = true }, contentAlignment = Alignment.Center) { DockPicture("filemanager", "folder", 19.dp, d) }
    if (dirs) KaliDirectoryMenu(d) { dirs = false }
    if (wide) {
        if (has("editor")) Launch("editor", "notes") { openDesktopItem(ctx, "pulse:x:linux:edit", d.id) }
        if (has("browser")) Launch("browser", "globe") { if (com.umutk.pulse.BuildConfig.APP_BROWSER) openWebWindow(ctx, null, d.id) else browserOf(state)?.let { b -> state.open(b) } }
    }
    var rootMenu by remember { mutableStateOf(false) }
    if (has("terminal")) Box(Modifier.size(28.dp).clip(RoundedCornerShape(3.dp)).combinedClickable(onLongClick = { rootMenu = true }) { openDesktopItem(ctx, "pulse:x:page:terminal", d.id) }, contentAlignment = Alignment.Center) {
        DockPicture("terminal", "terminal", 19.dp, d)
    }
    if (rootMenu) LinuxMenu({ rootMenu = false }, 220.dp) {
        LxItem("terminal", "Terminal Emulator") { rootMenu = false; openDesktopItem(ctx, "pulse:x:page:terminal", d.id) }
        LxItem("lock", tr("Root Terminal Emulator", "Root Uçbirim Öykünücüsü")) { rootMenu = false; com.umutk.pulse.features.TermSession.asRoot = true; openDesktopItem(ctx, "pulse:x:page:terminal", d.id) }
    }
    Sep()
    // 4 the workspaces as numbered buttons (miniature view off), 5 the window buttons as icons, grouped
    if (has("pager")) { LinuxPager(d, numbers = true, cellW = 22.dp, cellH = 20.dp); Sep() }
    if (has("tasklist")) KaliTaskList(d, Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
}

/** Xfce's Directory Menu plugin: the home folder and its usual folders, each opening in the file manager, and the home folder in a terminal. */
@Composable
private fun KaliDirectoryMenu(d: Distro, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val home = android.os.Environment.getExternalStorageDirectory()
    LinuxMenu(onClose, 230.dp) {
        fun open(f: java.io.File) { onClose(); com.umutk.pulse.features.ExNav.lastHere = f.path; openDesktopItem(ctx, "pulse:x:page:filestabs", d.id) }
        LxItem("home", tr("Home", "Ev")) { open(home) }
        LxSep()
        listOf("Desktop" to "Masaüstü", "Documents" to "Belgeler", "Download" to "İndirilenler", "Music" to "Müzik", "Pictures" to "Resimler", "Movies" to "Videolar")
            .forEach { (en, trn) -> val f = java.io.File(home, en); if (f.isDirectory) LxItem("folder", tr(en, trn)) { open(f) } }
        LxSep()
        LxItem("terminal", tr("Open in Terminal", "Uçbirimde Aç")) { onClose(); openDesktopItem(ctx, "pulse:x:page:terminal", d.id) }
    }
}

/** Kali's task list: the open windows of this workspace as icon buttons only (show-labels off), the one in front lit up. */
@Composable
private fun KaliTaskList(d: Distro, modifier: Modifier) {
    val list = DesktopWindows.list.filter { it.stick || it.ws == LinuxDesk.ws }
    val topZ = list.filter { !it.min }.maxOfOrNull { it.z }
    val labels = d == Distro.KALI && KaliConf.on("xfce4-panel/plugins/tasklist/show-labels"); val group = d != Distro.KALI || KaliConf.on("xfce4-panel/plugins/tasklist/grouping")
    Row(modifier.fillMaxHeight().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
        // grouped: one button for each app, its windows cycle on taps
        list.groupBy { if (group) it.start else it.id.toString() }.values.forEach { ws ->
            val start = ws.first().start
            val front = ws.any { !it.min && it.z == topZ }
            Box(Modifier.fillMaxHeight().width(if (labels) 130.dp else 34.dp).then(if (SpaceKit.bar(d.id)) Modifier.spacePad(front) else Modifier.background(if (front) Color(0x24FFFFFF) else Color.Transparent))
                .clickable {
                    val w = if (front) ws.first { it.z == topZ } else ws.maxBy { it.z }
                    if (front && ws.size == 1) DesktopWindows.minimize(w) else { val next = if (front) ws[(ws.indexOf(w) + 1) % ws.size] else w; next.min = false; DesktopWindows.front(next) }
                }, contentAlignment = Alignment.Center) {
                val key = FlatRemix.keyOf("pulse:x:$start")
                if (labels) Text(ws.first().title, color = d.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth().padding(start = 30.dp, end = 6.dp))
                Box((if (labels) Modifier.align(Alignment.CenterStart).padding(start = 5.dp) else Modifier).size(20.dp), contentAlignment = Alignment.Center) {
                    if (key != null) FlatRemixIcon(key, 20.dp) else Text(ws.first().title.take(1).uppercase(), color = d.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                if (ws.size > 1) Text("${ws.size}", color = d.text, fontSize = 8.sp, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 3.dp, bottom = 2.dp))
                if (front) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp).background(d.accent))
            }
        }
    }
}

/** A picture of Kali's own artwork (assets/kali), or [fallback] when it can't be read. */
@Composable
internal fun KaliPicture(path: String, size: Dp, fallback: @Composable () -> Unit) {
    // the menu button and the user's picture carry the mix's logo
    if (path == "panel-menu.png" || path == "kde-start.png") LinuxMix.of("kali")?.let { m -> if (m.id != "kali") { MixLogo("kali", size, fallback); return } }
    val b = KaliArt.bitmap(LocalContext.current, path)
    if (b != null) androidx.compose.foundation.Image(b, null, Modifier.size(size), filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium) else fallback()
}

/**
 * The right end of Kali's panel, in the order of its default.xml: the CPU graph (blue, cyan load), the tray, the VPN address (only with a tunnel up),
 * sound, notifications, power, the clock, then Lock Screen and Log Out.
 */
@Composable
internal fun KaliXfceTray(d: Distro, wide: Boolean) {
    fun has(p: String) = d != Distro.KALI || KaliConf.item(p)
    val ctx = LocalContext.current
    var load by remember { mutableStateOf(List(24) { 0f }) }
    var vpn by remember { mutableStateOf<String?>(null) }
    var bat by remember { mutableIntStateOf(100) }
    var charging by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedVisible(Unit) {
        while (true) {
            val f = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { cpuFreqs().average().toFloat() }.getOrDefault(0f) }
            load = (load + f).takeLast(24)
            vpn = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { java.net.NetworkInterface.getNetworkInterfaces()?.toList().orEmpty().filter { it.isUp && (it.name.startsWith("tun") || it.name.startsWith("wg") || it.name.startsWith("ppp")) }
                    .flatMap { it.inetAddresses.toList() }.firstOrNull { it is java.net.Inet4Address }?.hostAddress }.getOrNull()
            }
            val bm = ctx.getSystemService(android.content.Context.BATTERY_SERVICE) as android.os.BatteryManager
            bat = bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY); charging = android.os.Build.VERSION.SDK_INT >= 23 && bm.isCharging
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(if ("%S" in KaliConf.str("xfce4-panel/plugins/clock/digital-time-format")) 1_000L else 2_000L)
        }
    }
    // xfce4-cpugraph: the load as bars, Kali's blue at the bottom, cyan at the top; the space taskbar has its dials there
    if (SpaceKit.bar(d.id)) SpaceDials(d, wide, SpaceKit.barHeight(d.id, 30.dp)) else if (has("cpugraph")) Canvas(Modifier.padding(horizontal = 4.dp).size(28.dp, 20.dp).background(Color(0xFF1A1C22)).border(1.dp, Color(0x33FFFFFF))) {
        val w = size.width / load.size
        load.forEachIndexed { i, v ->
            val h = size.height * v.coerceIn(0f, 1f)
            drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF00FFE0), Color(0xFF2777FF)), size.height - h, size.height),
                Offset(i * w, size.height - h), androidx.compose.ui.geometry.Size(w, h))
        }
    }
    @Composable fun Icon(path: String, fb: String, onClick: () -> Unit) {
        Box(Modifier.size(26.dp).clip(RoundedCornerShape(3.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) { KaliPicture(path, 16.dp) { PIcon(fb, d.text, 14.dp) } }
    }
    val cm = remember { ctx.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager }
    val caps = runCatching { cm.getNetworkCapabilities(cm.activeNetwork) }.getOrNull()
    val net = when {
        caps == null -> "panel/network-wireless-signal-none.png"
        caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) -> "panel/network-wired.png"
        else -> "panel/network-wireless-signal-excellent.png"
    }
    if (has("systray")) Icon(net, "wifi") { LauncherSession.quickOpen = !LauncherSession.quickOpen }
    if (vpn != null && has("genmon")) Row(Modifier.clip(RoundedCornerShape(3.dp)).clickable {
            (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("VPN IP", vpn))
        }.padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        KaliPicture("panel/network-vpn.png", 15.dp) { PIcon("lock", d.text, 13.dp) }
        Text(vpn ?: "", color = d.text, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(start = 3.dp))
    }
    if (has("pulseaudio")) Icon("panel/audio-volume-high.png", "volume") { LauncherSession.quickOpen = !LauncherSession.quickOpen }
    if (has("notification-plugin")) Icon("panel/notification-active.png", "bell") { openDesktopItem(ctx, "pulse:x:linux:notify", d.id) }
    val batKey = when { bat >= 80 -> "full"; bat >= 40 -> "good"; bat >= 15 -> "low"; else -> "caution" }
    if (has("power-manager-plugin")) Icon("panel/battery-$batKey${if (charging && batKey != "caution") "-charging" else ""}.png", "battery") { LauncherSession.quickOpen = !LauncherSession.quickOpen }
    if (d == Distro.KALI && KaliConf.str("xfce4-power-manager/show-panel-label") == "1") Text("$bat%", color = d.text, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(end = 3.dp))
    val t = if (d == Distro.KALI && (LauncherPrefs.clock24 || KaliConf.changed("xfce4-panel/plugins/clock/digital-time-format"))) KaliConf.clock(now)
        else java.text.SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm" else "h:mm a", java.util.Locale.getDefault()).format(java.util.Date(now))
    if (has("clock")) Text(t, color = d.text, fontSize = 13.sp, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(3.dp)).clickable { LauncherSession.clockOpen = !LauncherSession.clockOpen }.padding(horizontal = 6.dp, vertical = 3.dp))
    Box(Modifier.padding(horizontal = 3.dp).width(1.dp).fillMaxHeight(.55f).background(Color(0x2EFFFFFF)))
    // the Action Buttons plugin: Lock Screen and Log Out
    if (has("actions")) Icon("panel/system-lock-screen.png", "lock") { LauncherSession.lockOpen = true }
    if (has("actions")) PowerClick(onDone = {}, modifier = Modifier.size(26.dp)) { KaliPicture("panel/system-log-out.png", 16.dp) { PIcon("power", d.text, 14.dp) } }
    Spacer(Modifier.width(2.dp))
}

/** Kali Xfce's bottom dock: Show Desktop, the terminal, the files, the browser, the app finder and the home folder, in a strip in the middle. */
@Composable
internal fun KaliXfceDock(state: LauncherState, lookId: String, modifier: Modifier) {
    val ctx = LocalContext.current
    val d = distro(lookId)
    Box(modifier.fillMaxWidth().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) {
        Row(Modifier.padding(bottom = 4.dp).birdPlace("dock").height(48.dp).clip(RoundedCornerShape(6.dp)).then(if (SpaceKit.bar(lookId)) Modifier.spaceGlass(true, 6.dp) else Modifier.background(d.panel.copy(alpha = if (LauncherPrefs.linuxGlass) .7f else .94f)))
            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            @Composable fun Item(key: String, fb: String, go: () -> Unit) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(4.dp)).clickable(onClick = go), contentAlignment = Alignment.Center) { DockPicture(key, fb, 32.dp, d) }
            }
            Item("desktop", "home") { LinuxDesk.showDesktop(d.id) }
            Box(Modifier.padding(horizontal = 3.dp).width(1.dp).height(30.dp).background(Color(0x33FFFFFF)))
            Item("terminal", "terminal") { openDesktopItem(ctx, "pulse:x:page:terminal", d.id) }
            Item("filemanager", "folder") { openDesktopItem(ctx, "pulse:x:page:filestabs", d.id) }
            Item("browser", "globe") { if (com.umutk.pulse.BuildConfig.APP_BROWSER) openWebWindow(ctx, null, d.id) else browserOf(state)?.let { b -> state.open(b) } }
            Item("search", "search") { LauncherSession.startOpen = true }
            Box(Modifier.padding(horizontal = 3.dp).width(1.dp).height(30.dp).background(Color(0x33FFFFFF)))
            Item("home", "folder") { openDesktopItem(ctx, "pulse:x:page:filestabs", d.id) }
        }
    }
}
