package com.umutk.pulse.extras.launcher

import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.layout.layout
import com.umutk.pulse.Look
import com.umutk.pulse.tr
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LocalOpenTool
import com.umutk.pulse.LookHost
import com.umutk.pulse.PIcon
import com.umutk.pulse.SubScreen
import com.umutk.pulse.bevel

/** One open window of the desktop: where it is (in dp), whether it fills the screen, and which Pulse page it shows. */
class DWin(val id: Long, val title: String, val start: String, x0: Float, y0: Float, z0: Int) {
    var route by mutableStateOf(start)
    /** An extra app's own saved look, separate from the launcher/Pulse look. */
    var extraLook by mutableStateOf<String?>(null)
    var x by mutableFloatStateOf(x0)
    var y by mutableFloatStateOf(y0)
    var max by mutableStateOf(false)
    /** Where the window stood before it was snapped to a half of the screen (x, y, width, height in dp), so Win+Down or a drag puts it back. */
    var restore: FloatArray? = null
    /** A tool that draws its own top bars over the glass (Windows 7 File Explorer) asks for a see-through body; the rest of the window is drawn by the tool. */
    var glass by mutableStateOf(false)
    var z by mutableIntStateOf(z0)
    /** Sent to the taskbar strip: hidden until its chip is tapped. */
    var min by mutableStateOf(false)
    /** Plasma's leaving animation: 1 it is being minimised, 2 closed. */
    var leave by mutableIntStateOf(0)
    /** Minimised by that animation: it comes back out of its button on the panel. */
    var fromTask = false
    /** Size in dp; 0 = the default share of the screen. Changed by the grip at the bottom right. */
    var wDp by mutableFloatStateOf(0f)
    var hDp by mutableFloatStateOf(0f)
    /** The progress of what the window is doing, shown on its taskbar button: 0..1, -1 while it is not known, null when nothing is going on. */
    var progress by mutableStateOf<Float?>(null)
    var pstate by mutableStateOf(com.umutk.pulse.ProgressState.Normal)
    /** The workspace of the Linux desktops the window is on (the Windows looks have one). */
    var ws by mutableIntStateOf(LinuxDesk.ws)
    /** Always on top (the Linux window menu): drawn over the other windows. */
    var above by mutableStateOf(false)
    /** xfwm's Shade (rolled up to its title bar) and Stick (on every workspace). */
    var shade by mutableStateOf(false)
    var stick by mutableStateOf(false)
}

/** The window the page is in (null outside the desktop's windows). */
val LocalDesktopWin = androidx.compose.runtime.compositionLocalOf<DWin?> { null }

/** Tells the window's taskbar button how far what is going on in the window has come: [frac] null = not known. Does nothing outside the desktop's windows. */
@Composable
fun TaskbarProgress(frac: Float?, state: com.umutk.pulse.ProgressState = com.umutk.pulse.ProgressState.Normal) {
    val w = LocalDesktopWin.current ?: return
    androidx.compose.runtime.DisposableEffect(w, frac, state) { w.progress = frac ?: -1f; w.pstate = state; onDispose { w.progress = null } }
}

/** The windows of the Windows desktops: several at once, dragged by their title bars, the launcher behind them. */
object DesktopWindows {
    val list = mutableStateListOf<DWin>()
    /** Who to tell when a Properties window renamed or changed its file (the file window that opened it). */
    var propsChanged: ((String?) -> Unit)? = null
    private var seq = 0L
    private var top = 0

