package com.umutk.pulse.extras.launcher

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
import com.umutk.pulse.features.wallsFor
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
        App("win:eventvwr", "Event Viewer", "Olay Görüntüleyicisi", "details", false), App("game:minesweeper", "Minesweeper", "Mayın Tarlası", "gridView", false), App("game:solitaire", "Solitaire", "Solitaire", "heart", false), App("screenrec", "Screen Recorder", "Ekran Kaydı", "record", false), App("camera", "Camera", "Kamera", "camera"), App("ai", "Copilot", "Copilot", "chat"), App("studio", "Clipchamp", "Clipchamp", "video", false), App("voice", "Sound Recorder", "Ses Kaydedici", "mic", false), App("win:security", "Windows Security", "Windows Güvenliği", "shield", false), App("game:chess", "Chess", "Satranç", "ball8", false), App("ebook", "Reader", "Okuyucu", "book", false), App("radio", "Radio", "Radyo", "music", false))
    fun of(route: String) = APPS.firstOrNull { it.route == route }

    /** A window inside the computer; its place and size are shares of the desktop, so they hold when the monitor grows or the phone turns. */
    class Win(val id: Int, val start: String, val title: String, val icon: String) { var route by mutableStateOf(start); var x by mutableFloatStateOf(.06f); var y by mutableFloatStateOf(.05f); var w by mutableFloatStateOf(.78f); var h by mutableFloatStateOf(.76f); var max by mutableStateOf(false); var min by mutableStateOf(false); var z by mutableIntStateOf(0)
        /** Its place before it was put to a side. */
        var back: FloatArray? = null
        fun put(g: Rect) { if (back == null && !max) back = floatArrayOf(x, y, w, h); max = false; x = g.left; y = g.top; w = g.right - g.left; h = g.bottom - g.top } }
    /** Where the window being dragged would land. */
    var ghost by mutableStateOf<Rect?>(null)
    /** The taskbar's pinned apps. */
    fun bar(): List<String> = LauncherPrefs.lxStr("pc.bar", "").let { s -> if (s.isEmpty()) APPS.filter { it.bar }.map { it.route } else s.split('\n').filter { it.isNotBlank() && it != "-" } }
    fun onBar(r: String) = r in bar()
    fun pinBar(c: Context, r: String, on: Boolean) = LauncherPrefs.setLx(c, "pc.bar", ((bar() - r) + if (on) listOf(r) else emptyList()).joinToString("\n").ifEmpty { "-" })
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

    /** The computer as a slab of glass; else it stands in an ordinary window of the desktop. */
    fun glass() = LauncherPrefs.lxOn("pc.glass", false)

    /** Whether everything the Linux desktop opens goes into the computer. */
    fun all() = LauncherPrefs.lxOn("pc.all", false)
    /** Puts [route] into the computer and brings its monitor up; false when it has to stay outside. */
    fun take(route: String, title: String): Boolean { if (!all() || LauncherPrefs.look !in LINUX_LOOKS || route == "win:pc" || route == "linux:x" || route.startsWith("linux:settings") || route == "linux:mix" || route.startsWith("props:")) return false; restore(); open(route, title); DesktopWindows.open("win:pc", "Windows 11"); raise(); return true }
}

/** What stands open over the computer's windows. */
private enum class Pop { NONE, START, SEARCH, WIDGETS, QUICK, CALENDAR, TASKS, LOOK }

/** The computer's own settings: its picture, its colour, how clear and how bright its glass is. */
private object PcLook {
    val ACCENTS = listOf(0xFF4CC2FF, 0xFF6CCB5F, 0xFFFFB900, 0xFFFF8C5A, 0xFFFF6B8B, 0xFFB48CFF, 0xFF3FD8C8, 0xFFC8CED8)
    fun accent() = Color(ACCENTS[(LauncherPrefs.lxInt("pc.accent", 0)).coerceIn(0, ACCENTS.lastIndex)])
    fun f(k: String, d: Float) = LauncherPrefs.lxStr(k, "").toFloatOrNull() ?: d
    /** How much of the desktop behind shows through the picture. */
    fun clear() = f("pc.clear", .12f)
    fun glow() = f("pc.glow", .5f)
    fun icons(): Dp = when (LauncherPrefs.lxStr("pc.icons", "m")) { "s" -> 24.dp; "l" -> 44.dp; else -> 32.dp }

    /** The pictures: the phone's Windows 11 ones, wide first, then the flower drawn here. */
    fun walls(): List<Int> { val all = wallsFor("win11"); val wide = all.takeLast(17); return wide.takeLast(1) + wide.dropLast(1) + all.dropLast(17) }
    fun picture(c: Context, w: Int, h: Int): Bitmap = runCatching { val all = walls(); val i = LauncherPrefs.lxInt("pc.wall", 0); if (i !in all.indices) null else {
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }; android.graphics.BitmapFactory.decodeResource(c.resources, all[i], o); var s = 1; while (o.outWidth / (s * 2) >= w && o.outHeight / (s * 2) >= h) s *= 2
        android.graphics.BitmapFactory.decodeResource(c.resources, all[i], android.graphics.BitmapFactory.Options().apply { inSampleSize = s; inScaled = false }) } }.getOrNull() ?: bloom(w, h)
    /** A flower of folded silk: each petal is a run of thin bands, lit along its fold. */
    private fun bloom(w: Int, h: Int): Bitmap { val b = Bitmap.createBitmap(w.coerceIn(2, 1600), h.coerceIn(2, 1600), Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); val W = b.width.toFloat(); val H = b.height.toFloat(); val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        p.shader = android.graphics.LinearGradient(0f, 0f, W, H, intArrayOf(0xFF061430.toInt(), 0xFF0B3C8C.toInt(), 0xFF050D22.toInt()), null, android.graphics.Shader.TileMode.CLAMP); c.drawRect(0f, 0f, W, H, p); p.shader = null
        val r = minOf(W, H) * .56f; val cx = W * .52f; val cy = H * .56f
        for (ring in 0..2) for (i in 0 until 9) { c.save(); c.translate(cx, cy); c.rotate(i * 40f + ring * 17f); val l = r * (1.05f - ring * .26f); val wd = l * .52f
            for (k in 22 downTo 0) { val f = k / 22f; val q = android.graphics.Path().apply { moveTo(0f, 0f); cubicTo(-wd * f - wd * .1f, -l * .35f, -wd * f * .9f, -l * (.86f + .1f * f), wd * .18f * (1 - f), -l * (.98f - .06f * f)); cubicTo(wd * f * .55f, -l * .82f, wd * f * .7f, -l * .3f, 0f, 0f); close() }
                val t = 1f - f; p.color = android.graphics.Color.argb(255, (8 + 130 * t * t).toInt(), (52 + 165 * t).toInt(), (170 + 85 * t.let { kotlin.math.sqrt(it) }).toInt().coerceAtMost(255)); p.alpha = 90; c.drawPath(q, p) }
            c.restore() }
        p.shader = android.graphics.RadialGradient(cx, cy, r * .5f, intArrayOf(0xD0082470.toInt(), 0x00082470), null, android.graphics.Shader.TileMode.CLAMP); c.drawCircle(cx, cy, r * .5f, p); return b }
}

private val PIC = mapOf("page:device" to "desk11_pc", "page:filestabs" to "desk11_explorer", "page:recycle" to "desk11_bin", "browser" to "extrabrowser", "store:launcher" to "store", "win:notepad" to "notes", "paint" to "paint", "calculator" to "x_calc", "winsettings" to "desk11_settings", "controlpanel" to "desk11_control", "page:cmd" to "x_terminal",
    "page:taskmgr" to "performance", "win:gallery" to "photos", "music" to "music", "video" to "video", "office" to "x_office", "code" to "x_code", "clock" to "x_clock", "weather" to "weather", "maps" to "x_maps", "game:hub" to "x_gamehub", "notes" to "notes", "win:regedit" to "details", "page:services" to "services", "win:devmgmt" to "device", "win:diskmgmt" to "processes",
    "win:eventvwr" to "history", "game:minesweeper" to "x_gamehub", "game:solitaire" to "x_gamehub", "game:chess" to "x_gamehub", "screenrec" to "screenrec", "camera" to "x_camera", "messages" to "messages", "voice" to "voice", "ai" to "x_ai", "studio" to "x_studio", "ebook" to "x_book", "page:history" to "health", "win:security" to "applock", "radio" to "radio", "localsend" to "localsend")

/** The app's own Fluent picture in colour. */
@Composable
private fun PcPic(route: String, size: Dp) { val ctx = LocalContext.current; val id = remember(route) { PIC[route]?.let { ctx.resources.getIdentifier("fc_$it", "drawable", ctx.packageName) } ?: 0 }
    if (id != 0) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(id), null, Modifier.size(size)) else CompositionLocalProvider(com.umutk.pulse.LocalIconStyleOverride provides "colour") { PIcon(VirtualPc.of(route)?.icon ?: "apps", Color.White, size) } }

