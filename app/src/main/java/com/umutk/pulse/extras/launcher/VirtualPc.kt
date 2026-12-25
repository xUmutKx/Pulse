package com.umutk.pulse.extras.launcher

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.umutk.pulse.LocalOpenTool
import com.umutk.pulse.LookHost
import com.umutk.pulse.PIcon
import com.umutk.pulse.SubScreen
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * A Windows 11 computer inside a window of the Linux desktops: a monitor with its own desktop, Start menu, taskbar and windows. What runs in it are Pulse's
 * real pages in their Windows 11 look; the phone's own apps cannot be put in a frame of another app without root, so those open beside it. The windows are
 * kept: the computer comes back as it was left.
 */
internal object VirtualPc {
    class App(val route: String, val en: String, val trName: String, val icon: String, val pinned: Boolean = true, val desk: Boolean = false, val bar: Boolean = false)
    val APPS = listOf(
        App("page:device", "This PC", "Bu bilgisayar", "laptop", desk = true), App("page:filestabs", "File Explorer", "Dosya Gezgini", "folder", desk = true, bar = true), App("page:recycle", "Recycle Bin", "Geri Dönüşüm Kutusu", "delete", false, desk = true),
        App("browser", "Browser", "Tarayıcı", "globe", desk = true, bar = true), App("store:launcher", "Microsoft Store", "Microsoft Store", "download", bar = true), App("win:notepad", "Notepad", "Not Defteri", "notes", desk = true), App("paint", "Paint", "Paint", "palette", desk = true),
        App("calculator", "Calculator", "Hesap makinesi", "calc"), App("winsettings", "Settings", "Ayarlar", "settings", bar = true), App("controlpanel", "Control Panel", "Denetim Masası", "tune"), App("page:cmd", "Command Prompt", "Komut İstemi", "terminal", desk = true),
        App("page:taskmgr", "Task Manager", "Görev Yöneticisi", "performance"), App("win:gallery", "Photos", "Fotoğraflar", "image"), App("music", "Music", "Müzik", "music"), App("video", "Video", "Video", "video"), App("office", "Office", "Office", "document"),
        App("code", "Code", "Kod", "code"), App("clock", "Clock", "Saat", "clock"), App("weather", "Weather", "Hava durumu", "weather"), App("maps", "Maps", "Haritalar", "location"), App("game:hub", "Games", "Oyunlar", "gridView"), App("notes", "Notes", "Notlar", "notes", false),
        App("win:regedit", "Registry Editor", "Kayıt Defteri Düzenleyicisi", "services", false), App("page:services", "Services", "Hizmetler", "services", false), App("win:devmgmt", "Device Manager", "Aygıt Yöneticisi", "laptop", false), App("win:diskmgmt", "Disk Management", "Disk Yönetimi", "disk", false),
        App("win:eventvwr", "Event Viewer", "Olay Görüntüleyicisi", "details", false), App("game:minesweeper", "Minesweeper", "Mayın Tarlası", "gridView", false), App("game:solitaire", "Solitaire", "Solitaire", "heart", false), App("screenrec", "Screen Recorder", "Ekran Kaydı", "record", false))
    fun of(route: String) = APPS.firstOrNull { it.route == route }