    fun open(route: String, title: String) {
        open(route, title, null)
    }
    fun open(route: String, title: String, extraLook: String?) {
        if (route == "messages") LauncherSession.msnTray = true
        list.filter { it.start == route }.maxByOrNull { it.z }?.let {
            // on a Linux desktop the window's own workspace comes into view, as when a window is picked on Xfce
            if (LauncherPrefs.look in LINUX_LOOKS && it.ws != LinuxDesk.ws) LinuxDesk.ws = it.ws
            it.min = false; it.extraLook = extraLook; front(it); return
        }
        val n = list.size % 6
        val before = list.filter { !it.min && it.start != "win:pc" }.maxByOrNull { it.z }
        list += DWin(++seq, title, route, 14f + n * 22f, 20f + n * 26f, ++top).apply { this.extraLook = extraLook }
        // the glass room: it comes up behind the one in front, looking out beside it
        if (before != null && Glass3d.on(LauncherPrefs.look) && Glass3d.behind()) before.z = ++top
    }
    /**
     * A small window at the bottom right, over the tray, like the messenger popup of the MSN years: [route] opens as usual, then it is made [wDp] x [hDp] and put by the
     * tray (above the taskbar). Held on to by its title bar it can still be moved.
     */
    fun openCompact(ctx: android.content.Context, route: String, title: String, wDp: Float, hDp: Float) {
        open(route, title)
        val w = list.firstOrNull { it.start == route } ?: return
        val dm = ctx.resources.displayMetrics
        val sw = dm.widthPixels / dm.density; val sh = dm.heightPixels / dm.density
        w.max = false; w.min = false
        w.wDp = wDp.coerceAtMost(sw - 16f); w.hDp = hDp.coerceAtMost(sh - 140f)
        w.x = (sw - w.wDp - 8f).coerceAtLeast(0f); w.y = (sh - w.hDp - 100f).coerceAtLeast(8f)
        front(w)
    }
    /** Snaps [w] to the left (-1) or right (1) half of an area [areaW] dp wide; the height is the whole area (the frame keeps it inside). */
    fun snap(w: DWin, side: Int, areaW: Float) {
        if (w.restore == null && !w.max) w.restore = floatArrayOf(w.x, w.y, w.wDp, w.hDp)
        w.max = false; w.min = false
        w.wDp = areaW / 2f; w.hDp = 10000f; w.y = 0f; w.x = if (side < 0) 0f else areaW / 2f
        front(w)
    }
    /** Puts a snapped window back where it was; true when it was snapped. */
    fun unsnap(w: DWin): Boolean {
        val r = w.restore ?: return false
        w.x = r[0]; w.y = r[1]; w.wDp = r[2]; w.hDp = r[3]; w.restore = null; w.max = false
        return true
    }
    /** One more press of Tab while Alt is held: opens the switcher on the next window, then goes on round. */
    fun altTabStep() {
        val n = list.size
        if (n < 2) return
        LauncherSession.altTabIdx = if (LauncherSession.altTabIdx < 0) 1 else (LauncherSession.altTabIdx + 1) % n
    }
    /** Alt let go: the window picked in the switcher comes to the front. */
    fun altTabCommit() {
        val i = LauncherSession.altTabIdx
        LauncherSession.altTabIdx = -1
        val w = list.toList().sortedByDescending { it.z }.getOrNull(i) ?: return
        w.min = false; front(w)
    }
    fun front(w: DWin) { if (w.z != top) w.z = ++top }
    /** On Plasma the window shrinks away first (the frame finishes it); a second call, or a window out of sight, goes at once. */
    private fun leaves(w: DWin, how: Int): Boolean {
        val l = LauncherPrefs.look
        if (!Plasma.anim(l) || w.min || w.leave != 0 || !LinuxDesk.shows(w, l) || AppWindows.isTask(w)) return false
        w.leave = how; return true
    }
    fun minimize(w: DWin) { if (!leaves(w, 1)) { w.leave = 0; w.min = true } }
    fun close(w: DWin) { if (!leaves(w, 2)) list.remove(w) }
}