/** The desktop's picture made tiny: stretched again it is the soft light behind the panes. */
private class Soft(val pic: ImageBitmap) { var at = Offset.Zero; var size = Size(1f, 1f) }
private val LocalSoft = androidx.compose.runtime.compositionLocalOf<Soft?> { null }

/** A pane of Windows 11's acrylic: the blurred desktop under a dark tint, a hairline round it. */
@Composable
private fun Modifier.pane(corner: Dp, tint: Color = Color(0xC91F2227), line: Boolean = true): Modifier { val s = LocalSoft.current; var at by remember { mutableStateOf(Offset.Zero) }; val sh = RoundedCornerShape(corner)
    return this.onGloballyPositioned { at = it.positionInRoot() }.clip(sh).drawBehind { if (s != null) { val o = s.at - at; drawImage(s.pic, dstOffset = IntOffset(o.x.toInt(), o.y.toInt()), dstSize = IntSize(s.size.width.toInt().coerceAtLeast(1), s.size.height.toInt().coerceAtLeast(1)), filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium) }; drawRect(if (s == null) tint.copy(alpha = .97f) else tint) }.then(if (line) Modifier.border(1.dp, Color(0x30FFFFFF), sh) else Modifier) }

@Composable private fun Label(t: String, size: Float = 12f, ink: Color = Color.White, modifier: Modifier = Modifier, bold: Boolean = false, lines: Int = 1, align: TextAlign? = null) = Text(t, color = ink, fontSize = size.sp, lineHeight = (size * 1.25f).sp, maxLines = lines, overflow = TextOverflow.Ellipsis, textAlign = align, fontWeight = if (bold) androidx.compose.ui.text.font.FontWeight.SemiBold else null, modifier = modifier)
private val dimInk = Color(0xFFB4B9C1)

/** The computer: a slab of crystal with a lit edge, the screen let into it, a glass foot where there is room; rain runs down it when it rains outside. */
@Composable
fun VirtualPcScreen() {
    val ctx = LocalContext.current; LaunchedEffect(Unit) { VirtualPc.restore() }; LaunchedEffect(VirtualPc.first()) { VirtualPc.raise() }; DisposableEffect(Unit) { onDispose { VirtualPc.keep(ctx); VirtualPc.place = null } }
    val neon = SatSys.colour() ?: PcLook.accent(); val bare = LocalDensity.current.density * 34f; val glass = VirtualPc.glass() && LauncherPrefs.look in LINUX_LOOKS; val glow = PcLook.glow(); val clear = if (glass) PcLook.clear() else 0f
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { val r = it.boundsInRoot(); VirtualPc.place = if (r.isEmpty || clear > .45f) null else androidx.compose.ui.geometry.Rect(r.left, r.top - bare, r.right, r.bottom) }) { val foot = maxHeight > 460.dp && maxWidth > 420.dp; val lite = LauncherPrefs.lxOn("lite", false) || SatSys.small(ctx); val wide = if (maxWidth > 420.dp) 9.dp else 5.dp
        if (!glass) { LookHost(lookId = "win11") { _ -> PcDesktop(lite, 0f) }; return@BoxWithConstraints }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Canvas(Modifier.fillMaxSize()) { val r = 15.dp.toPx(); val cr = androidx.compose.ui.geometry.CornerRadius(r); val st = { w: Float -> androidx.compose.ui.graphics.drawscope.Stroke(w) }
                    if (!lite && glow > .02f) for (i in 5 downTo 1) drawRoundRect(neon.copy(alpha = .10f * glow), cornerRadius = cr, style = st(i * 5.dp.toPx() * glow.coerceAtLeast(.3f)))
                    // the crystal: clear, darker below, a bright bevel on its upper edge and a dim one on its lower
                    drawRoundRect(Brush.linearGradient(listOf(Color(0x59FFFFFF), Color(0x1FBFD8FF), Color(0x40101826), Color(0x33FFFFFF)), Offset.Zero, Offset(size.width, size.height)), cornerRadius = cr)
                    drawRoundRect(Brush.verticalGradient(listOf(Color(0xE6FFFFFF), Color(0x33FFFFFF), Color(0x1AFFFFFF), Color(0x80FFFFFF))), Offset(.8f, .8f), Size(size.width - 1.6f, size.height - 1.6f), cr, style = st(1.4.dp.toPx()))
                    if (glow > .02f) drawRoundRect(neon.copy(alpha = .35f + .6f * glow), Offset(2.2.dp.toPx(), 2.2.dp.toPx()), Size(size.width - 4.4.dp.toPx(), size.height - 4.4.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(r - 2.2.dp.toPx()), style = st(1.2.dp.toPx())) }
                Box(Modifier.fillMaxSize().padding(wide).clip(RoundedCornerShape(8.dp))) { LookHost(lookId = "win11") { _ -> PcDesktop(lite, clear) }
                    if (!lite) Canvas(Modifier.fillMaxSize()) { val p = androidx.compose.ui.graphics.Path().apply { moveTo(size.width * .58f, 0f); lineTo(size.width * .86f, 0f); lineTo(size.width * .52f, size.height); lineTo(size.width * .24f, size.height); close() }; drawPath(p, Brush.verticalGradient(listOf(Color(0x14FFFFFF), Color(0x03FFFFFF)))) } }
                val rain = if (LauncherPrefs.lxOn("pc.drops", true)) rememberWx()?.rain ?: 0f else 0f
                if (rain > 0f) GlassDrops(rain, lite)
            }
            if (foot) Canvas(Modifier.width(230.dp).height(34.dp)) { val w = size.width; val h = size.height; drawRect(Brush.horizontalGradient(listOf(Color(0x33FFFFFF), Color(0x99FFFFFF), Color(0x26FFFFFF)), w * .42f, w * .58f), Offset(w * .42f, 0f), Size(w * .16f, h * .66f)); drawOval(neon.copy(alpha = .25f * glow), Offset(-w * .06f, h * .48f), Size(w * 1.12f, h * .56f)); drawOval(Brush.verticalGradient(listOf(Color(0xB3FFFFFF), Color(0x40AFC6E8))), Offset(0f, h * .56f), Size(w, h * .34f)); drawOval(Color(0xCCFFFFFF), Offset(0f, h * .56f), Size(w, h * .34f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f)) }
        } }
}

/** Drops on the computer's glass: they gather, and the heavy ones run down leaving a trail. */
@Composable
private fun GlassDrops(rain: Float, lite: Boolean) {
    var t by remember { mutableFloatStateOf(0f) }; val s = remember { FloatArray(400) { kotlin.random.Random(it * 17 + 3).nextFloat() } }; val n = ((if (lite) 16 else 54) * rain).toInt()
    com.umutk.pulse.LaunchedVisible(Unit) { while (true) { delay(33); t += .033f } }
    Canvas(Modifier.fillMaxSize()) { val u = density
        for (i in 0 until n) { val run = i % 6 == 0; val life = 6f + s[i] * 7f; val k = ((t / life + s[i + 100]) % 1f); val gen = kotlin.math.floor(t / life + s[i + 100]).toInt(); val x = s[(i * 7 + gen * 13) % 400] * size.width; val y0 = s[(i * 11 + gen * 5) % 400] * size.height * .85f; val r = (1.6f + s[i + 200] * 3.2f) * u * (if (run) 1.15f else kotlin.math.min(1f, k * 5f))
            val y = if (run) y0 + (k * k) * size.height * .8f else y0; val a = if (k > .9f) (1f - k) * 10f else 1f; if (y > size.height) continue
            if (run) drawLine(Brush.verticalGradient(listOf(Color.Transparent, Color(0x40DCEBFF)), y0, y), Offset(x, y0), Offset(x, y), r * .8f, androidx.compose.ui.graphics.StrokeCap.Round, alpha = a)
            drawOval(Brush.radialGradient(listOf(Color(0x14FFFFFF), Color(0x55081424)), Offset(x, y - r * .3f), r * 1.2f), Offset(x - r, y - r), Size(r * 2, r * 2.3f), alpha = a); drawOval(Color(0x59FFFFFF), Offset(x - r * .8f, y + r * .5f), Size(r * 1.6f, r * .7f), alpha = a * .7f); drawCircle(Color.White, r * .24f, Offset(x - r * .35f, y - r * .35f), a * .95f) } }
}