    /** A window inside the computer; its place and size are shares of the desktop, so they hold when the monitor grows or the phone turns. */
    class Win(val id: Int, val start: String, val title: String, val icon: String) { var route by mutableStateOf(start); var x by mutableFloatStateOf(.06f); var y by mutableFloatStateOf(.05f); var w by mutableFloatStateOf(.78f); var h by mutableFloatStateOf(.76f); var max by mutableStateOf(false); var min by mutableStateOf(false); var z by mutableIntStateOf(0) }
    val wins = mutableStateListOf<Win>(); private var top = 0; private var ids = 0; private var back = false
    fun front(w: Win) { if (w.z != top) w.z = ++top; w.min = false }
    fun inFront(): Win? = wins.filter { !it.min }.maxByOrNull { it.z }
    fun open(route: String, title: String = "", icon: String = "") { wins.firstOrNull { it.start == route }?.let { front(it); return }
        val a = of(route); wins += Win(++ids, route, title.ifEmpty { a?.let { tr(it.en, it.trName) } ?: route }, icon.ifEmpty { a?.icon ?: taskbarIconKey(route) }).apply { val k = (ids % 5) * .045f; x += k; y += k; z = ++top } }
    /** The computer as it was left. */
    fun restore() { if (back) return; back = true; for (l in LauncherPrefs.lxStr("pc.open", "").split('\n')) { val p = l.split('\t'); if (p.size < 10 || wins.any { it.start == p[0] }) continue
        wins += Win(++ids, p[0], p[1], p[2]).apply { x = p[3].toFloatOrNull() ?: x; y = p[4].toFloatOrNull() ?: y; w = p[5].toFloatOrNull() ?: w; h = p[6].toFloatOrNull() ?: h; max = p[7] == "1"; min = p[8] == "1"; z = ++top } } }
    fun keep(c: Context) = LauncherPrefs.setLx(c, "pc.open", wins.sortedBy { it.z }.take(6).joinToString("\n") { listOf(it.start, it.title.replace('\t', ' ').replace('\n', ' '), it.icon, it.x, it.y, it.w, it.h, if (it.max) 1 else 0, if (it.min) 1 else 0, 0).joinToString("\t") })

    /** The monitor's place on the screen, for what must not be drawn over it; null while it is away. */
    var place by mutableStateOf<androidx.compose.ui.geometry.Rect?>(null)
    fun cover(): androidx.compose.ui.geometry.Rect? = if (DesktopWindows.list.any { it.start == "win:pc" && !it.min && LinuxDesk.shows(it, LauncherPrefs.look) }) place else null
    /** The computer stays over the other windows of the desktop. */
    fun first() = LauncherPrefs.lxOn("pc.front", true)
    fun raise() { DesktopWindows.list.firstOrNull { it.start == "win:pc" }?.above = first() }

    /** Whether everything the Linux desktop opens goes into the computer. */
    fun all() = LauncherPrefs.lxOn("pc.all", false)
    /** Puts [route] into the computer and brings its monitor up; false when it has to stay outside. */
    fun take(route: String, title: String): Boolean { if (!all() || LauncherPrefs.look !in LINUX_LOOKS || route == "win:pc" || route == "linux:x" || route.startsWith("linux:settings") || route == "linux:mix" || route.startsWith("props:")) return false; restore(); open(route, title); DesktopWindows.open("win:pc", "Windows 11"); raise(); return true }
}

private val glass = Color(0xE6202329)
private val soft = Color(0x1FFFFFFF)