/** Draws every open window over the desktop, the newest on top. [bottom] keeps them above the taskbar. */
@Composable
fun DesktopWindowLayer(lookId: String, bottom: Dp) {
    val skin = remember(lookId, lxXfce(lookId), E17.on(lookId), E17.theme(), isDebGnome(lookId), KaliConf.theme(), LinuxMix.of(lookId), LinuxMix.accentOf(lookId)) { frameSkin(lookId) }
    BoxWithConstraints(Modifier.fillMaxSize().padding(bottom = bottom)) {
        val dw = maxWidth.value; val dh = maxHeight.value; androidx.compose.runtime.SideEffect { DistroKit.areaW = dw; DistroKit.areaH = dh }
        if (Plasma.on(lookId)) PlasmaOverview(lookId)
        // the windows keep their place in the layout and are stacked by zIndex: moving a window's node to the end while a finger was on it
        // cancelled that touch, so a tap on a window behind did not always bring it up
        DesktopWindows.list.filter { !it.min && LinuxDesk.shows(it, lookId) && !AppWindows.isTask(it) }.forEach { w -> key(w.id) { DesktopWindowFrame(w, skin, lookId, maxWidth, maxHeight) } }
        // the phone's apps as the look's windows (drawn above the launcher, by the system and the frames over them)
        AppWindowsHost(lookId)
        // the minimised windows wait on the taskbar (TaskbarWindows); with the taskbar hidden they wait as small chips along the bottom
        TaskView()
        // the snap layouts panel and the snap assist (Windows looks)
        WinSnapLayer(lookId, maxWidth, maxHeight)
        val mins = DesktopWindows.list.filter { it.min && LinuxDesk.shows(it, lookId) }
        if (!LauncherPrefs.dockShown && mins.isNotEmpty()) Row(Modifier.align(Alignment.BottomStart).padding(start = 6.dp, bottom = 4.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            mins.forEach { w ->
                Row(Modifier.clip(RoundedCornerShape(skin.corner.coerceAtMost(8.dp))).background(skin.frame).clickable { w.min = false; DesktopWindows.front(w) }.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(w.title, color = skin.titleInk.takeIf { skin.kind != "7" && skin.kind != "xp" } ?: Color.White, fontSize = 12.sp, maxLines = 1)
                }
            }
        }
    }
}

/** Mica on Windows 11 and Aero glass on Windows 7: the frame and title let the desktop show through, the body stays opaque. */
private fun glass(skin: WinSkin, c: androidx.compose.ui.graphics.Color) = when (skin.kind) {
    "11" -> c.copy(alpha = .4f)
    "7" -> c.copy(alpha = .38f)
    // the Linux windows: solid dark grey unless the person turns on see-through panels and windows
    in LINUX_KINDS -> if (LauncherPrefs.linuxGlass) c.copy(alpha = .72f) else c.copy(alpha = 1f)
    else -> c
}

@Composable
private fun DesktopWindowFrame(w: DWin, skin: WinSkin, lookId: String, areaW: Dp, areaH: Dp) {
    val d = LocalDensity.current.density
    // the music player is a tall box, as Windows Media Player is: its width is taken from the screen and its height follows that width (it is not a stretched list)
    val fw = if (w.max) areaW else if (w.wDp > 0f) w.wDp.dp.coerceIn(160.dp, areaW) else if (w.start == "music") (areaW * .9f).coerceAtMost(360.dp) else if (w.start.startsWith("win:fun:")) (areaW * .82f).coerceAtMost(300.dp) else if (areaW > areaH) (areaW * .55f).coerceAtMost(660.dp) else if (areaW >= 600.dp) (areaW * .7f).coerceAtMost(640.dp) else (areaW - 36.dp).coerceAtMost(areaW * .88f)
    // a turned screen is wide and short: the window takes more of it, so a list of files shows more than a few rows
    val fh = if (w.max) areaH else if (w.hDp > 0f) w.hDp.dp.coerceIn(120.dp, areaH) else if (w.start == "music") (fw * 1.28f).coerceAtMost(areaH * .92f) else if (w.start.startsWith("win:fun:")) (areaH * .5f).coerceAtMost(320.dp) else areaH * (if (areaW > areaH) .8f else if (areaW >= 600.dp) .6f else .56f)
    val shape = RoundedCornerShape(if (w.max) 0.dp else skin.corner)
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val land = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val blurred = skin.kind == "11" || skin.kind == "7"
    val linux = skin.kind in LINUX_KINDS
    // the floating computer is all glass itself; the glass room's panes let the desktop through
    val crystal = w.start == "win:pc" && linux && VirtualPc.glass(); val g3 = !crystal && Glass3d.on(lookId); val pane = 1f - Glass3d.clear()
    var titleAt by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    // the real blur: the desktop picture, blurred, sits behind the see-through frame at the spot where the window is (Mica / Aero)
    val wall = remember(lookId, land, LauncherPrefs.wallFile, LauncherPrefs.wallFileLand, LauncherPrefs.wallIndex(lookId)) {
        if (blurred) launcherWallpaperBitmap(ctx, lookId, land) else null
    }
    // Plasma: a window grows in (or slides in with its workspace), shrinks away, and casts a shadow
    val plasma = Plasma.anim(lookId)
    val shown = remember(w.id) { androidx.compose.animation.core.Animatable(if (plasma) 0f else 1f) }
    // the overview: the window goes to its place among the others
    val viewing = PlasmaView.open(lookId)
    val view by androidx.compose.animation.core.animateFloatAsState(if (viewing) 1f else 0f, androidx.compose.animation.core.tween(if (plasma) 220 else 0), label = "view")
    val spot = if (view > 0f) PlasmaView.place(w, lookId, areaW.value, areaH.value, fw.value, fh.value) else Triple(0f, 0f, 1f)
    var home by remember(w.id) { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
    val kaliX = skin.kind == "xfce" && lookId == "kali"
    val inFront = (skin.kind != "kde" && !kaliX) || DesktopWindows.list.none { it !== w && !it.min && it.z > w.z && LinuxDesk.shows(it, lookId) }
    val slide = remember(w.id) { if (android.os.SystemClock.uptimeMillis() - LinuxDesk.movedAt < 400) LinuxDesk.movedDir else 0 }
    androidx.compose.runtime.LaunchedEffect(w.id, w.leave) {
        if (w.leave == 0) { if (shown.value < 1f) shown.animateTo(1f, androidx.compose.animation.core.tween(if (slide != 0) 240 else 190)); w.fromTask = false }
        else { val how = w.leave; shown.animateTo(0f, androidx.compose.animation.core.tween(130)); if (how == 2) DesktopWindows.list.remove(w) else { w.fromTask = true; w.min = true; w.leave = 0 } }
    }
    Box(
        Modifier.zIndex(w.z.toFloat() + if (w.above) 100_000f else 0f).offset(if (w.max) 0.dp else w.x.dp, if (w.max) 0.dp else w.y.dp).size(fw, if (w.shade && skin.kind in LINUX_KINDS) 32.dp else fh)
            .then(if (kaliX && !inFront && KaliConf.int("xfwm4/general/inactive_opacity") < 100) Modifier.graphicsLayer { alpha = KaliConf.int("xfwm4/general/inactive_opacity").coerceIn(20, 100) / 100f } else Modifier)
            .onGloballyPositioned { if (home == null || (view == 0f && w.leave == 0 && shown.value == 1f)) home = it.positionInRoot() }.then(if (plasma || view > 0f) Modifier.graphicsLayer {
                val k = shown.value
                if (slide != 0 && w.leave == 0) translationX = (1f - k) * slide * size.width else { val sc = .9f + .1f * k; scaleX = sc; scaleY = sc; alpha = k; 
                    // KWin's squash: into the button on the panel, and out of it again
                    val task = if (w.leave == 1 || (w.leave == 0 && w.fromTask)) Plasma.taskAt[w.start] else null
                    if (task != null && home != null) { val h = home!!; translationX = (task.x - h.x - size.width / 2) * (1f - k); translationY = (task.y - h.y - size.height / 2) * (1f - k); scaleX = .06f + .94f * k; scaleY = .04f + .96f * k; alpha = (k * 1.6f).coerceAtMost(1f) } }
                if (view > 0f) { val (cx, cy, z) = spot; translationX = (cx - (if (w.max) 0f else w.x) - fw.value / 2) * d * view; translationY = (cy - (if (w.max) 0f else w.y) - fh.value / 2) * d * view; val sc = 1f + (z - 1f) * view; scaleX = sc; scaleY = sc }
            } else Modifier)
            .then(if (skin.kind == "kde" && !w.max && !LauncherPrefs.linuxGlass && !crystal && !g3) Modifier.shadow(if (inFront) 22.dp else 10.dp, shape, clip = false).border(1.dp, Color(0x33FFFFFF), shape) else Modifier)
            .inRoom(w, lookId, fw, areaW)
            // a touch anywhere on the window brings it to the front, without taking the touch from what is inside
            .pointerInput(w.id, areaW, areaH) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial); DesktopWindows.front(w) } }
            .clip(shape).clipToBounds()
            .glassEdge(w, lookId, skin.corner).then(SatSys.neon(lookId)?.takeIf { !g3 && !crystal }?.let { c -> Modifier.drawWithContent { drawContent(); val r = androidx.compose.ui.geometry.CornerRadius(if (w.max) 0f else skin.corner.toPx()); drawRoundRect(c.copy(alpha = .22f), cornerRadius = r, style = androidx.compose.ui.graphics.drawscope.Stroke(9.dp.toPx())); drawRoundRect(c, cornerRadius = r, style = androidx.compose.ui.graphics.drawscope.Stroke(2.5.dp.toPx())) } } ?: Modifier),
    ) {
    if (wall != null) androidx.compose.foundation.Image(wall, null,
        // unbounded from the top left: a bare requiredSize centres a picture bigger than the window, which left the lower and the outer parts of the window without the blur
        Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(areaW, areaH).offset(if (w.max) 0.dp else (-w.x).dp, if (w.max) 0.dp else (-w.y).dp).blur(if (skin.kind == "11") 28.dp else 16.dp),
        contentScale = androidx.compose.ui.layout.ContentScale.Crop)
    Column(
        Modifier.fillMaxSize().background(if (crystal) Color.Transparent else if (g3) skin.frame.copy(alpha = pane) else glass(skin, skin.frame)).then(if (skin.kind == "95") Modifier.bevel(true) else Modifier).padding(skin.frameWidth),
    ) {
        Row(
            Modifier.fillMaxWidth().height(if (skin.kind == "95") 20.dp else if (skin.kind == "7" || skin.kind == "xp" || skin.kind == "xfce") 30.dp else 36.dp).skinTitle(skin, alpha = when { crystal -> 0f; g3 -> pane; skin.kind == "11" -> 0f; skin.kind == "7" -> .34f; skin.kind in LINUX_KINDS && LauncherPrefs.linuxGlass -> .72f; else -> 1f }).padding(start = 8.dp)
                // a double tap or a long press on the title bar switches between the window and the full screen, as on Windows
                .onGloballyPositioned { titleAt = it.positionInRoot() }
                // Linux: a long press or a right click opens xfwm's window menu (a double tap still maximises)
                .pointerInput(w.id) { detectTapGestures(onPress = { DesktopWindows.front(w) }, onDoubleTap = { when (if (kaliX) KaliConf.str("xfwm4/general/double_click_action") else "maximize") { "shade" -> w.shade = !w.shade; "hide" -> DesktopWindows.minimize(w); "none" -> {}; else -> w.max = !w.max } }, onLongPress = { at -> if (linux) { LauncherSession.pressAt = titleAt + at; LinuxDesk.winMenu = w } else w.max = !w.max }) }
                .then(if (linux) Modifier.rightClick({ titleAt }) { LinuxDesk.winMenu = w } else Modifier)
                .pointerInput(w.id, areaW, areaH) {
                    // a snapped window dragged by its title comes off the side at the size it had before
                    detectDragGestures(onDragStart = { if (!w.max && w.restore != null) { val r = w.restore!!; w.wDp = r[2]; w.hDp = r[3]; w.restore = null } }, onDragEnd = {
                        // let go at an edge of the screen: the window snaps to that half (the top edge makes it full screen), as in Windows
                        if (!w.max && LauncherPrefs.dragSnap) {
                            if (w.x < -fw.value * .3f) DesktopWindows.snap(w, -1, areaW.value)
                            else if (w.x + fw.value > areaW.value + fw.value * .3f) DesktopWindows.snap(w, 1, areaW.value)
                            else if (w.y <= 0f) { w.restore = floatArrayOf(w.x, 20f, w.wDp, w.hDp); w.max = true }
                        }
                    }) { c, drag ->
                        c.consume()
                        if (!w.max) { w.x = (w.x + drag.x / d).coerceIn(-areaW.value + 80f, areaW.value - 40f); w.y = (w.y + drag.y / d).coerceIn(0f, areaH.value - 30f) }
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Xfce's window menu button at the left of the title (Kali's and Debian's xfwm themes)
            val sides = if (kaliX) KaliConf.str("xfwm4/general/button_layout") else ""
            fun act(k: Char) { when (k) { 'T' -> { w.stick = !w.stick; w.ws = LinuxDesk.ws }; 'S' -> w.shade = !w.shade; 'H' -> DesktopWindows.minimize(w); 'M' -> { w.shade = false; w.max = !w.max }; 'C' -> DesktopWindows.close(w) } }
            val menuButton: @Composable () -> Unit = { Box(Modifier.size(26.dp).clickable { LauncherSession.pressAt = titleAt + androidx.compose.ui.geometry.Offset(0f, 30f * d); LinuxDesk.winMenu = w }, contentAlignment = Alignment.Center) {
                val key = FlatRemix.keyOf("pulse:x:" + w.start)
                if (key != null) FlatRemixIcon(key, 16.dp) else PIcon("apps", skin.titleInk, 14.dp)
            } }
            if (kaliX) KaliTitleButtons(sides.substringBefore('|'), menuButton, ::act) else if (skin.kind == "xfce" || skin.kind == "kde") menuButton()
            if (w.route != w.start) Box(Modifier.size(28.dp).clickable { w.route = w.start }, contentAlignment = Alignment.Center) { PIcon("back", skin.titleInk, 16.dp) }
            Text(w.title, color = if (inFront) skin.titleInk else if (kaliX) KaliConf.idleInk else Color(0xFF787878), fontSize = 13.sp, fontWeight = if (skin.kind == "xp" || skin.kind == "95" || skin.kind == "gnome") FontWeight.Bold else FontWeight.Normal,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), textAlign = linuxTitleAlign(skin))
            if (kaliX) KaliTitleButtons(sides.substringAfter('|', ""), menuButton, ::act) else { Caption(skin, 0) { DesktopWindows.minimize(w) }; SnapCaption(skin, w); Caption(skin, 2) { DesktopWindows.close(w) } }
        }
        if (!w.shade || !linux) Box(Modifier.weight(1f).fillMaxWidth().background(when {
            // a tool that tints itself (Windows 7 Explorer, Windows 11 Settings) gets a bare body; every other tool's body is see-through too, over the blurred desktop
            // (as the Translucent Windows mod of Windhawk does on a real PC: File Explorer, Task Manager, Control Panel all show the picture behind them)
            (skin.kind == "7" || skin.kind == "11" || skin.kind in LINUX_KINDS) && w.glass || crystal -> Color.Transparent
            g3 -> skin.body.copy(alpha = pane)
            // an app's page under the dark glass: the body is only a light tint, so the window is as see-through as the Task Manager
            skin.kind == "11" && LauncherPrefs.glassApps && android.os.Build.VERSION.SDK_INT >= 31 -> skin.body.copy(alpha = .22f)
            skin.kind == "11" -> skin.body.copy(alpha = .58f)
            skin.kind == "7" -> skin.body.copy(alpha = .7f)
            // Linux: solid unless see-through panels and windows is on
            skin.kind in LINUX_KINDS && LauncherPrefs.linuxGlass -> skin.body.copy(alpha = .78f)
            else -> skin.body
        }).clipToBounds()) {
            // Windows 11: the black of an app's page becomes dark glass (the lighter things stay solid), so every app in a window shows the blurred desktop behind it, as the launcher does
            val glassy = skin.kind == "11" && LauncherPrefs.glassApps && android.os.Build.VERSION.SDK_INT >= 31 && !w.glass
            Box(Modifier.fillMaxSize().then(if (glassy) Modifier.graphicsLayer { renderEffect = darkGlassEffect(); compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen } else Modifier)) {
                // a window narrower than a phone lays its page out at the width of one and shows it scaled down: more of the page is in view, nothing is cut or squeezed
                val fitRef = 400.dp
                val fit = if (LauncherPrefs.fitWindows && !w.max && fw < fitRef) (fw / fitRef).coerceAtLeast(.5f) else 1f
                Box(Modifier.fillMaxSize().then(if (fit < 1f) Modifier.layout { m, c ->
                    val p = m.measure(androidx.compose.ui.unit.Constraints.fixed((c.maxWidth / fit).toInt(), (c.maxHeight / fit).toInt()))
                    layout(c.maxWidth, c.maxHeight) { p.placeWithLayer(0, 0) { scaleX = fit; scaleY = fit; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f) } }
                } else Modifier)) {
                    CompositionLocalProvider(LocalOpenTool provides { id -> w.route = if (id.isNotEmpty()) id else w.start }, LocalDesktopWin provides w,
                        LocalDensity provides (if (kaliX) LocalDensity.current.let { androidx.compose.ui.unit.Density(it.density * KaliConf.int("xsettings/Gdk/WindowScalingPercent").coerceIn(60, 200) / 100f, it.fontScale) } else LocalDensity.current)) {
                        if (w.route.startsWith("props:")) LinuxDialogLook { FilePropertiesDialog(java.io.File(w.route.removePrefix("props:")), { DesktopWindows.close(w) }, asPage = true) { DesktopWindows.propsChanged?.invoke(it) } }
                        else if (w.extraLook != null) {
                            LookHost(lookId = w.extraLook) { _ ->
                                SubScreen(w.route) { if (w.route != w.start) w.route = w.start else DesktopWindows.close(w) }
                            }
                        } else {
                            SubScreen(w.route) { if (w.route != w.start) w.route = w.start else DesktopWindows.close(w) }
                        }
                    }
                }
            }
            // the side edges widen or narrow the window (the left one moves its left side), as on Windows; the caption's maximise button or a double tap brings back the size it had
            if (!w.max) {
                Box(Modifier.align(Alignment.CenterEnd).width(14.dp).fillMaxHeight(.86f).pointerInput(w.id, areaW, areaH) {
                    detectDragGestures(onDragStart = { DeskPointer.resizing(true); if (w.wDp <= 0f) { w.wDp = fw.value; w.hDp = fh.value } }, onDragEnd = { DeskPointer.resizing(false) }, onDragCancel = { DeskPointer.resizing(false) }) { c, drag ->
                        c.consume()
                        w.wDp = (w.wDp + drag.x / d).coerceIn(160f, areaW.value)
                    }
                })
                Box(Modifier.align(Alignment.CenterStart).width(14.dp).fillMaxHeight(.86f).pointerInput(w.id, areaW, areaH) {
                    detectDragGestures(onDragStart = { DeskPointer.resizing(true); if (w.wDp <= 0f) { w.wDp = fw.value; w.hDp = fh.value } }, onDragEnd = { DeskPointer.resizing(false) }, onDragCancel = { DeskPointer.resizing(false) }) { c, drag ->
                        c.consume()
                        val dx = drag.x / d
                        val nw = (w.wDp - dx).coerceIn(160f, areaW.value)
                        w.x += w.wDp - nw; w.wDp = nw
                    }
                })
            }
            // the grip at the bottom right resizes the window
            if (!w.max) Box(Modifier.align(Alignment.BottomEnd).size(28.dp).pointerInput(w.id, areaW, areaH) {
                detectDragGestures(onDragStart = { DeskPointer.resizing(true) }, onDragEnd = { DeskPointer.resizing(false) }, onDragCancel = { DeskPointer.resizing(false) }) { c, drag ->
                    c.consume()
                    if (w.wDp <= 0f) { w.wDp = fw.value; w.hDp = fh.value }
                    w.wDp = (w.wDp + drag.x / d).coerceIn(160f, areaW.value); w.hDp = (w.hDp + drag.y / d).coerceIn(120f, areaH.value)
                }
            }, contentAlignment = Alignment.BottomEnd) {
                androidx.compose.foundation.Canvas(Modifier.size(14.dp)) {
                    val c = Color(0x99808080)
                    for (k in 1..3) drawLine(c, androidx.compose.ui.geometry.Offset(size.width, size.height * k / 4f + size.height / 4f * 0), androidx.compose.ui.geometry.Offset(size.width * (4 - k) / 4f, size.height), 2f)
                }
            }
        }
    }
    if (viewing) PlasmaWindowCover(w, spot.third)
    }
}