@Composable
private fun PcDesktop(lite: Boolean, clear: Float) {
    val ctx = LocalContext.current; var pop by remember { mutableStateOf(Pop.NONE) }; var picked by remember { mutableStateOf("") }; val none = remember { MutableInteractionSource() }; var menu by remember { mutableStateOf<Offset?>(null) }; var barMenu by remember { mutableStateOf<String?>(null) }; val ac = PcLook.accent()
    fun open(route: String) { pop = Pop.NONE; menu = null; barMenu = null; VirtualPc.open(route); VirtualPc.keep(ctx) }
    fun flip(p: Pop) { menu = null; barMenu = null; pop = if (pop == p) Pop.NONE else p }
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val w = maxWidth; val h = maxHeight - 44.dp; val pw = constraints.maxWidth; val ph = constraints.maxHeight; val pick = LauncherPrefs.lxInt("pc.wall", 0)
        val pic by produceState<Pair<ImageBitmap, Soft>?>(null, pick, pw / 200, ph / 200) { if (pw > 0 && ph > 0) value = withContext(Dispatchers.IO) { val b = PcLook.picture(ctx, pw, ph); val k = maxOf(pw / b.width.toFloat(), ph / b.height.toFloat()); val cw = (pw / k).toInt().coerceIn(1, b.width); val ch = (ph / k).toInt().coerceIn(1, b.height)
            val cut = Bitmap.createBitmap(b, (b.width - cw) / 2, (b.height - ch) / 2, cw, ch); val mid = Bitmap.createScaledBitmap(cut, 40, (40 * ch / cw).coerceIn(4, 90), true); cut.asImageBitmap() to Soft(Bitmap.createScaledBitmap(mid, 14, (14 * ch / cw).coerceIn(3, 32), true).asImageBitmap()) } }
        val soft = pic?.second?.takeIf { !lite }; soft?.size = Size(pw.toFloat(), ph.toFloat())
        CompositionLocalProvider(LocalSoft provides soft) {
            pic?.first.let { p -> if (p != null) androidx.compose.foundation.Image(p, null, Modifier.fillMaxSize().onGloballyPositioned { soft?.at = it.positionInRoot() }, contentScale = androidx.compose.ui.layout.ContentScale.Crop, alpha = 1f - clear) else Box(Modifier.fillMaxSize().background(Color(0xFF0A1B3D).copy(alpha = 1f - clear))) }
            var root by remember { mutableStateOf(Offset.Zero) }
            // the icons stand in columns from the upper left
            Box(Modifier.size(w, h).onGloballyPositioned { root = it.positionInRoot() }.pointerInput(Unit) { detectTapGestures(onLongPress = { menu = it; pop = Pop.NONE; barMenu = null }) { picked = ""; pop = Pop.NONE; menu = null; barMenu = null } }) {
                if (!LauncherPrefs.lxOn("pc.bare", false)) { val iz = PcLook.icons(); val cell = iz + 44.dp; val rows = ((h - 8.dp) / (iz + 42.dp)).toInt().coerceAtLeast(1); val by = LauncherPrefs.lxStr("pc.sort", "")
                    Row(Modifier.padding(6.dp)) { VirtualPc.APPS.filter { it.desk }.let { l -> if (by == "name") l.sortedBy { tr(it.en, it.trName) } else l }.chunked(rows).forEach { col -> Column { col.forEach { a -> val on = picked == a.route
                        Column(Modifier.width(cell).height(iz + 42.dp).clip(RoundedCornerShape(4.dp)).background(if (on) Color(0x33FFFFFF) else Color.Transparent).border(1.dp, if (on) Color(0x55FFFFFF) else Color.Transparent, RoundedCornerShape(4.dp)).pointerInput(a.route) { detectTapGestures(onDoubleTap = { open(a.route) }) { if (picked == a.route) open(a.route) else picked = a.route } }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            PcPic(a.route, iz); Text(tr(a.en, a.trName), color = Color.White, fontSize = 10.5.sp, lineHeight = 12.sp, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp), style = TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, Offset(0f, 1f), 4f))) } } } } } } }
            Box(Modifier.size(w, h).clipToBounds()) { VirtualPc.wins.forEach { x -> key(x.id) { if (!x.min && pop != Pop.TASKS) Box(Modifier.zIndex(x.z.toFloat())) { PcWindow(x, w, h, lite) } } }
                VirtualPc.ghost?.let { g -> Box(Modifier.zIndex(VirtualPc.wins.maxOfOrNull { it.z }?.toFloat()?.minus(.5f) ?: 0f).offset(w * g.left, h * g.top).size(w * (g.right - g.left), h * (g.bottom - g.top)).padding(5.dp).pane(8.dp, ac.copy(alpha = .28f))) } }
            if (pop == Pop.TASKS) PcTasks(w, h) { pop = Pop.NONE }
            else if (pop != Pop.NONE || barMenu != null) Box(Modifier.size(w, h).clickable(none, null) { pop = Pop.NONE; barMenu = null })
            val rise = Modifier.align(Alignment.BottomCenter).padding(bottom = 50.dp); val side = Modifier.align(Alignment.BottomEnd).padding(bottom = 50.dp, end = 6.dp)
            when (pop) { Pop.START -> Box(rise) { PcStart(w, h, { pop = Pop.NONE }, { pop = Pop.SEARCH }) { open(it) } }; Pop.SEARCH -> Box(rise) { PcSearch(w, h, { pop = Pop.NONE }) { open(it) } }; Pop.WIDGETS -> Box(Modifier.align(Alignment.BottomStart).padding(bottom = 50.dp, start = 6.dp)) { PcWidgets(w, h) { open(it) } }
                Pop.QUICK -> Box(side) { PcQuick(w, { pop = Pop.LOOK }) { open(it) } }; Pop.CALENDAR -> Box(side) { PcCalendar(w, h) }; Pop.LOOK -> Box(side) { PcPersonal(w, h) }; else -> {} }
            menu?.let { m -> PcMenu(m, w, h, { menu = null }, listOf(Triple("sizes", tr("Icon size", "Simge boyutu")) { LauncherPrefs.setLx(ctx, "pc.icons", when (LauncherPrefs.lxStr("pc.icons", "m")) { "s" -> "m"; "m" -> "l"; else -> "s" }) }, Triple("sort", tr("Sort by name", "Ada göre sırala")) { LauncherPrefs.setLx(ctx, "pc.sort", if (LauncherPrefs.lxStr("pc.sort", "") == "name") "" else "name") },
                Triple("view", tr("Show icons", "Simgeleri göster")) { LauncherPrefs.setLx(ctx, "pc.bare", !LauncherPrefs.lxOn("pc.bare", false)) }, Triple("image", tr("Next background", "Sonraki arka plan")) { LauncherPrefs.setLx(ctx, "pc.wall", (LauncherPrefs.lxInt("pc.wall", 0) + 1) % (PcLook.walls().size + 1)) }, Triple("terminal", tr("Open in Terminal", "Terminalde aç")) { open("page:cmd") },
                Triple("laptop", tr("Display settings", "Görüntü ayarları")) { open("winsettings") }, Triple("palette", tr("Personalise", "Kişiselleştir")) { pop = Pop.LOOK })) }
            barMenu?.let { r -> val x = VirtualPc.wins.firstOrNull { it.start == r }; val pinned = VirtualPc.onBar(r); Column(rise.width(190.dp).pane(8.dp).padding(4.dp)) { @Composable fun Item(i: String, n: String, go: () -> Unit) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).clickable { barMenu = null; go() }.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { PIcon(i, Color.White, 15.dp); Label(n, 12.5f, modifier = Modifier.padding(start = 11.dp)) }
                Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { PcPic(r, 16.dp); Label(x?.title ?: VirtualPc.of(r)?.let { tr(it.en, it.trName) } ?: r, 12.5f, modifier = Modifier.padding(start = 10.dp)) }
                Item("pin", if (pinned) tr("Unpin from taskbar", "Görev çubuğundan kaldır") else tr("Pin to taskbar", "Görev çubuğuna sabitle")) { VirtualPc.pinBar(ctx, r, !pinned) }; if (x != null) Item("close", tr("Close window", "Pencereyi kapat")) { VirtualPc.wins.remove(x); VirtualPc.keep(ctx) } else Item("window", tr("Open", "Aç")) { open(r) } } }
            PcBar(Modifier.align(Alignment.BottomCenter), w, pop, ::flip, { barMenu = it; pop = Pop.NONE; menu = null }) { a -> pop = Pop.NONE; barMenu = null; val x = VirtualPc.wins.firstOrNull { it.start == a }; if (x == null) open(a) else if (!x.min && VirtualPc.inFront() === x) x.min = true else VirtualPc.front(x) }
        }
    }
}

@Composable
private fun PcMenu(at: Offset, w: Dp, h: Dp, close: () -> Unit, items: List<Triple<String, String, () -> Unit>>) { val d = LocalDensity.current; val a = remember { Animatable(0f) }; LaunchedEffect(at) { a.snapTo(0f); a.animateTo(1f, tween(140)) }; val tall = 34.dp * items.size + 10.dp
    Column(Modifier.offset(with(d) { at.x.toDp() }.coerceAtMost((w - 206.dp).coerceAtLeast(0.dp)), with(d) { at.y.toDp() }.coerceAtMost((h - tall).coerceAtLeast(0.dp))).graphicsLayer { alpha = a.value; translationY = (a.value - 1f) * 24f }.width(200.dp).pane(8.dp).padding(5.dp)) {
        items.forEach { (i, n, go) -> Row(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(5.dp)).clickable { close(); go() }.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) { PIcon(i, Color.White, 15.dp); Label(n, 12.5f, modifier = Modifier.padding(start = 11.dp)) } } }
}