/** The monitor: a dark metal frame, the screen and, where there is room, the chin with its light and the foot. */
@Composable
fun VirtualPcScreen() {
    val ctx = LocalContext.current; LaunchedEffect(Unit) { VirtualPc.restore() }; LaunchedEffect(VirtualPc.first()) { VirtualPc.raise() }; DisposableEffect(Unit) { onDispose { VirtualPc.keep(ctx); VirtualPc.place = null } }; val neon = SatSys.colour() ?: Color(0xFF2E9BFF); val bare = LocalDensity.current.density * 34f
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { val r = it.boundsInRoot(); VirtualPc.place = if (r.isEmpty) null else androidx.compose.ui.geometry.Rect(r.left, r.top - bare, r.right, r.bottom) }.background(Brush.verticalGradient(listOf(Color(0xFF14161B), Color(0xFF07080A))))) { val foot = maxHeight > 460.dp && maxWidth > 420.dp; val lite = LauncherPrefs.lxOn("lite", false) || SatSys.small(ctx)
        // the light of the frame falls on the wall behind it
        if (!lite) Canvas(Modifier.fillMaxSize()) { drawRect(Brush.radialGradient(listOf(neon.copy(alpha = .30f), neon.copy(alpha = 0f)), Offset(size.width / 2, size.height * .5f), size.maxDimension * .62f)) }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = if (foot) 14.dp else 3.dp, vertical = if (foot) 10.dp else 3.dp).then(if (lite) Modifier else Modifier.shadow(18.dp, RoundedCornerShape(12.dp))).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(neon, neon.copy(red = neon.red * .35f, green = neon.green * .35f, blue = neon.blue * .45f), neon))).padding(1.5.dp).clip(RoundedCornerShape(11.dp)).background(Brush.verticalGradient(listOf(Color(0xFF4A4F59), Color(0xFF1A1C21), Color(0xFF08090B)))).padding(2.5.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFF050506)).padding(start = 6.dp, end = 6.dp, top = 6.dp)) {
                Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(5.dp))) { LookHost(lookId = "win11") { _ -> PcDesktop(lite) }
                    // black glass: the light of the room slides over a corner of it
                    if (!lite) Canvas(Modifier.fillMaxSize()) { val p = androidx.compose.ui.graphics.Path().apply { moveTo(size.width * .62f, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height * .62f); close() }; drawPath(p, Brush.linearGradient(listOf(Color(0x17FFFFFF), Color(0x00FFFFFF)), Offset(size.width, 0f), Offset(size.width * .7f, size.height * .4f))) } }
                Row(Modifier.fillMaxWidth().height(if (foot) 18.dp else 8.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) { Box(Modifier.padding(end = 6.dp).size(if (foot) 5.dp else 3.dp).clip(CircleShape).background(neon)) } }
            if (foot) Canvas(Modifier.width(210.dp).height(34.dp)) { val w = size.width; val h = size.height; drawRect(Brush.horizontalGradient(listOf(Color(0xFF1B1D22), Color(0xFF4A4F58), Color(0xFF1B1D22)), w * .38f, w * .62f), Offset(w * .38f, -10f), Size(w * .24f, h * .72f)); drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF565B65), Color(0xFF1C1E23))), Offset(0f, h * .6f), Size(w, h * .28f), androidx.compose.ui.geometry.CornerRadius(h * .14f)) }
        } }
}

/** The blue flower of folds behind the windows, drawn here. */
@Composable
private fun Bloom(modifier: Modifier) = Canvas(modifier.background(Brush.linearGradient(listOf(Color(0xFF0A1B3D), Color(0xFF0B3C8C), Color(0xFF071430))))) { val r = size.minDimension * .62f; val c = Offset(size.width * .54f, size.height * .58f)
    for (i in 0 until 14) { val a = i * 25.7f; rotate(a, c) { drawOval(Brush.linearGradient(listOf(Color(0xFF6FD3FF), Color(0xFF1E6BF0), Color(0xFF0A2A86)), Offset(c.x - r * .2f, c.y - r), Offset(c.x + r * .2f, c.y)), Offset(c.x - r * (.17f + i % 3 * .03f), c.y - r * (.98f - i % 4 * .07f)), Size(r * (.34f + i % 3 * .06f), r * .92f), alpha = .5f)
        drawOval(Color(0x40FFFFFF), Offset(c.x - r * .15f, c.y - r * .96f), Size(r * .1f, r * .8f), alpha = .35f) } }
    drawCircle(Brush.radialGradient(listOf(Color(0xCC0A2A86), Color(0x000A2A86)), c, r * .4f), r * .4f, c) }