private var darkGlass: androidx.compose.ui.graphics.RenderEffect? = null

/** A colour filter that sets each pixel's opacity from its brightness: black stays 35 percent opaque (dark glass), anything lighter than a dark grey is solid. Android 12 and later. */
@androidx.annotation.RequiresApi(31)
private fun darkGlassEffect(): androidx.compose.ui.graphics.RenderEffect {
    darkGlass?.let { return it }
    val m = android.graphics.ColorMatrix(floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        // alpha from the brightness: black and the dark greys of a page (#121212 … #303030) turn to glass, light text and bright colours stay solid
        .478f, .939f, .182f, 0f, 50f,
    ))
    return android.graphics.RenderEffect.createColorFilterEffect(android.graphics.ColorMatrixColorFilter(m)).asComposeRenderEffect().also { darkGlass = it }
}


@OptIn(ExperimentalLayoutApi::class)
/** Win+Tab: every open window as a card over the desktop; a tap brings that window to the front, the cross closes it, a tap outside leaves. */
@Composable
private fun TaskView() {
    val alt = LauncherSession.altTabIdx
    if (!LauncherSession.taskViewOpen && alt < 0) return
    if (alt < 0 && Plasma.on(LauncherPrefs.look)) return // Plasma: the windows themselves make the overview
    val wins = DesktopWindows.list.toList().sortedByDescending { it.z }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .6f)).clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { LauncherSession.taskViewOpen = false; LauncherSession.altTabIdx = -1 },
        contentAlignment = Alignment.Center) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        // the phone's apps used last, under the desktop's own windows: Task View stands in for the phone's recent apps screen too
        val phone by androidx.compose.runtime.produceState(emptyList<PhoneRecent>(), LauncherSession.taskViewOpen) {
            value = if (LauncherSession.taskViewOpen) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { recentPhoneApps(ctx) } else emptyList()
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (wins.isEmpty() && phone.isEmpty()) Text(tr("No open windows", "Açık pencere yok"), color = Color.White, fontSize = 16.sp)
        if (wins.isNotEmpty()) androidx.compose.foundation.layout.FlowRow(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            wins.forEachIndexed { wi, w ->
                Column(Modifier.width(150.dp).height(100.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF2B2B2B)).border(if (wi == alt) 3.dp else 1.dp, if (wi == alt) Look.accent else Color.White.copy(alpha = .25f), RoundedCornerShape(8.dp))
                    .clickable { w.min = false; DesktopWindows.front(w); LauncherSession.taskViewOpen = false }.padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(w.title, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Box(Modifier.size(22.dp).clickable { DesktopWindows.close(w) }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 14.dp) }
                    }
                    Text(if (w.min) tr("Minimised", "Küçültüldü") else tr("Open", "Açık"), color = Color.White.copy(alpha = .6f), fontSize = 11.sp)
                }
            }
        }
        if (phone.isNotEmpty() && alt < 0) {
            Text(tr("Recent apps", "Son uygulamalar"), color = Color.White.copy(alpha = .8f), fontSize = 13.sp, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
            Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                phone.forEach { r ->
                    Column(Modifier.width(84.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF2B2B2B)).border(1.dp, Color.White.copy(alpha = .25f), RoundedCornerShape(8.dp))
                        .clickable {
                            LauncherSession.taskViewOpen = false
                            ctx.packageManager.getLaunchIntentForPackage(r.pkg)?.let { i -> runCatching { ctx.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                        }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (r.icon != null) androidx.compose.foundation.Image(r.icon, null, Modifier.size(40.dp)) else Box(Modifier.size(40.dp))
                        Text(r.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
        }
    }
}

internal class PhoneRecent(val pkg: String, val label: String, val icon: androidx.compose.ui.graphics.ImageBitmap?)

/** The phone's apps used in the last hours, newest first (needs the usage access; without it, none). The system's own recent apps list is closed to other apps. */
internal fun recentPhoneApps(ctx: android.content.Context): List<PhoneRecent> = runCatching {
    val ops = ctx.getSystemService(android.content.Context.APP_OPS_SERVICE) as android.app.AppOpsManager
    val mode = if (android.os.Build.VERSION.SDK_INT >= 29) ops.unsafeCheckOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), ctx.packageName)
        else @Suppress("DEPRECATION") ops.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), ctx.packageName)
    if (mode != android.app.AppOpsManager.MODE_ALLOWED) return@runCatching emptyList()
    val usm = ctx.getSystemService(android.content.Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager
    val now = System.currentTimeMillis(); val from = now - 6 * 3600_000L
    val pm = ctx.packageManager
    val homes = pm.queryIntentActivities(android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_HOME), 0).map { it.activityInfo.packageName }.toSet()
    usm.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_BEST, from, now)
        .filter { it.lastTimeUsed >= from && it.totalTimeInForeground > 0 && it.packageName != ctx.packageName && it.packageName !in homes && !it.packageName.contains("systemui") }
        .groupBy { it.packageName }.map { (k, v) -> k to v.maxOf { it.lastTimeUsed } }
        .sortedByDescending { it.second }
        .filter { pm.getLaunchIntentForPackage(it.first) != null }
        .take(12)
        .map { (pkg, _) ->
            val ai = pm.getApplicationInfo(pkg, 0)
            PhoneRecent(pkg, pm.getApplicationLabel(ai).toString(), runCatching { pm.getApplicationIcon(ai).toBitmap(96, 96).asImageBitmap() }.getOrNull())
        }
}.getOrDefault(emptyList())