@Composable
private fun PcWindow(x: VirtualPc.Win, aw: Dp, ah: Dp, lite: Boolean) {
    val ctx = LocalContext.current; val d = LocalDensity.current; val front = VirtualPc.inFront() === x; val a = remember { Animatable(if (lite) 1f else 0f) }; LaunchedEffect(Unit) { a.animateTo(1f, tween(190)) }; var snaps by remember { mutableStateOf(false) }
    val fw = if (x.max) aw else (aw * x.w).coerceAtLeast(150.dp); val fh = if (x.max) ah else (ah * x.h).coerceAtLeast(110.dp); val shape = RoundedCornerShape(if (x.max) 0.dp else 8.dp); val skin = remember { frameSkin("win11") }
    Box(Modifier.offset(if (x.max) 0.dp else aw * x.x, if (x.max) 0.dp else ah * x.y).size(fw, fh)) {
    Column(Modifier.fillMaxSize().graphicsLayer { alpha = a.value; val s = .92f + .08f * a.value; scaleX = s; scaleY = s }.then(if (lite || x.max) Modifier else Modifier.shadow(if (front) 20.dp else 6.dp, shape)).pane(if (x.max) 0.dp else 8.dp, if (front) Color(0xD9202329) else Color(0xF226282C), !x.max)
        .pointerInput(x.id) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial); if (e.type == androidx.compose.ui.input.pointer.PointerEventType.Press) VirtualPc.front(x) } } }) {
        Row(Modifier.fillMaxWidth().height(32.dp).pointerInput(x.id, aw, ah) { detectDragGestures(onDragStart = { if (x.max) { x.max = false; x.y = 0f }; x.back?.let { b -> x.w = b[2]; x.h = b[3]; x.back = null } }, onDragCancel = { VirtualPc.ghost = null }, onDragEnd = { VirtualPc.ghost?.let { g -> if (g.right - g.left > .9f && g.bottom - g.top > .9f) x.max = true else x.put(g) }; VirtualPc.ghost = null; x.y = x.y.coerceAtLeast(0f); VirtualPc.keep(ctx) }) { c, p -> c.consume(); x.x = (x.x + p.x / aw.toPx()).coerceIn(-x.w + .15f, .9f); x.y = (x.y + p.y / ah.toPx()).coerceIn(-.05f, .92f)
                // near an edge the place it would take shows itself: a half, a quarter, the whole
                val l = x.x < -.06f; val r = x.x + x.w > 1.06f; val low = x.y + x.h > 1.10f; val top = x.y <= -.02f
                VirtualPc.ghost = when { l && top -> Rect(0f, 0f, .5f, .5f); r && top -> Rect(.5f, 0f, 1f, .5f); l && low -> Rect(0f, .5f, .5f, 1f); r && low -> Rect(.5f, .5f, 1f, 1f); l -> Rect(0f, 0f, .5f, 1f); r -> Rect(.5f, 0f, 1f, 1f); top -> Rect(0f, 0f, 1f, 1f); else -> null } } }
            .pointerInput(x.id) { detectTapGestures(onDoubleTap = { x.max = !x.max; VirtualPc.keep(ctx) }, onLongPress = { snaps = !snaps }) }, verticalAlignment = Alignment.CenterVertically) {
            if (x.route != x.start) Box(Modifier.size(30.dp).clickable { x.route = x.start }, contentAlignment = Alignment.Center) { PIcon("back", Color.White, 14.dp) } else Box(Modifier.padding(start = 10.dp, end = 3.dp)) { PcPic(x.start, 16.dp) }
            Label(x.title, 12f, if (front) Color.White else Color(0xFF8D9096), Modifier.padding(start = 5.dp).weight(1f))
            Caption(skin, 0) { x.min = true; VirtualPc.keep(ctx) }; Caption(skin, 1) { x.max = !x.max; VirtualPc.keep(ctx) }; Caption(skin, 2) { VirtualPc.wins.remove(x); VirtualPc.keep(ctx) } }
        Box(Modifier.weight(1f).fillMaxWidth().clipToBounds().background(Color(0xFF1C1C1C))) {
            // a page is laid out at the width of a phone and shown smaller where the window is narrower, so nothing is cut
            val fit = (fw / 400.dp).coerceIn(.42f, 1f)
            Box(Modifier.fillMaxSize().then(if (fit < 1f) Modifier.layout { m, c -> val p = m.measure(androidx.compose.ui.unit.Constraints.fixed((c.maxWidth / fit).toInt(), (c.maxHeight / fit).toInt())); layout(c.maxWidth, c.maxHeight) { p.placeWithLayer(0, 0) { scaleX = fit; scaleY = fit; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f) } } } else Modifier)) {
                CompositionLocalProvider(LocalOpenTool provides { id -> x.route = id.ifEmpty { x.start } }, LocalSoft provides null) { SubScreen(x.route) { if (x.route != x.start) x.route = x.start else VirtualPc.wins.remove(x) } } }
            if (!x.max) Box(Modifier.align(Alignment.BottomEnd).size(26.dp).pointerInput(x.id, aw, ah) { detectDragGestures(onDragEnd = { VirtualPc.keep(ctx) }) { c, p -> c.consume(); with(d) { x.w = (x.w + p.x / aw.toPx()).coerceIn(.25f, 1f); x.h = (x.h + p.y / ah.toPx()).coerceIn(.2f, 1f) } } }) } }
        // the snap layouts
        if (snaps) Row(Modifier.align(Alignment.TopEnd).padding(top = 34.dp, end = 4.dp).pane(8.dp).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(listOf(Rect(0f, 0f, .5f, 1f), Rect(.5f, 0f, 1f, 1f)), listOf(Rect(0f, 0f, .64f, 1f), Rect(.64f, 0f, 1f, 1f)), listOf(Rect(0f, 0f, .5f, .5f), Rect(.5f, 0f, 1f, .5f), Rect(0f, .5f, .5f, 1f), Rect(.5f, .5f, 1f, 1f))).forEach { set -> Box(Modifier.size(58.dp, 38.dp)) { set.forEach { g -> Box(Modifier.offset(58.dp * g.left, 38.dp * g.top).size(58.dp * (g.right - g.left), 38.dp * (g.bottom - g.top)).padding(1.5.dp).clip(RoundedCornerShape(3.dp)).background(Color(0x40FFFFFF)).clickable { snaps = false; x.put(g); VirtualPc.keep(ctx) }) } } } }
    }
}

/** Every window side by side, and those put away. */
@Composable
private fun PcTasks(w: Dp, h: Dp, close: () -> Unit) { val ctx = LocalContext.current; val a = remember { Animatable(0f) }; LaunchedEffect(Unit) { a.animateTo(1f, tween(200)) }
    Box(Modifier.size(w, h).graphicsLayer { alpha = a.value }.background(Color(0x99000000)).clickable(remember { MutableInteractionSource() }, null, onClick = close).padding(12.dp), contentAlignment = Alignment.Center) { val n = if (w > 520.dp) 3 else 2; val cw = (w - 24.dp) / n - 10.dp
        if (VirtualPc.wins.isEmpty()) PIcon("windows", Color(0x66FFFFFF), 46.dp)
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) { VirtualPc.wins.sortedByDescending { it.z }.chunked(n).forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { r.forEach { x ->
            Column(Modifier.graphicsLayer { val s = .9f + .1f * a.value; scaleX = s; scaleY = s }.width(cw).pane(8.dp).clickable { VirtualPc.front(x); close() }) {
                Row(Modifier.padding(start = 9.dp), verticalAlignment = Alignment.CenterVertically) { PcPic(x.start, 15.dp); Label(x.title, 11.5f, modifier = Modifier.padding(start = 7.dp).weight(1f)); Box(Modifier.size(30.dp).clickable { VirtualPc.wins.remove(x); VirtualPc.keep(ctx) }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 11.dp) } }
                Box(Modifier.fillMaxWidth().height(cw * .6f).background(Color(0xFF1C1C1C)), contentAlignment = Alignment.Center) { if (x.min) PcPic(x.start, 40.dp) else Box(Modifier.fillMaxSize().clipToBounds().layout { m, c -> val z = 420.dp.toPx(); val f = c.maxWidth / z; val p = m.measure(androidx.compose.ui.unit.Constraints.fixed(z.toInt(), (c.maxHeight / f).toInt())); layout(c.maxWidth, c.maxHeight) { p.placeWithLayer(0, 0) { scaleX = f; scaleY = f; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f) } } }) { SubScreen(x.route) {} }
                    Box(Modifier.fillMaxSize().clickable { VirtualPc.front(x); close() }) } } } } } }
    } }