@Composable
private fun PcDesktop(lite: Boolean) {
    val ctx = LocalContext.current; var start by remember { mutableStateOf(false) }; var quick by remember { mutableStateOf(false) }; var picked by remember { mutableStateOf("") }; val none = remember { MutableInteractionSource() }
    fun open(route: String) { start = false; VirtualPc.open(route); VirtualPc.keep(ctx) }
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val w = maxWidth; val h = maxHeight - 40.dp
        if (lite) Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF0A1B3D), Color(0xFF1557B8), Color(0xFF071430))))) else Bloom(Modifier.fillMaxSize())
        // the icons stand in columns from the upper left
        Column(Modifier.height(h).padding(6.dp).pointerInput(Unit) { detectTapGestures { picked = ""; start = false; quick = false } }) { val rows = (h / 74.dp).toInt().coerceAtLeast(1)
            Row { VirtualPc.APPS.filter { it.desk }.chunked(rows).forEach { col -> Column { col.forEach { a ->
                Column(Modifier.width(70.dp).height(72.dp).clip(RoundedCornerShape(4.dp)).background(if (picked == a.route) Color(0x33FFFFFF) else Color.Transparent).border(1.dp, if (picked == a.route) Color(0x44FFFFFF) else Color.Transparent, RoundedCornerShape(4.dp)).pointerInput(a.route) { detectTapGestures(onDoubleTap = { open(a.route) }) { if (picked == a.route) open(a.route) else picked = a.route } }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    PcIcon(a.icon, 30.dp); Text(tr(a.en, a.trName), color = Color.White, fontSize = 10.5.sp, lineHeight = 12.sp, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis, style = TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, Offset(0f, 1f), 3f))) } } } } } }
        Box(Modifier.size(w, h).clipToBounds()) { VirtualPc.wins.forEach { x -> key(x.id) { if (!x.min) Box(Modifier.zIndex(x.z.toFloat())) { PcWindow(x, w, h, lite) } } } }
        if (start || quick) Box(Modifier.size(w, h).clickable(none, null) { start = false; quick = false })
        if (start) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 46.dp)) { PcStart(w, h, { start = false }) { open(it) } }
        if (quick) Box(Modifier.align(Alignment.BottomEnd).padding(bottom = 46.dp, end = 6.dp)) { PcQuick() }
        PcBar(Modifier.align(Alignment.BottomCenter), w, start, { start = !start; quick = false }, { quick = !quick; start = false }) { a -> start = false; val x = VirtualPc.wins.firstOrNull { it.start == a }; if (x == null) open(a) else if (!x.min && VirtualPc.inFront() === x) x.min = true else VirtualPc.front(x) }
    }
}

@Composable private fun PcIcon(key: String, size: Dp) = CompositionLocalProvider(com.umutk.pulse.LocalIconStyleOverride provides "colour") { PIcon(key, Color.White, size) }

@Composable
private fun PcWindow(x: VirtualPc.Win, aw: Dp, ah: Dp, lite: Boolean) {
    val ctx = LocalContext.current; val d = LocalDensity.current; val front = VirtualPc.inFront() === x; val a = remember { Animatable(if (lite) 1f else 0f) }; LaunchedEffect(Unit) { a.animateTo(1f, tween(170)) }
    val fw = if (x.max) aw else (aw * x.w).coerceAtLeast(150.dp); val fh = if (x.max) ah else (ah * x.h).coerceAtLeast(110.dp); val shape = RoundedCornerShape(if (x.max) 0.dp else 8.dp); val skin = remember { frameSkin("win11") }
    Column(Modifier.offset(if (x.max) 0.dp else aw * x.x, if (x.max) 0.dp else ah * x.y).size(fw, fh).graphicsLayer { alpha = a.value; val s = .92f + .08f * a.value; scaleX = s; scaleY = s }.then(if (lite || x.max) Modifier else Modifier.shadow(if (front) 18.dp else 6.dp, shape)).clip(shape).background(Color(0xFF1C1C1C)).border(if (x.max) 0.dp else 1.dp, if (front) Color(0xFF50555E) else Color(0xFF33363C), shape)
        .pointerInput(x.id) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial); if (e.type == androidx.compose.ui.input.pointer.PointerEventType.Press) VirtualPc.front(x) } } }) {
        Row(Modifier.fillMaxWidth().height(32.dp).background(if (front) Color(0xFF202329) else Color(0xFF26282C)).pointerInput(x.id, aw, ah) { detectDragGestures(onDragStart = { if (x.max) { x.max = false; x.y = 0f } }, onDragEnd = { if (x.y < -.01f) { x.max = true }; x.y = x.y.coerceAtLeast(0f); VirtualPc.keep(ctx) }) { c, p -> c.consume(); x.x = (x.x + p.x / aw.toPx()).coerceIn(-x.w + .15f, .9f); x.y = (x.y + p.y / ah.toPx()).coerceIn(-.04f, .92f) } }
            .pointerInput(x.id) { detectTapGestures(onDoubleTap = { x.max = !x.max; VirtualPc.keep(ctx) }) }, verticalAlignment = Alignment.CenterVertically) {
            if (x.route != x.start) Box(Modifier.size(30.dp).clickable { x.route = x.start }, contentAlignment = Alignment.Center) { PIcon("back", Color.White, 14.dp) } else Box(Modifier.padding(start = 9.dp, end = 3.dp)) { PcIcon(x.icon, 16.dp) }
            Text(x.title, color = if (front) Color.White else Color(0xFF8D9096), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp).weight(1f))
            Caption(skin, 0) { x.min = true; VirtualPc.keep(ctx) }; Caption(skin, 1) { x.max = !x.max; VirtualPc.keep(ctx) }; Caption(skin, 2) { VirtualPc.wins.remove(x); VirtualPc.keep(ctx) } }
        Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
            // a page is laid out at the width of a phone and shown smaller where the window is narrower, so nothing is cut
            val fit = (fw / 400.dp).coerceIn(.42f, 1f)
            Box(Modifier.fillMaxSize().then(if (fit < 1f) Modifier.layout { m, c -> val p = m.measure(androidx.compose.ui.unit.Constraints.fixed((c.maxWidth / fit).toInt(), (c.maxHeight / fit).toInt())); layout(c.maxWidth, c.maxHeight) { p.placeWithLayer(0, 0) { scaleX = fit; scaleY = fit; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f) } } } else Modifier)) {
                CompositionLocalProvider(LocalOpenTool provides { id -> x.route = id.ifEmpty { x.start } }) { SubScreen(x.route) { if (x.route != x.start) x.route = x.start else VirtualPc.wins.remove(x) } } }
            if (!x.max) Box(Modifier.align(Alignment.BottomEnd).size(26.dp).pointerInput(x.id, aw, ah) { detectDragGestures(onDragEnd = { VirtualPc.keep(ctx) }) { c, p -> c.consume(); with(d) { x.w = (x.w + p.x / aw.toPx()).coerceIn(.25f, 1f); x.h = (x.h + p.y / ah.toPx()).coerceIn(.2f, 1f) } } }) } }
}