private fun battery(c: Context): Pair<Int, Boolean> { val i = c.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED)); val l = i?.getIntExtra("level", 0) ?: 0; val s = i?.getIntExtra("scale", 100) ?: 100; return l * 100 / s.coerceAtLeast(1) to ((i?.getIntExtra("plugged", 0) ?: 0) != 0) }

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PcBar(modifier: Modifier, w: Dp, pop: Pop, flip: (Pop) -> Unit, menu: (String) -> Unit, onApp: (String) -> Unit) {
    val ctx = LocalContext.current; val ac = PcLook.accent(); var now by remember { mutableLongStateOf(System.currentTimeMillis()) }; var bat by remember { mutableStateOf(100 to false) }; com.umutk.pulse.LaunchedVisible(Unit) { while (true) { now = System.currentTimeMillis(); bat = battery(ctx); delay(15_000) } }
    val small = w < 430.dp; val room = ((w - if (small) 200.dp else if (w > 560.dp) 500.dp else 400.dp) / 40.dp).toInt().coerceIn(1, 14); val mine = VirtualPc.bar(); val list = (mine + VirtualPc.wins.map { it.start }).distinct().let { l -> if (l.size <= room) l else (VirtualPc.wins.map { it.start } + mine).distinct().take(room) }; val soft = Color(0x24FFFFFF); val f = DeskWeather.now
    Box(modifier.fillMaxWidth().height(44.dp).pane(0.dp, Color(0xBF1C1F24), false)) {
        Box(Modifier.fillMaxWidth().height(.7.dp).background(Color(0x33FFFFFF)))
        @Composable fun Btn(on: Boolean, click: () -> Unit, long: (() -> Unit)? = null, body: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) { val press = remember { MutableInteractionSource() }; val down by press.collectIsPressedAsState(); val z by androidx.compose.animation.core.animateFloatAsState(if (down) .82f else 1f, label = "press")
            Box(Modifier.size(40.dp).padding(2.dp).clip(RoundedCornerShape(5.dp)).background(if (on) soft else Color.Transparent).combinedClickable(press, null, onLongClick = long, onClick = click), contentAlignment = Alignment.Center) { Box(Modifier.fillMaxSize().graphicsLayer { scaleX = z; scaleY = z }, contentAlignment = Alignment.Center, content = body) } }
        if (!small) Row(Modifier.align(Alignment.CenterStart).padding(start = 5.dp).clip(RoundedCornerShape(5.dp)).background(if (pop == Pop.WIDGETS) soft else Color.Transparent).clickable { flip(Pop.WIDGETS) }.padding(horizontal = 7.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { if (f != null) { com.umutk.pulse.extras.weather.WeatherGlyph(f.code, 22.dp, day = f.isDay); Column(Modifier.padding(start = 7.dp).width(66.dp)) { Label(com.umutk.pulse.extras.weather.WeatherFmt.temp(f.temp, com.umutk.pulse.extras.weather.WeatherStore.units(ctx) == "f"), 11f); Label(com.umutk.pulse.extras.weather.WeatherApi.condition(f.code), 10f, dimInk) } } else PcPic("weather", 21.dp) }
        Row(Modifier.align(if (small) Alignment.CenterStart else Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
            Btn(pop == Pop.START, { flip(Pop.START) }) { Canvas(Modifier.size(20.dp)) { val g = size.width * .07f; val s = (size.width - g) / 2; for (i in 0..1) for (j in 0..1) drawRoundRect(Brush.linearGradient(listOf(Color(0xFF7FE6FF), Color(0xFF1484E0)), Offset.Zero, Offset(size.width, size.height)), Offset(i * (s + g), j * (s + g)), Size(s, s), androidx.compose.ui.geometry.CornerRadius(1.5f)) } }
            if (w > 560.dp) Row(Modifier.padding(horizontal = 4.dp).width(130.dp).height(29.dp).clip(CircleShape).background(Color(0x33FFFFFF)).border(.7.dp, Color(0x33FFFFFF), CircleShape).clickable { flip(Pop.SEARCH) }.padding(horizontal = 11.dp), verticalAlignment = Alignment.CenterVertically) { PIcon("search", Color.White, 14.dp); Label(tr("Search", "Ara"), 12f, dimInk, Modifier.padding(start = 8.dp)) } else if (!small) Btn(pop == Pop.SEARCH, { flip(Pop.SEARCH) }) { PIcon("search", Color.White, 18.dp) }
            Btn(pop == Pop.TASKS, { flip(Pop.TASKS) }) { Canvas(Modifier.size(18.dp)) { val r = androidx.compose.ui.geometry.CornerRadius(2.5f * density); drawRoundRect(Color(0x99FFFFFF), Offset(size.width * .3f, 0f), Size(size.width * .7f, size.height * .72f), r); drawRoundRect(Color.White, Offset(0f, size.height * .28f), Size(size.width * .7f, size.height * .72f), r) } }
            list.forEach { r -> val x = VirtualPc.wins.firstOrNull { it.start == r }; val on = x != null && !x.min && VirtualPc.inFront() === x; val wide by androidx.compose.animation.core.animateDpAsState(if (on) 16.dp else 6.dp, label = "mark")
                Btn(on, { onApp(r) }, { menu(r) }) { PcPic(r, 23.dp); if (x != null) Box(Modifier.align(Alignment.BottomCenter).size(wide, 2.6.dp).clip(CircleShape).background(if (on) ac else Color(0xFF9DA3AB))) } } }
        Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.clip(RoundedCornerShape(5.dp)).background(if (pop == Pop.QUICK) soft else Color.Transparent).clickable { flip(Pop.QUICK) }.padding(horizontal = 6.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { PIcon("wifi", Color.White, 14.dp); if (!small) PIcon("volume", Color.White, 14.dp)
                Canvas(Modifier.size(19.dp, 11.dp)) { val r = androidx.compose.ui.geometry.CornerRadius(2.4f * density); val bw = size.width - 2.6f * density; drawRoundRect(Color.White, Offset(.6f * density, .6f * density), Size(bw - 1.2f * density, size.height - 1.2f * density), r, style = androidx.compose.ui.graphics.drawscope.Stroke(1.1f * density)); drawRoundRect(if (bat.second) Color(0xFF6CCB5F) else if (bat.first < 20) Color(0xFFFF6B5E) else Color.White, Offset(2.2f * density, 2.2f * density), Size((bw - 4.4f * density) * bat.first / 100f, size.height - 4.4f * density), androidx.compose.ui.geometry.CornerRadius(1f * density)); drawRect(Color.White, Offset(size.width - 2f * density, size.height * .32f), Size(1.6f * density, size.height * .36f)) } }
            Column(Modifier.clip(RoundedCornerShape(5.dp)).background(if (pop == Pop.CALENDAR) soft else Color.Transparent).clickable { flip(Pop.CALENDAR) }.padding(horizontal = 6.dp, vertical = 5.dp), horizontalAlignment = Alignment.End) { val l = java.util.Locale.getDefault(); Label(java.text.SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm" else "h:mm a", l).format(now), 11f); Label(java.text.SimpleDateFormat(if (small) "dd.MM" else "dd.MM.yyyy", l).format(now), 11f) }
            // the sliver at the very edge shows the desktop
            Box(Modifier.width(7.dp).height(44.dp).clickable { val open = VirtualPc.wins.any { !it.min }; VirtualPc.wins.forEach { it.min = open }; flip(Pop.NONE) }.padding(vertical = 13.dp)) { Box(Modifier.width(.8.dp).height(18.dp).background(Color(0x55FFFFFF))) } } }
}

private class Out(val name: String, val pkg: String, val icon: ImageBitmap?)
private var phoneApps: List<Out> = emptyList()
private fun phoneApps(ctx: Context): List<Out> { if (phoneApps.isNotEmpty()) return phoneApps
    phoneApps = runCatching { val pm = ctx.packageManager; pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0).filter { it.activityInfo.packageName != ctx.packageName }.distinctBy { it.activityInfo.packageName }.map { r -> val b = Bitmap.createBitmap(72, 72, Bitmap.Config.ARGB_8888); runCatching { r.loadIcon(pm).apply { setBounds(0, 0, 72, 72); draw(android.graphics.Canvas(b)) } }; Out(r.loadLabel(pm).toString(), r.activityInfo.packageName, b.asImageBitmap()) }.sortedBy { it.name.lowercase() } }.getOrDefault(emptyList()); return phoneApps }
private fun launch(c: Context, p: String) { runCatching { c.packageManager.getLaunchIntentForPackage(p)?.let { c.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } } }

@Composable
private fun Rising(content: @Composable () -> Unit) { val a = remember { Animatable(0f) }; LaunchedEffect(Unit) { a.animateTo(1f, tween(210, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }; Box(Modifier.graphicsLayer { translationY = (1f - a.value) * 90f; alpha = a.value }) { content() } }

@Composable
private fun Cell(name: String, click: () -> Unit, pic: @Composable () -> Unit) = Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable(onClick = click).padding(vertical = 8.dp, horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) { pic(); Label(name, 10.5f, modifier = Modifier.padding(top = 5.dp), align = TextAlign.Center) }

/** The Start menu: the pinned apps, the newest pictures and files, every app from A to Z, and the phone's own apps, which open beside the computer. */
@Composable
private fun PcStart(w: Dp, h: Dp, close: () -> Unit, search: () -> Unit, open: (String) -> Unit) = Rising {
    val ctx = LocalContext.current; var every by remember { mutableStateOf(false) }; var power by remember { mutableStateOf(false) }; val pw = minOf(w - 12.dp, 460.dp); val n = ((pw - 28.dp) / 74.dp).toInt().coerceAtLeast(3)
    val phone by produceState(phoneApps, every) { if (every) value = withContext(Dispatchers.IO) { phoneApps(ctx) } }; val fresh by produceState(emptyList<com.umutk.pulse.RecentFile>()) { value = withContext(Dispatchers.IO) { com.umutk.pulse.recentFiles(ctx, "image", 4) } }
    Column(Modifier.width(pw).height(minOf(h - 12.dp, 540.dp)).pane(9.dp).clickable(remember { MutableInteractionSource() }, null) { power = false }) {
        Row(Modifier.padding(14.dp).fillMaxWidth().clip(CircleShape).background(Color(0x40000000)).border(1.dp, Color(0x26FFFFFF), CircleShape).clickable(onClick = search).padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { PIcon("search", dimInk, 15.dp); Label(tr("Search", "Ara"), 13f, dimInk, Modifier.padding(start = 10.dp)) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) { Label(if (every) tr("All", "Tümü") else tr("Pinned", "Sabitlenen"), 13f, modifier = Modifier.weight(1f), bold = true); Row(Modifier.clip(RoundedCornerShape(5.dp)).background(Color(0x1FFFFFFF)).clickable { every = !every }.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) { PIcon(if (every) "back" else "apps", Color.White, 13.dp) } }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp)) {
            if (!every) { VirtualPc.APPS.filter { it.pinned }.chunked(n).forEach { r -> Row { r.forEach { x -> Box(Modifier.weight(1f)) { Cell(tr(x.en, x.trName), { open(x.route) }) { PcPic(x.route, 30.dp) } } }; repeat(n - r.size) { Box(Modifier.weight(1f)) } } }
                if (fresh.isNotEmpty()) { Label(tr("Recommended", "Önerilen"), 13f, modifier = Modifier.padding(start = 6.dp, top = 12.dp, bottom = 6.dp), bold = true); fresh.chunked(2).forEach { r -> Row { r.forEach { x -> Row(Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).clickable { open("win:gallery") }.padding(7.dp), verticalAlignment = Alignment.CenterVertically) { x.thumb?.let { androidx.compose.foundation.Image(it.asImageBitmap(), null, Modifier.size(34.dp).clip(RoundedCornerShape(4.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Crop) } ?: PcPic("win:gallery", 30.dp); Label(x.name, 11f, modifier = Modifier.padding(start = 9.dp)) } }; if (r.size == 1) Box(Modifier.weight(1f)) } } } }
            else { (VirtualPc.APPS.map { Triple(tr(it.en, it.trName), it.route, null as Out?) } + phone.map { Triple(it.name, "", it) }).sortedBy { it.first.lowercase() }.groupBy { it.first.firstOrNull()?.uppercaseChar()?.takeIf { c -> c.isLetter() } ?: '#' }.forEach { (c, l) -> Label(c.toString(), 12f, PcLook.accent(), Modifier.padding(start = 9.dp, top = 8.dp, bottom = 2.dp), true)
                l.forEach { (name, route, o) -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).clickable { if (o == null) open(route) else { close(); launch(ctx, o.pkg) } }.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { if (o == null) PcPic(route, 24.dp) else o.icon?.let { androidx.compose.foundation.Image(it, null, Modifier.size(24.dp)) }; Label(name, 12.5f, modifier = Modifier.padding(start = 12.dp).weight(1f)); if (o != null) PIcon("phone", Color(0x88FFFFFF), 12.dp) } } } } }
        if (power) Column(Modifier.align(Alignment.End).padding(end = 10.dp).width(170.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xF0282C33)).border(1.dp, Color(0x30FFFFFF), RoundedCornerShape(7.dp)).padding(4.dp)) { @Composable fun P(i: String, t: String, go: () -> Unit) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).clickable(onClick = go).padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { PIcon(i, Color.White, 14.dp); Label(t, 12.5f, modifier = Modifier.padding(start = 11.dp)) }
            fun off() { VirtualPc.keep(ctx); DesktopWindows.list.firstOrNull { it.start == "win:pc" }?.let { DesktopWindows.close(it) } }
            P("sleep", tr("Sleep", "Uyku")) { close(); off() }; P("power", tr("Shut down", "Kapat")) { VirtualPc.wins.clear(); close(); off() }; P("refresh", tr("Restart", "Yeniden başlat")) { VirtualPc.wins.clear(); VirtualPc.keep(ctx); close() } }
        Row(Modifier.fillMaxWidth().background(Color(0x33000000)).padding(horizontal = 18.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { LinuxUser.Avatar(28.dp); Label(LinuxUser.name(LauncherPrefs.look), 12.5f, modifier = Modifier.padding(start = 10.dp).weight(1f))
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(5.dp)).clickable { open("winsettings") }, contentAlignment = Alignment.Center) { PIcon("settings", Color.White, 17.dp) }; Box(Modifier.size(34.dp).clip(RoundedCornerShape(5.dp)).clickable { power = !power }, contentAlignment = Alignment.Center) { PIcon("power", Color.White, 17.dp) } }
    }
}

/** The search: the computer's apps, the phone's, a sum worked out, the web. */
@Composable
private fun PcSearch(w: Dp, h: Dp, close: () -> Unit, open: (String) -> Unit) = Rising {
    val ctx = LocalContext.current; var q by remember { mutableStateOf("") }; val focus = remember { androidx.compose.ui.focus.FocusRequester() }; val ac = PcLook.accent(); val phone by produceState(phoneApps) { value = withContext(Dispatchers.IO) { phoneApps(ctx) } }; LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val mine = VirtualPc.APPS.filter { q.isBlank() && it.pinned || q.isNotBlank() && (tr(it.en, it.trName).contains(q.trim(), true) || it.en.contains(q.trim(), true)) }; val out = if (q.isBlank()) emptyList() else phone.filter { it.name.contains(q.trim(), true) }.take(12)
    fun web() { if (q.isBlank()) return; close(); runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://duckduckgo.com/?q=" + android.net.Uri.encode(q.trim()))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    Column(Modifier.width(minOf(w - 12.dp, 460.dp)).height(minOf(h - 12.dp, 480.dp)).pane(9.dp).clickable(remember { MutableInteractionSource() }, null) {}) {
        Row(Modifier.padding(14.dp).fillMaxWidth().clip(CircleShape).background(Color(0x40000000)).border(1.dp, ac.copy(alpha = .7f), CircleShape).padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { PIcon("search", dimInk, 15.dp); Box(Modifier.padding(start = 10.dp).weight(1f)) { if (q.isEmpty()) Label(tr("Search", "Ara"), 13f, dimInk)
            BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 13.sp), cursorBrush = SolidColor(ac), modifier = Modifier.fillMaxWidth().focusRequester(focus), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Go), keyboardActions = androidx.compose.foundation.text.KeyboardActions(onGo = { mine.firstOrNull()?.takeIf { q.isNotBlank() }?.let { open(it.route) } ?: out.firstOrNull()?.let { close(); launch(ctx, it.pkg) } ?: web() })) } }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
            @Composable fun Line(name: String, what: String, click: () -> Unit, pic: @Composable () -> Unit) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable(onClick = click).padding(horizontal = 9.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) { pic() }; Column(Modifier.padding(start = 12.dp)) { Label(name, 13f); Label(what, 10.5f, dimInk) } }
            sum(q)?.let { v -> Line(v, q.trim() + " =", { runCatching { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("", v)) } }) { PcPic("calculator", 26.dp) } }
            mine.forEach { Line(tr(it.en, it.trName), tr("App", "Uygulama"), { open(it.route) }) { PcPic(it.route, 26.dp) } }
            out.forEach { o -> Line(o.name, tr("On the phone", "Telefonda"), { close(); launch(ctx, o.pkg) }) { o.icon?.let { androidx.compose.foundation.Image(it, null, Modifier.size(26.dp)) } } }
            if (q.isNotBlank()) Line(q.trim(), tr("Search the web", "Web'de ara"), ::web) { PcPic("browser", 26.dp) } }
    }
}
/** A plain sum typed into the search (+ − × ÷ and brackets), or null. */
private fun sum(q: String): String? { val s = q.replace(" ", "").replace('×', '*').replace('÷', '/').replace(',', '.'); if (s.length < 3 || s.any { it !in "0123456789.+-*/()" } || s.none { it in "+-*/" }) return null; var i = 0
    fun expr(): Double { fun atom(): Double { if (i < s.length && s[i] == '-') { i++; return -atom() }; if (i < s.length && s[i] == '(') { i++; val v = expr(); if (i < s.length && s[i] == ')') i++ else error("("); return v }; val a = i; while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++; return s.substring(a, i).toDouble() }
        fun term(): Double { var v = atom(); while (i < s.length && s[i] in "*/") { val o = s[i++]; val b = atom(); v = if (o == '*') v * b else v / b }; return v }
        var v = term(); while (i < s.length && s[i] in "+-") { val o = s[i++]; val b = term(); v = if (o == '+') v + b else v - b }; return v }
    return runCatching { val v = expr(); check(i == s.length && v.isFinite()); if (v == Math.rint(v) && kotlin.math.abs(v) < 1e15) v.toLong().toString() else "%.8g".format(java.util.Locale.US, v).trimEnd('0').trimEnd('.') }.getOrNull() }

/** The widgets: the weather and its days, the calendar's day, the processor and the memory, the newest pictures. */
@Composable
private fun PcWidgets(w: Dp, h: Dp, open: (String) -> Unit) = Rising {
    val ctx = LocalContext.current; val f = DeskWeather.now; LaunchedEffect(Unit) { if (DeskWeather.now == null) runCatching { DeskWeather.read(ctx) } }; val fahr = com.umutk.pulse.extras.weather.WeatherStore.units(ctx) == "f"; val fmt = com.umutk.pulse.extras.weather.WeatherFmt
    var cpu by remember { mutableFloatStateOf(0f) }; var ram by remember { mutableFloatStateOf(0f) }; val past = remember { mutableStateListOf<Float>() }; com.umutk.pulse.LaunchedVisible(Unit) { while (true) { cpu = withContext(Dispatchers.IO) { runCatching { cpuFreqs().average().toFloat() }.getOrDefault(0f).let { if (it.isNaN()) 0f else it } }; val m = SkyFleet.memory(ctx); ram = 1f - m.availMem / m.totalMem.toFloat().coerceAtLeast(1f); past += cpu; if (past.size > 40) past.removeAt(0); delay(1200) } }
    val card = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0x33000000)).border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(8.dp)); val ac = PcLook.accent()
    Column(Modifier.width(minOf(w - 12.dp, 330.dp)).height(minOf(h - 12.dp, 560.dp)).pane(9.dp).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (f != null) Column(card.background(Brush.verticalGradient(listOf(Color(0xFF2470C0), Color(0xFF123A70)))).clickable { open("weather") }.padding(13.dp)) { Label(f.place, 12f); Row(verticalAlignment = Alignment.CenterVertically) { com.umutk.pulse.extras.weather.WeatherGlyph(f.code, 44.dp, day = f.isDay); Label(fmt.temp(f.temp, fahr), 32f, modifier = Modifier.padding(start = 10.dp)); Column(Modifier.padding(start = 12.dp)) { Label(com.umutk.pulse.extras.weather.WeatherApi.condition(f.code), 12f); Label("%" + f.humidity + "   " + fmt.wind(f.wind, fahr), 11f, Color(0xFFD5E4F7)) } }
            Row(Modifier.padding(top = 10.dp)) { f.days.take(5).forEach { d -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Label(runCatching { java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault()).format(java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(d.date)!!) }.getOrDefault(""), 10.5f); com.umutk.pulse.extras.weather.WeatherGlyph(d.code, 24.dp, day = true); Label(fmt.temp(d.max, fahr), 11f); Label(fmt.temp(d.min, fahr), 10f, Color(0xFFB9D0EC)) } } } }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { listOf(Triple(tr("Processor", "İşlemci"), cpu, "page:performance"), Triple(tr("Memory", "Bellek"), ram, "page:taskmgr")).forEachIndexed { i, (n, v, r) -> Column(Modifier.weight(1f).then(card).clickable { open(r) }.padding(12.dp)) { Label(n, 11.5f, dimInk); Label("${(v * 100).toInt()}%", 22f)
            if (i == 0) Canvas(Modifier.fillMaxWidth().height(28.dp)) { val p = androidx.compose.ui.graphics.Path(); past.forEachIndexed { k, q -> val x = size.width * k / 39f; val y = size.height * (1f - q); if (k == 0) p.moveTo(x, y) else p.lineTo(x, y) }; drawPath(p, ac, style = androidx.compose.ui.graphics.drawscope.Stroke(1.6f * density)) } else Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(Color(0x33FFFFFF))) { Box(Modifier.fillMaxWidth(v.coerceIn(0f, 1f)).height(6.dp).clip(CircleShape).background(ac)) } } } }
        val pics by produceState(emptyList<com.umutk.pulse.RecentFile>()) { value = withContext(Dispatchers.IO) { com.umutk.pulse.recentFiles(ctx, "image", 6) } }
        if (pics.isNotEmpty()) Column(card.clickable { open("win:gallery") }.padding(10.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { PcPic("win:gallery", 16.dp); Label(tr("Photos", "Fotoğraflar"), 11.5f, dimInk, Modifier.padding(start = 7.dp)) }; pics.chunked(3).forEach { r -> Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { r.forEach { x -> Box(Modifier.weight(1f).height(70.dp).clip(RoundedCornerShape(5.dp)).background(Color(0x22FFFFFF))) { x.thumb?.let { androidx.compose.foundation.Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) } } } } } }
        Row(card.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) { listOf("calculator", "notes", "clock", "music", "maps", "camera").forEach { r -> Box(Modifier.size(38.dp).clip(RoundedCornerShape(6.dp)).clickable { open(r) }, contentAlignment = Alignment.Center) { PcPic(r, 27.dp) } } }
    }
}