@Composable
private fun PcBar(modifier: Modifier, w: Dp, start: Boolean, onStart: () -> Unit, onQuick: () -> Unit, onApp: (String) -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }; LaunchedEffect(Unit) { while (true) { delay(20_000); now = System.currentTimeMillis() } }
    val room = ((w - 150.dp) / 38.dp).toInt().coerceIn(2, 14); val list = (VirtualPc.wins.map { it.start } + VirtualPc.APPS.filter { it.bar }.map { it.route }).distinct().sortedBy { r -> VirtualPc.APPS.indexOfFirst { it.route == r && it.bar }.let { if (it < 0) 99 else it } }.let { l -> if (l.size <= room) l else l.filter { r -> VirtualPc.wins.any { it.start == r } }.take(room) }
    Box(modifier.fillMaxWidth().height(40.dp).background(glass).border(.5.dp, Color(0x22FFFFFF))) {
        Row(Modifier.align(if (w < 420.dp) Alignment.CenterStart else Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).padding(2.dp).clip(RoundedCornerShape(5.dp)).background(if (start) soft else Color.Transparent).clickable(onClick = onStart), contentAlignment = Alignment.Center) { Canvas(Modifier.size(19.dp)) { val g = size.width * .07f; val s = (size.width - g) / 2; for (i in 0..1) for (j in 0..1) drawRoundRect(Brush.linearGradient(listOf(Color(0xFF6FE0FF), Color(0xFF1484E0)), Offset.Zero, Offset(size.width, size.height)), Offset(i * (s + g), j * (s + g)), Size(s, s), androidx.compose.ui.geometry.CornerRadius(1.5f)) } }
            list.forEach { r -> val x = VirtualPc.wins.firstOrNull { it.start == r }; val on = x != null && !x.min && VirtualPc.inFront() === x
                Box(Modifier.size(38.dp).padding(2.dp).clip(RoundedCornerShape(5.dp)).background(if (on) soft else Color.Transparent).clickable { onApp(r) }, contentAlignment = Alignment.Center) { PcIcon(x?.icon ?: VirtualPc.of(r)?.icon ?: "apps", 21.dp); if (x != null) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp).size(if (on) 15.dp else 6.dp, 2.5.dp).clip(CircleShape).background(if (on) Color(0xFF4CC2FF) else Color(0xFF9DA3AB))) } } }
        Row(Modifier.align(Alignment.CenterEnd).padding(end = 3.dp).clip(RoundedCornerShape(5.dp)).clickable(onClick = onQuick).padding(horizontal = 6.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { PIcon("wifi", Color.White, 14.dp); PIcon("volume", Color.White, 14.dp); PIcon("battery", Color.White, 15.dp)
            Column(horizontalAlignment = Alignment.End) { val l = java.util.Locale.getDefault(); Text(java.text.SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm" else "h:mm a", l).format(now), color = Color.White, fontSize = 10.5.sp, lineHeight = 12.sp); Text(java.text.SimpleDateFormat("dd.MM.yyyy", l).format(now), color = Color.White, fontSize = 10.5.sp, lineHeight = 12.sp) } } }
}

/** The Start menu: a search, the pinned apps, every app from A to Z, and the phone's own apps, which open beside the computer. */
@Composable
private fun PcStart(w: Dp, h: Dp, close: () -> Unit, open: (String) -> Unit) {
    val ctx = LocalContext.current; var q by remember { mutableStateOf("") }; var every by remember { mutableStateOf(false) }; val a = remember { Animatable(0f) }; LaunchedEffect(Unit) { a.animateTo(1f, tween(190)) }
    class Out(val name: String, val pkg: String, val icon: androidx.compose.ui.graphics.ImageBitmap?)
    val phone by produceState(emptyList<Out>(), every || q.isNotBlank()) { if (value.isEmpty() && (every || q.isNotBlank())) value = withContext(Dispatchers.IO) { runCatching { val pm = ctx.packageManager; pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0).filter { it.activityInfo.packageName != ctx.packageName }.distinctBy { it.activityInfo.packageName }.map { r -> val b = android.graphics.Bitmap.createBitmap(72, 72, android.graphics.Bitmap.Config.ARGB_8888); runCatching { r.loadIcon(pm).apply { setBounds(0, 0, 72, 72); draw(android.graphics.Canvas(b)) } }; Out(r.loadLabel(pm).toString(), r.activityInfo.packageName, b.asImageBitmap()) }.sortedBy { it.name.lowercase() } }.getOrDefault(emptyList()) } }
    val mine = VirtualPc.APPS.filter { if (q.isBlank()) every || it.pinned else tr(it.en, it.trName).contains(q.trim(), true) }.let { l -> if (every || q.isNotBlank()) l.sortedBy { tr(it.en, it.trName) } else l }
    Column(Modifier.graphicsLayer { translationY = (1f - a.value) * 60f; alpha = a.value }.width(minOf(w - 12.dp, 420.dp)).height(minOf(h - 10.dp, 470.dp)).clip(RoundedCornerShape(9.dp)).background(Color(0xF524272E)).border(1.dp, Color(0xFF3D4149), RoundedCornerShape(9.dp)).clickable(remember { MutableInteractionSource() }, null) {}) {
        Row(Modifier.padding(12.dp).fillMaxWidth().clip(CircleShape).background(Color(0xFF17191D)).border(1.dp, Color(0xFF3A3D44), CircleShape).padding(horizontal = 13.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { PIcon("search", Color(0xFFB6BAC1), 15.dp); Box(Modifier.padding(start = 9.dp).weight(1f)) { if (q.isEmpty()) Text(tr("Search", "Ara"), color = Color(0xFF8D9299), fontSize = 13.sp); BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 13.sp), cursorBrush = SolidColor(Color(0xFF4CC2FF)), modifier = Modifier.fillMaxWidth()) } }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) { Text(if (every) tr("All", "Tümü") else tr("Pinned", "Sabitlenen"), color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f)); Box(Modifier.clip(RoundedCornerShape(5.dp)).background(soft).clickable { every = !every }.padding(horizontal = 9.dp, vertical = 4.dp)) { PIcon(if (every) "back" else "apps", Color.White, 14.dp) } }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(10.dp)) { val n = ((minOf(w - 12.dp, 420.dp) - 20.dp) / 76.dp).toInt().coerceAtLeast(3)
            @Composable fun Cell(name: String, click: () -> Unit, pic: @Composable () -> Unit) = Column(Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = click).padding(vertical = 8.dp, horizontal = 2.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { pic(); Text(name, color = Color.White, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp)) }
            mine.chunked(n).forEach { r -> Row { r.forEach { x -> Box(Modifier.weight(1f)) { Cell(tr(x.en, x.trName), { open(x.route) }) { PcIcon(x.icon, 28.dp) } } }; repeat(n - r.size) { Box(Modifier.weight(1f)) } } }
            val out = if (q.isBlank() && !every) emptyList() else phone.filter { q.isBlank() || it.name.contains(q.trim(), true) }
            if (out.isNotEmpty()) { Text(tr("On the phone", "Telefonda"), color = Color(0xFFB6BAC1), fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 4.dp))
                out.chunked(n).forEach { r -> Row { r.forEach { x -> Box(Modifier.weight(1f)) { Cell(x.name, { close(); runCatching { ctx.packageManager.getLaunchIntentForPackage(x.pkg)?.let { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } } }) { x.icon?.let { androidx.compose.foundation.Image(it, null, Modifier.size(28.dp)) } } } }; repeat(n - r.size) { Box(Modifier.weight(1f)) } } } } }
        Row(Modifier.fillMaxWidth().background(Color(0x33000000)).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { LinuxUser.Avatar(26.dp); Text(LinuxUser.name(LauncherPrefs.look), color = Color.White, fontSize = 12.5.sp, modifier = Modifier.padding(start = 9.dp).weight(1f))
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(5.dp)).clickable { VirtualPc.wins.clear(); VirtualPc.keep(ctx); DesktopWindows.list.firstOrNull { it.start == "win:pc" }?.let { DesktopWindows.close(it) } }, contentAlignment = Alignment.Center) { PIcon("power", Color.White, 17.dp) } }
    }
}