/** The quick settings: the phone's switches with their real state, brightness, sound, battery. */
@Composable
private fun PcQuick(w: Dp, look: () -> Unit, open: (String) -> Unit) = Rising { val ctx = LocalContext.current; val ac = PcLook.accent(); val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager }; val most = remember { am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1) }; var vol by remember { mutableFloatStateOf(am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) / most.toFloat()) }; val act = ctx as? android.app.Activity; var lit by remember { mutableFloatStateOf(act?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: runCatching { android.provider.Settings.System.getInt(ctx.contentResolver, "screen_brightness") / 255f }.getOrDefault(.5f)) }
    var tick by remember { mutableIntStateOf(0) }; com.umutk.pulse.LaunchedVisible(Unit) { while (true) { delay(900); tick++ } }; val bat = remember(tick / 10) { battery(ctx) }
    @Composable fun Tile(icon: String, name: String, on: Boolean, m: Modifier, click: () -> Unit) = Column(m, horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(6.dp)).background(if (on) ac else Color(0x24FFFFFF)).border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(6.dp)).clickable(onClick = click), contentAlignment = Alignment.Center) { PIcon(icon, if (on) Color(0xFF0B0D10) else Color.White, 18.dp) }; Label(name, 10.5f, modifier = Modifier.padding(top = 5.dp), align = TextAlign.Center) }
    fun go(s: String) { runCatching { ctx.startActivity(Intent(s).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    class T(val icon: String, val name: String, val on: Boolean, val run: () -> Unit)
    fun quick(en: String, icon: String, name: String): T? = QUICK.firstOrNull { it.en == en }?.let { q -> T(icon, name, q.state?.invoke(ctx) ?: false) { q.run(ctx); tick++ } }
    val tiles = remember(tick, VirtualPc.all(), VirtualPc.first()) { val wifi = runCatching { (ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager).isWifiEnabled }.getOrDefault(false); val bt = runCatching { @Suppress("DEPRECATION") android.bluetooth.BluetoothAdapter.getDefaultAdapter()?.isEnabled == true }.getOrDefault(false)
        listOfNotNull(T("wifi", if (wifi) wifiName(ctx) ?: "Wi-Fi" else "Wi-Fi", wifi) { go(android.provider.Settings.ACTION_WIFI_SETTINGS) }, T("bluetooth", "Bluetooth", bt) { go(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS) }, quick("Airplane mode", "airplane", tr("Airplane", "Uçak modu")), quick("Quiet hours", "bell", tr("Focus", "Odaklanma")), quick("Location", "location", tr("Location", "Konum")), quick("Mobile hotspot", "hotspot", tr("Hotspot", "Erişim noktası")),
            T("laptop", tr("Apps here", "Hepsi burada"), VirtualPc.all()) { LauncherPrefs.setLx(ctx, "pc.all", !VirtualPc.all()) }, T("pin", tr("In front", "Önde"), VirtualPc.first()) { LauncherPrefs.setLx(ctx, "pc.front", !VirtualPc.first()); VirtualPc.raise() }, T("palette", tr("Personalise", "Kişiselleştir"), false, look)) }
    Column(Modifier.width(minOf(w - 12.dp, 312.dp)).pane(9.dp).padding(15.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        tiles.chunked(3).forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) { r.forEach { t -> Tile(t.icon, t.name, t.on, Modifier.weight(1f), t.run) } } }
        Row(verticalAlignment = Alignment.CenterVertically) { PIcon("sunny", Color.White, 17.dp); Box(Modifier.padding(start = 10.dp).weight(1f)) { com.umutk.pulse.PSlider(lit, { v -> lit = v; act?.window?.let { win -> win.attributes = win.attributes.apply { screenBrightness = v.coerceIn(.02f, 1f) } } }, 0f..1f) {} } }
        Row(verticalAlignment = Alignment.CenterVertically) { PIcon("volume", Color.White, 17.dp); Box(Modifier.padding(start = 10.dp).weight(1f)) { com.umutk.pulse.PSlider(vol, { vol = it; runCatching { am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (it * most).toInt(), 0) } }, 0f..1f) {} } }
        Row(verticalAlignment = Alignment.CenterVertically) { PIcon("battery", if (bat.second) Color(0xFF6CCB5F) else Color.White, 16.dp); Label("%${bat.first}", 12f, modifier = Modifier.padding(start = 8.dp).weight(1f)); Box(Modifier.size(30.dp).clip(RoundedCornerShape(5.dp)).clickable { open("winsettings") }, contentAlignment = Alignment.Center) { PIcon("settings", Color.White, 16.dp) } } }
}