/** The quick settings: Wi-Fi, Bluetooth, everything in the computer, the sound. */
@Composable
private fun PcQuick() { val ctx = LocalContext.current; val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager }; val most = remember { am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1) }; var vol by remember { mutableFloatStateOf(am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) / most.toFloat()) }
    @Composable fun Tile(icon: String, name: String, on: Boolean, click: () -> Unit) = Column(Modifier.width(62.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(6.dp)).background(if (on) Color(0xFF4CC2FF) else Color(0xFF34383F)).clickable(onClick = click), contentAlignment = Alignment.Center) { PIcon(icon, if (on) Color.Black else Color.White, 18.dp) }; Text(name, color = Color.White, fontSize = 10.5.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp)) }
    fun go(s: String) { runCatching { ctx.startActivity(Intent(s).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    Column(Modifier.clip(RoundedCornerShape(9.dp)).background(Color(0xF524272E)).border(1.dp, Color(0xFF3D4149), RoundedCornerShape(9.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) { Tile("wifi", "Wi-Fi", false) { go(android.provider.Settings.ACTION_WIFI_SETTINGS) }; Tile("bt", "Bluetooth", false) { go(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS) }; Tile("laptop", tr("All apps here", "Hepsi burada"), VirtualPc.all()) { LauncherPrefs.setLx(ctx, "pc.all", !VirtualPc.all()) }; Tile("pin", tr("In front", "Önde"), VirtualPc.first()) { LauncherPrefs.setLx(ctx, "pc.front", !VirtualPc.first()); VirtualPc.raise() } }
        Row(Modifier.width(264.dp), verticalAlignment = Alignment.CenterVertically) { PIcon("volume", Color.White, 17.dp); Box(Modifier.padding(start = 10.dp).weight(1f)) { com.umutk.pulse.PSlider(vol, { vol = it; runCatching { am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (it * most).toInt(), 0) } }, 0f..1f) {} } } }
}