/** The clock's panel: the phone's notifications over the month. */
@Composable
private fun PcCalendar(w: Dp, h: Dp) = Rising { val ctx = LocalContext.current; val ac = PcLook.accent(); val all by com.umutk.pulse.extras.notifhist.NotifHist.entries.collectAsState(); var off by remember { mutableIntStateOf(0) }; val l = java.util.Locale.getDefault(); val wide = minOf(w - 12.dp, 330.dp)
    Column(Modifier.width(wide).heightIn(max = h - 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.fillMaxWidth().weight(1f, false).pane(9.dp).padding(12.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Label(tr("Notifications", "Bildirimler"), 13f, modifier = Modifier.weight(1f), bold = true); if (all.isNotEmpty()) Box(Modifier.size(28.dp).clip(RoundedCornerShape(5.dp)).clickable { com.umutk.pulse.extras.notifhist.NotifHist.clear(ctx) }, contentAlignment = Alignment.Center) { PIcon("clean", Color.White, 14.dp) } }
            if (all.isEmpty()) Label(tr("No new notifications", "Yeni bildirim yok"), 12f, dimInk, Modifier.fillMaxWidth().padding(vertical = 18.dp), align = TextAlign.Center)
            else Column(Modifier.verticalScroll(rememberScrollState())) { all.take(20).forEach { e -> Column(Modifier.padding(top = 7.dp).fillMaxWidth().clip(RoundedCornerShape(7.dp)).background(Color(0x1FFFFFFF)).clickable { launch(ctx, e.pkg) }.padding(10.dp)) { Label(e.app, 10.5f, dimInk); if (e.title.isNotBlank()) Label(e.title, 12.5f, bold = true); if (e.text.isNotBlank()) Label(e.text, 11.5f, Color(0xFFD5D9DF), lines = 2) } } } }
        Column(Modifier.fillMaxWidth().pane(9.dp).padding(12.dp)) { val c = java.util.Calendar.getInstance(); val today = c.get(java.util.Calendar.DAY_OF_MONTH); Label(java.text.SimpleDateFormat("d MMMM EEEE", l).format(c.time), 12.5f); c.set(java.util.Calendar.DAY_OF_MONTH, 1); c.add(java.util.Calendar.MONTH, off)
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Label(java.text.SimpleDateFormat("LLLL yyyy", l).format(c.time), 13f, modifier = Modifier.weight(1f).clickable { off = 0 }, bold = true); listOf("up" to -1, "down" to 1).forEach { (i, d) -> Box(Modifier.size(28.dp).clip(RoundedCornerShape(5.dp)).clickable { off += d }, contentAlignment = Alignment.Center) { PIcon(i, Color.White, 13.dp) } } }
            val first = c.firstDayOfWeek; val lead = (c.get(java.util.Calendar.DAY_OF_WEEK) - first + 7) % 7; val days = c.getActualMaximum(java.util.Calendar.DAY_OF_MONTH); val names = java.text.DateFormatSymbols(l).shortWeekdays
            Row { for (i in 0..6) Label(names[(first - 1 + i) % 7 + 1].take(2), 10.5f, dimInk, Modifier.weight(1f).padding(vertical = 5.dp), align = TextAlign.Center) }
            for (r in 0 until (lead + days + 6) / 7) Row { for (i in 0..6) { val d = r * 7 + i - lead + 1; val on = off == 0 && d == today; Box(Modifier.weight(1f).height(28.dp), contentAlignment = Alignment.Center) { if (d in 1..days) Box(Modifier.size(27.dp).clip(CircleShape).background(if (on) ac else Color.Transparent), contentAlignment = Alignment.Center) { Label("$d", 11.5f, if (on) Color(0xFF0B0D10) else Color.White) } } } }
        } }
}

/** The computer's look: its picture, its colour, the glass, the glow, the drops. */
@Composable
private fun PcPersonal(w: Dp, h: Dp) = Rising { val ctx = LocalContext.current; val ac = PcLook.accent(); val walls = remember { PcLook.walls() }; val sel = LauncherPrefs.lxInt("pc.wall", 0)
    Column(Modifier.width(minOf(w - 12.dp, 330.dp)).heightIn(max = h - 12.dp).pane(9.dp).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Label(tr("Background", "Arka plan"), 13f, bold = true)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) { for (i in 0..walls.size) { val pic by produceState<ImageBitmap?>(null, i) { value = withContext(Dispatchers.IO) { runCatching { if (i < walls.size) android.graphics.BitmapFactory.decodeResource(ctx.resources, walls[i], android.graphics.BitmapFactory.Options().apply { inSampleSize = 8; inScaled = false }).asImageBitmap() else null }.getOrNull() } }
            Box(Modifier.size(74.dp, 48.dp).clip(RoundedCornerShape(5.dp)).background(Brush.linearGradient(listOf(Color(0xFF0A1B3D), Color(0xFF1E6BF0)))).border(if (sel == i) 2.dp else 0.dp, if (sel == i) ac else Color.Transparent, RoundedCornerShape(5.dp)).clickable { LauncherPrefs.setLx(ctx, "pc.wall", i) }) { pic?.let { androidx.compose.foundation.Image(it, null, Modifier.fillMaxSize().padding(if (sel == i) 2.dp else 0.dp), contentScale = androidx.compose.ui.layout.ContentScale.Crop) } } } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { PcLook.ACCENTS.forEachIndexed { i, c -> Box(Modifier.size(28.dp).clip(CircleShape).background(Color(c)).border(2.dp, if (LauncherPrefs.lxInt("pc.accent", 0) == i) Color.White else Color.Transparent, CircleShape).clickable { LauncherPrefs.setLx(ctx, "pc.accent", i) }) } }
        @Composable fun S(name: String, k: String, d: Float) { var v by remember { mutableFloatStateOf(PcLook.f(k, d)) }; Row(verticalAlignment = Alignment.CenterVertically) { Label(name, 12.5f, modifier = Modifier.width(92.dp)); Box(Modifier.weight(1f)) { com.umutk.pulse.PSlider(v, { v = it; LauncherPrefs.setLx(ctx, k, "%.2f".format(java.util.Locale.US, it)) }, 0f..1f) {} } } }
        @Composable fun Flip(name: String, on: Boolean, k: String) = Row(Modifier.fillMaxWidth().clickable { LauncherPrefs.setLx(ctx, k, !on) }, verticalAlignment = Alignment.CenterVertically) { Label(name, 12.5f, modifier = Modifier.weight(1f)); com.umutk.pulse.PSwitch(on, { LauncherPrefs.setLx(ctx, k, it) }) }
        val glass = VirtualPc.glass(); if (LauncherPrefs.look in LINUX_LOOKS) Flip(tr("Glass computer", "Cam bilgisayar"), glass, "pc.glass")
        if (glass) { S(tr("Transparency", "Saydamlık"), "pc.clear", .12f); S(tr("Glow", "Parıltı"), "pc.glow", .5f)
        val drops = LauncherPrefs.lxOn("pc.drops", true); Row(Modifier.fillMaxWidth().clickable { LauncherPrefs.setLx(ctx, "pc.drops", !drops) }, verticalAlignment = Alignment.CenterVertically) { Label(tr("Raindrops on the glass", "Camda yağmur damlaları"), 12.5f, modifier = Modifier.weight(1f)); com.umutk.pulse.PSwitch(drops, { LauncherPrefs.setLx(ctx, "pc.drops", it) }) } }
    }
}
