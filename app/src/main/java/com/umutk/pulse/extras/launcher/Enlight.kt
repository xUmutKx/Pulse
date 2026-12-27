package com.umutk.pulse.extras.launcher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Kali on Enlightenment: the grey metal shelf along an edge with its gadgets (the menu, the desktops, the launchers, the open windows, the processor, the
 * temperature, the sound, the keyboard's language, the battery, the clock), the dark menu whose sub-menus open beside each other, and the blue dragon picture.
 */
internal object E17 {
    fun on(look: String) = look == "kali" && lxDesk(Distro.KALI) == "e17"
    fun top() = LauncherPrefs.lxStr("e17.pos", "bottom") == "top"
    fun height(): Dp = when (LauncherPrefs.lxStr("e17.size", "m")) { "s" -> 38.dp; "l" -> 58.dp; else -> 48.dp }
    /** 0 solid .. .9 nearly gone. */
    fun clear() = (LauncherPrefs.lxStr("e17.clear", "").toFloatOrNull() ?: 0f).coerceIn(0f, .9f)
    fun theme() = LauncherPrefs.lxStr("e17.theme", "metal")
    fun hides(look: String) = on(look) && LauncherPrefs.lxOn("e17.hide", false)
    fun anim() = LauncherPrefs.lxOn("e17.anim", true) && !LauncherPrefs.lxOn("lite", false)
    fun analog() = LauncherPrefs.lxStr("e17.clock", "digital") == "analog"
    fun dragon() = LauncherPrefs.lxOn("e17.dragon", true)
    fun has(g: String) = LauncherPrefs.lxOn("e17.g.$g", true)
    fun icon(look: String, dp: Int): Int = if (!on(look)) dp else (dp * when (LauncherPrefs.lxStr("e17.icons", "s")) { "s" -> .78f; "l" -> 1.15f; else -> 1f }).toInt()
    val GADGETS = listOf(Triple("pager", "Workspaces", "Çalışma alanları"), Triple("launch", "Launchers", "Başlatıcılar"), Triple("tasks", "Windows", "Pencereler"), Triple("cpu", "Processor", "İşlemci"),
        Triple("temp", "Temperature", "Sıcaklık"), Triple("sound", "Sound", "Ses"), Triple("lang", "Language", "Dil"), Triple("bat", "Battery", "Pil"), Triple("clock", "Clock", "Saat"))

    /** Bright edge, face, dark edge, words, the light of what is on. */
    class Skin(val hi: Color, val up: Color, val down: Color, val low: Color, val ink: Color, val dim: Color, val glow: Color)
    fun skin() = when (theme()) {
        "blue" -> Skin(Color(0xFF7FA6D8), Color(0xFF33557F), Color(0xFF13243D), Color(0xFF060D18), Color(0xFFEAF2FF), Color(0xFF9FB6D4), Color(0xFF6FD0FF))
        "black" -> Skin(Color(0xFF4A4A4A), Color(0xFF202020), Color(0xFF070707), Color.Black, Color(0xFFEDEDED), Color(0xFF9A9A9A), Color(0xFF3FA9F5))
        else -> Skin(Color(0xFFA8A8A8), Color(0xFF5E5E5E), Color(0xFF2C2C2C), Color(0xFF111111), Color(0xFFF2F2F2), Color(0xFFB4B4B4), Color(0xFF3FA9F5))
    }
    /** Where the menu opens when it was called on the wallpaper; null over the shelf's button. */
    var at by mutableStateOf<Offset?>(null)
    fun menu(p: Offset?) { at = p; LauncherSession.startOpen = true }
}

/** The shelf's metal: lit from above, a bright line at the upper edge and a dark one at the foot; [sunk] turns it over. */
private fun Modifier.metal(s: E17.Skin, sunk: Boolean = false, alpha: Float = 1f, round: Float = 3f): Modifier = drawBehind {
    val r = CornerRadius(round.dp.toPx())
    val l = if (sunk) listOf(s.low, s.down, s.down) else listOf(s.up, s.up, s.down)
    drawRoundRect(Brush.verticalGradient(l.map { it.copy(alpha = alpha) }), cornerRadius = r)
    if (!sunk) drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = .20f * alpha), Color.White.copy(alpha = .02f * alpha)), 0f, size.height * .46f), size = Size(size.width, size.height * .46f), cornerRadius = r)
    val e = 1.dp.toPx()
    drawRect((if (sunk) s.low else s.hi).copy(alpha = .8f * alpha), Offset(r.x, 0f), Size((size.width - 2 * r.x).coerceAtLeast(0f), e))
    drawRect((if (sunk) s.hi.copy(alpha = .35f * alpha) else s.low.copy(alpha = alpha)), Offset(r.x, size.height - e), Size((size.width - 2 * r.x).coerceAtLeast(0f), e))
}

/** The dragon on deep blue cloth. */
@Composable
internal fun E17Wall(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val dragon = remember { KaliArt.bitmap(ctx, "plymouth/kali-logo.png") }
    val cloth = remember {
        val n = 128; val r = java.util.Random(17); val px = IntArray(n * n) { i -> val v = r.nextInt(30) + if (i / n % 3 == 0 || i % n % 3 == 0) 16 else 0; (v shl 24) or 0xBFD8FF }
        ShaderBrush(ImageShader(android.graphics.Bitmap.createBitmap(px, n, n, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.radialGradient(listOf(Color(0xFF1F5FB4), Color(0xFF0C3474), Color(0xFF04122E)), Offset(size.width / 2, size.height * .46f), size.maxDimension * .72f))
        drawRect(cloth)
        drawRect(Brush.verticalGradient(listOf(Color(0x33000000), Color.Transparent, Color(0x66000000))))
        dragon?.let { b ->
            val w = minOf(size.width * .78f, size.height * .72f); val h = w * b.height / b.width; val x = (size.width - w) / 2; val y = size.height * .46f - h / 2
            drawImage(b, dstOffset = IntOffset((x + w * .012f).toInt(), (y + w * .018f).toInt()), dstSize = IntSize(w.toInt(), h.toInt()), alpha = .45f, colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.Black))
            drawImage(b, dstOffset = IntOffset(x.toInt(), y.toInt()), dstSize = IntSize(w.toInt(), h.toInt()))
        }
    }
}

@Composable
internal fun E17Shelf(state: LauncherState, d: Distro, modifier: Modifier, edge: Dp) {
    val ctx = LocalContext.current; val s = E17.skin(); val h = E17.height(); val solid = 1f - E17.clear()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var load by remember { mutableStateOf(List(18) { 0f }) }
    var bat by remember { mutableIntStateOf(100) }; var plug by remember { mutableStateOf(false) }; var warm by remember { mutableFloatStateOf(0f) }; var lang by remember { mutableStateOf("") }
    LaunchedVisible(Unit) { while (true) {
        val f = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { cpuFreqs().average().toFloat() }.getOrDefault(0f) }
        load = (load + f).takeLast(18); now = System.currentTimeMillis()
        runCatching { ctx.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()?.let { i ->
            bat = i.getIntExtra("level", 100) * 100 / i.getIntExtra("scale", 100).coerceAtLeast(1); plug = i.getIntExtra("plugged", 0) != 0; warm = i.getIntExtra("temperature", 0) / 10f }
        lang = runCatching { val sub = (ctx.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).currentInputMethodSubtype
            @Suppress("DEPRECATION") (sub?.locale.orEmpty()).take(2) }.getOrDefault("").ifBlank { java.util.Locale.getDefault().language }.uppercase(java.util.Locale.ROOT)
        kotlinx.coroutines.delay(2000) } }
    @Composable fun Gadget(on: Boolean = false, wide: Dp? = null, tap: (() -> Unit)? = null, content: @Composable () -> Unit) =
        Box(Modifier.fillMaxHeight().padding(vertical = 3.dp).then(if (wide != null) Modifier.width(wide) else Modifier).metal(s, sunk = on, alpha = solid).then(if (tap != null) Modifier.clickable(onClick = tap) else Modifier).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) { content() }
    Row(modifier.drawBehind { drawRect(Brush.verticalGradient(listOf(s.down.copy(alpha = solid), s.low.copy(alpha = solid)))); drawRect(s.hi.copy(alpha = .7f * solid), size = Size(size.width, 1.dp.toPx())) }.padding(horizontal = maxOf(3.dp, edge)),
        horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        Gadget(LauncherSession.startOpen, h, { if (LauncherSession.startOpen) LauncherSession.startOpen = false else E17.menu(null) }) { XfceMenuPicture(d, h * .58f) }
        Row(Modifier.weight(1f).fillMaxHeight().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            if (E17.has("pager")) E17Pager(s, h, solid)
            if (E17.has("launch")) Gadget { Row(verticalAlignment = Alignment.CenterVertically) { state.dock.take(6).forEach { a ->
                Box(Modifier.size(h * .8f).appTap(state, a) { state.open(a) }, contentAlignment = Alignment.Center) { LaunchAppPicture(a, h * .56f, d.accent, Color.White) } } } }
            if (E17.has("tasks")) { val list = DesktopWindows.list.filter { LinuxDesk.shows(it, d.id) }; val front = LinuxDesk.front(d.id)
                list.forEach { w -> Gadget(w === front, 112.dp, { if (w === front) DesktopWindows.minimize(w) else { w.min = false; DesktopWindows.front(w) } }) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { PIcon(taskbarIconKey(w.start), if (w === front) s.glow else s.ink, 16.dp)
                        Text(w.title, color = if (w.min) s.dim else s.ink, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 5.dp)) } } } }
            if (E17.has("cpu")) Gadget(tap = { openDesktopItem(ctx, "pulse:x:linux:sysmon", d.id) }) { Canvas(Modifier.size(38.dp, h * .56f).background(s.low)) { val w = size.width / load.size
                load.forEachIndexed { i, v -> val y = size.height * v.coerceIn(.03f, 1f); drawRect(s.glow.copy(alpha = .9f), Offset(i * w, size.height - y), Size(w * .8f, y)) } } }
            if (E17.has("temp") && warm > 0f) Gadget(tap = { openDesktopItem(ctx, "pulse:x:tempgraph", d.id) }) { Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(12.dp, h * .6f)) { val r = size.width * .42f; val x = size.width / 2; val foot = size.height - r; val c = if (warm > 43f) Color(0xFFFF6A4A) else s.glow; val k = ((warm - 15f) / 40f).coerceIn(.08f, 1f)
                    drawLine(s.low, Offset(x, r * .6f), Offset(x, foot), r * 1.25f, androidx.compose.ui.graphics.StrokeCap.Round); drawLine(s.hi, Offset(x, r * .6f), Offset(x, foot), r * 1.0f, androidx.compose.ui.graphics.StrokeCap.Round)
                    drawLine(c, Offset(x, foot - (foot - r) * k), Offset(x, foot), r * .7f, androidx.compose.ui.graphics.StrokeCap.Round); drawCircle(s.low, r * 1.08f, Offset(x, foot - r * .1f)); drawCircle(c, r * .9f, Offset(x, foot - r * .1f)); drawCircle(Color.White.copy(alpha = .6f), r * .25f, Offset(x - r * .3f, foot - r * .4f)) }
                Text("${warm.toInt()}°", color = s.ink, fontSize = 12.sp, modifier = Modifier.padding(start = 3.dp)) } }
            if (E17.has("lang")) Gadget(tap = { runCatching { (ctx.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).showInputMethodPicker() } }) { Row(verticalAlignment = Alignment.CenterVertically) { PIcon("globe", s.glow, 15.dp); Text(lang, color = s.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp)) } }
        }
        if (E17.has("sound")) E17Sound(s, h, solid)
        if (E17.has("bat")) Gadget(LauncherSession.quickOpen, tap = { LauncherSession.clockOpen = false; LauncherSession.quickOpen = !LauncherSession.quickOpen }) { Canvas(Modifier.size(24.dp, 13.dp)) { val e = 1.5f.dp.toPx(); val w = size.width - 3.dp.toPx()
            drawRoundRect(s.ink, Offset(e / 2, e / 2), Size(w - e, size.height - e), CornerRadius(2.dp.toPx()), style = Stroke(e)); drawRect(s.ink, Offset(w, size.height * .3f), Size(2.dp.toPx(), size.height * .4f))
            drawRect(if (plug) Color(0xFF6BDC5A) else if (bat < 16) Color(0xFFFF6A4A) else s.glow, Offset(e * 1.7f, e * 1.7f), Size((w - e * 3.4f) * bat / 100f, size.height - e * 3.4f)) } }
        if (E17.has("clock")) Gadget(LauncherSession.clockOpen, tap = { LauncherSession.quickOpen = false; LauncherSession.clockOpen = !LauncherSession.clockOpen }) {
            if (E17.analog()) Canvas(Modifier.size(h * .72f)) { val c = java.util.Calendar.getInstance().apply { timeInMillis = now }; val r = size.width / 2
                drawCircle(Brush.verticalGradient(listOf(s.hi, s.down))); drawCircle(Color(0xFFF4F4F0), r * .86f)
                for (i in 0 until 12) { val a = i * PI.toFloat() / 6; drawLine(Color(0xFF444444), center + Offset(sin(a), -cos(a)) * (r * .68f), center + Offset(sin(a), -cos(a)) * (r * .8f), r * .05f) }
                val m = c.get(java.util.Calendar.MINUTE) * PI.toFloat() / 30; val hr = (c.get(java.util.Calendar.HOUR) + c.get(java.util.Calendar.MINUTE) / 60f) * PI.toFloat() / 6
                drawLine(Color.Black, center, center + Offset(sin(hr), -cos(hr)) * (r * .45f), r * .1f); drawLine(Color.Black, center, center + Offset(sin(m), -cos(m)) * (r * .68f), r * .06f); drawCircle(s.glow, r * .08f) }
            else Column(horizontalAlignment = Alignment.CenterHorizontally) { val loc = java.util.Locale.getDefault()
                Text(java.text.SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm" else "h:mm a", loc).format(java.util.Date(now)), color = s.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                if (h > 40.dp) Text(java.text.SimpleDateFormat("d MMM", loc).format(java.util.Date(now)), color = s.dim, fontSize = 10.sp, maxLines = 1) } }
    }
}

/** The desktops side by side, the one in view lit blue; each shows its windows in little. */
@Composable
private fun E17Pager(s: E17.Skin, h: Dp, solid: Float) {
    val cfg = LocalConfiguration.current; val sw = cfg.screenWidthDp.toFloat().coerceAtLeast(1f); val sh = cfg.screenHeightDp.toFloat().coerceAtLeast(1f)
    Row(Modifier.fillMaxHeight().padding(vertical = 3.dp).metal(s, sunk = true, alpha = solid).wheelWorkspaces().padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        (0 until LinuxDesk.count()).forEach { i -> val on = i == LinuxDesk.ws; val wins = DesktopWindows.list.filter { it.ws == i && !it.min }
            Canvas(Modifier.fillMaxHeight().width(h * .72f).clickable { LinuxDesk.go(i) }) {
                drawRect(Brush.verticalGradient(if (on) listOf(Color(0xFF2B79C9), Color(0xFF0A2F63)) else listOf(s.up, s.down)))
                wins.forEach { w -> val x = if (w.max) 0f else (w.x / sw).coerceIn(0f, .85f); val y = if (w.max) 0f else (w.y / sh).coerceIn(0f, .85f)
                    val a = Offset(x * size.width, y * size.height); val b = Size((if (w.max) 1f else if (w.wDp > 0f) (w.wDp / sw).coerceIn(.2f, 1f) else .6f).coerceAtMost(1f - x) * size.width, (if (w.max) 1f else .5f).coerceAtMost(1f - y) * size.height)
                    drawRect(s.hi, a, b); drawRect(s.low, a, b, style = Stroke(1f)) }
                if (on) { drawRect(Brush.radialGradient(listOf(s.glow.copy(alpha = .55f), Color.Transparent), Offset(size.width / 2, size.height), size.width * .8f)); drawRect(s.glow, style = Stroke(1.5f.dp.toPx())) } else drawRect(s.low, style = Stroke(1f)) } }
    }
}

@Composable
private fun E17Sound(s: E17.Skin, h: Dp, solid: Float) {
    val ctx = LocalContext.current; val am = remember { ctx.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager }; val st = android.media.AudioManager.STREAM_MUSIC
    val max = remember { am.getStreamMaxVolume(st).coerceAtLeast(1) }; var v by remember { mutableFloatStateOf(am.getStreamVolume(st) / max.toFloat()) }; var open by remember { mutableStateOf(false) }
    fun put(x: Float) { v = x.coerceIn(0f, 1f); runCatching { am.setStreamVolume(st, Math.round(v * max), 0) } }
    Box(Modifier.fillMaxHeight().padding(vertical = 3.dp).metal(s, sunk = open, alpha = solid).clickable { v = am.getStreamVolume(st) / max.toFloat(); open = !open }.padding(horizontal = 5.dp), contentAlignment = Alignment.Center) {
        // a little loudspeaker box: the wood, the two cones, the waves by how loud it is
        Canvas(Modifier.size(h * .62f, h * .6f)) { val w = size.width * .56f; val r = CornerRadius(2.dp.toPx())
            drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF8A8A8A), Color(0xFF3A3A3A)), 0f, w), size = Size(w, size.height), cornerRadius = r); drawRoundRect(s.low, size = Size(w, size.height), cornerRadius = r, style = Stroke(1f))
            drawCircle(s.low, w * .2f, Offset(w / 2, size.height * .22f)); drawCircle(Brush.radialGradient(listOf(Color(0xFF707070), Color(0xFF101010)), Offset(w * .45f, size.height * .62f), w * .4f), w * .36f, Offset(w / 2, size.height * .66f)); drawCircle(s.glow, w * .08f, Offset(w / 2, size.height * .66f))
            for (i in 0 until 3) if (v > .02f + i * .33f) drawArc(s.glow, -45f, 90f, false, Offset(w * .3f - i * w * .16f, size.height * .5f - w * (.45f + i * .16f)), Size(w * (.9f + i * .32f), w * (.9f + i * .32f)), style = Stroke(1.6f.dp.toPx())) }
        if (open) androidx.compose.ui.window.Popup(alignment = if (E17.top()) Alignment.TopCenter else Alignment.BottomCenter, offset = IntOffset(0, with(LocalDensity.current) { (h.toPx() * 1.02f).toInt() } * if (E17.top()) 1 else -1), onDismissRequest = { open = false },
            properties = androidx.compose.ui.window.PopupProperties(focusable = true)) {
            Box(Modifier.width(210.dp).height(44.dp).shadow(10.dp, RoundedCornerShape(4.dp)).metal(s).padding(horizontal = 14.dp)
                .pointerInput(Unit) { detectTapGestures { put(it.x / size.width) } }.pointerInput(Unit) { detectHorizontalDragGestures { c, _ -> put(c.position.x / size.width) } }, contentAlignment = Alignment.CenterStart) {
                Canvas(Modifier.fillMaxWidth().height(20.dp)) { val y = size.height / 2; val k = CornerRadius(3.dp.toPx()); drawRoundRect(s.low, Offset(0f, y - 3.dp.toPx()), Size(size.width, 6.dp.toPx()), k); drawRoundRect(s.glow, Offset(0f, y - 3.dp.toPx()), Size(size.width * v, 6.dp.toPx()), k)
                    drawCircle(Brush.verticalGradient(listOf(Color.White, Color(0xFF8A8A8A))), 8.dp.toPx(), Offset((size.width * v).coerceIn(8.dp.toPx(), size.width - 8.dp.toPx()), y)) } } }
    }
}

// ---------------------------------------------------------------- the menu

private class MRow(val icon: String, val label: String, val sub: String = "", val app: LaunchApp? = null, val on: Boolean = false, val line: Boolean = false, val go: () -> Unit = {})

/** Enlightenment's menu: the main one over the shelf's button (or where the wallpaper was held), each sub-menu beside its row, or laid half over it where there is no room. */
@Composable
internal fun E17Menu(state: LauncherState, d: Distro, onClose: () -> Unit, modifier: Modifier) {
    val ctx = LocalContext.current; val s = E17.skin(); val dens = LocalDensity.current
    var path by remember { mutableStateOf(listOf<String>()) }
    val groups = remember(state.apps) { groupedApps(state.apps) }
    val from = remember { E17.at }
    fun item(id: String) { onClose(); openDesktopItem(ctx, "pulse:x:$id", d.id) }
    fun win(id: String, t: String) { onClose(); DesktopWindows.open(id, t) }
    fun apps(l: List<LaunchApp>) = l.map { a -> MRow("", a.label, app = a) { onClose(); if (a.pkg.startsWith("pulse:") && !a.pkg.startsWith("pulse:extra:")) openDesktopItem(ctx, a.pkg, d.id) else state.open(a) } }
    fun place(n: String, f: java.io.File) = MRow("folder", n) { onClose(); openLink(ctx, f.path, d.id) }
    fun rows(id: String): Pair<String, List<MRow>> = when {
        id == "" -> tr("Main", "Ana menü") to listOf(MRow("starOn", tr("Favourites", "Sık kullanılanlar"), "fav"), MRow("apps", tr("Applications", "Uygulamalar"), "apps"), MRow("folder", tr("Navigate", "Gezin"), "nav"), MRow("run", tr("Run Everything", "Her şeyi çalıştır")) { onClose(); LauncherSession.searchOpen = true },
            MRow("screenshot", tr("Take Screenshot", "Ekran görüntüsü al"), line = true) { item("linux:shot") }, MRow("home", tr("Desktop", "Masaüstü"), "desk"), MRow("window", tr("Windows", "Pencereler"), "wins", line = true), MRow("sparkle", "Enlightenment", "e"), MRow("settings", tr("Settings", "Ayarlar"), "set"), MRow("power", tr("System", "Sistem"), "sys"))
        id == "fav" -> tr("Favourites", "Sık kullanılanlar") to apps(state.dock)
        id == "apps" -> tr("Applications", "Uygulamalar") to listOf(MRow("lock", tr("Kali Tools", "Kali Araçları"), "kali"), MRow("terminal", "Linux", "linux", line = true)) + groups.map { (g, _) -> MRow(when (g) { StartGroup.GAMES -> "games"; StartGroup.MEDIA -> "music"; StartGroup.TALK -> "chat"; StartGroup.PRODUCTIVITY -> "document"; StartGroup.MAPS -> "location"; StartGroup.SYSTEM -> "settings"; else -> "apps" }, tr(g.en, g.tr), "g:" + g.name) }
        id == "linux" -> "Linux" to apps(LinuxApps.entries(d.id))
        id == "kali" -> tr("Kali Tools", "Kali Araçları") to KaliBook.tops(ctx).map { MRow("folder", it.label, "k:" + it.id) }
        id.startsWith("k:") -> { val shelf = id.drop(2); (KaliBook.shelves(ctx).firstOrNull { it.id == shelf }?.label ?: "Kali") to (KaliBook.inside(ctx, shelf).map { MRow("folder", it.label, "k:" + it.id) } + KaliBook.of(ctx, shelf).map { e -> MRow("terminal", e.name) { onClose(); KaliBook.open(ctx, e) } }) }
        id.startsWith("g:") -> groups.firstOrNull { it.first.name == id.drop(2) }.let { g -> (g?.first?.let { tr(it.en, it.tr) } ?: "") to apps(g?.second.orEmpty()) }
        id == "nav" -> { val sd = android.os.Environment.getExternalStorageDirectory(); tr("Navigate", "Gezin") to listOf(place(tr("Home", "Ev"), sd), place(tr("Root", "Kök"), java.io.File("/")), place(tr("Temp", "Geçici"), ctx.cacheDir)) +
            listOf("Download" to tr("Downloads", "İndirilenler"), "DCIM" to tr("Camera", "Kamera"), "Pictures" to tr("Pictures", "Resimler"), "Music" to tr("Music", "Müzik"), "Movies" to tr("Videos", "Videolar"), "Documents" to tr("Documents", "Belgeler")).mapNotNull { (f, n) -> java.io.File(sd, f).takeIf { it.isDirectory }?.let { place(n, it) } } }
        id == "desk" -> tr("Desktop", "Masaüstü") to (0 until LinuxDesk.count()).map { i -> MRow("", KaliConf.workspace(i), on = i == LinuxDesk.ws) { onClose(); LinuxDesk.go(i) } } + listOf(MRow("add", tr("Add a desktop", "Masaüstü ekle")) { LinuxDesk.setCount(ctx, LinuxDesk.count() + 1) }, MRow("close", tr("Remove the last", "Sonuncuyu kaldır"), line = true) { LinuxDesk.setCount(ctx, LinuxDesk.count() - 1) },
            MRow("home", tr("Show Desktop", "Masaüstünü göster")) { onClose(); LinuxDesk.showDesktop(d.id) }, MRow("add", tr("Add an app", "Uygulama ekle")) { onClose(); HomeSheetState.pickApp = true }, MRow("tune", tr("Widgets", "Pencere öğeleri")) { onClose(); HomeSheetState.sheet = true }, MRow("lock", tr("Lock Screen", "Ekranı kilitle")) { onClose(); LauncherSession.lockOpen = true })
        id == "wins" -> tr("Windows", "Pencereler") to DesktopWindows.list.sortedByDescending { it.z }.map { w -> MRow(taskbarIconKey(w.start), w.title, on = !w.min && w === LinuxDesk.front(d.id)) { onClose(); LinuxDesk.go(w.ws); w.min = false; DesktopWindows.front(w) } }.ifEmpty { listOf(MRow("", tr("No windows", "Pencere yok"))) }
        id == "e" -> "Enlightenment" to listOf(MRow("palette", tr("Shelf and theme", "Raf ve tema")) { win("linux:settings:panel", "Enlightenment") }, MRow("image", tr("Wallpaper", "Duvar kâğıdı")) { win("linux:settings:desk", tr("Desktop", "Masaüstü")) }, MRow("sort", tr("Desktop environment", "Masaüstü ortamı"), "de", line = true), MRow("info", tr("About", "Hakkında")) { win("linux:settings:about", tr("About", "Hakkında")) })
        id == "de" -> tr("Desktop environment", "Masaüstü ortamı") to lxDesks(d).map { (k, n) -> MRow("", n, on = lxDesk(d) == k) { onClose(); setLxDesk(ctx, d, k) } }
        id == "set" -> tr("Settings", "Ayarlar") to listOf(MRow("settings", tr("All settings", "Tüm ayarlar")) { onClose(); openLinuxSettings(ctx, d.id) }, MRow("palette", "Linux Mix") { win("linux:mix", "Linux Mix") }, MRow("pointer", tr("Mouse", "Fare")) { win("page:pointer", tr("Mouse and Touchpad", "Fare ve dokunmatik yüzey")) }, MRow("window", tr("Launcher", "Başlatıcı")) { onClose(); openLauncherSettings(ctx) })
        else -> tr("System", "Sistem") to listOf(MRow("lock", tr("Lock Screen", "Ekranı kilitle")) { onClose(); LauncherSession.lockOpen = true }, MRow("performance", tr("System Monitor", "Sistem izleyici")) { item("linux:sysmon") }, MRow("power", tr("Log out, power off", "Oturumu kapat, kapat")) { onClose(); LinuxLogout.open = true })
    }
    androidx.activity.compose.BackHandler { if (path.isEmpty()) onClose() else path = path.dropLast(1) }
    BoxWithConstraints(modifier.pointerInput(Unit) { detectTapGestures { onClose() } }) {
        val mw = 208.dp; val fullW = maxWidth; val fullH = maxHeight; val top = E17.top(); val pad = E17.height()
        val ax = from?.let { with(dens) { it.x.toDp() } }?.coerceIn(0.dp, (fullW - mw).coerceAtLeast(0.dp)) ?: 3.dp
        (listOf("") + path).forEachIndexed { lv, id -> androidx.compose.runtime.key(lv, id) {
            val (head, list) = rows(id)
            // beside the one before while there is room, else stepped over it
            val fits = ax + mw * (path.size + 1) <= fullW
            val x = if (fits) ax + mw * lv else (ax.coerceAtMost((fullW - mw - 26.dp * path.size).coerceAtLeast(0.dp)) + 26.dp * lv).coerceAtMost((fullW - mw).coerceAtLeast(0.dp))
            val est = (list.size * 33 + 30).dp.coerceAtMost(fullH * .74f)
            val y = if (from != null) with(dens) { from.y.toDp() }.coerceIn(28.dp, (fullH - est - 60.dp).coerceAtLeast(28.dp)) + (if (fits) 0.dp else 22.dp * lv)
                else if (top) pad + 34.dp + (if (fits) 0.dp else 22.dp * lv) else (fullH - pad - est - 12.dp - (if (fits) 0.dp else 22.dp * (path.size - lv))).coerceAtLeast(28.dp)
            val a = remember { Animatable(if (E17.anim()) 0f else 1f) }; LaunchedEffect(Unit) { a.animateTo(1f, tween(150)) }
            Column(Modifier.offset(x, y).width(mw).graphicsLayer { alpha = a.value; translationX = (1f - a.value) * -18.dp.toPx() }.shadow(12.dp, RoundedCornerShape(4.dp)).metal(s, round = 4f).border(1.dp, s.low, RoundedCornerShape(4.dp)).pointerInput(Unit) { detectTapGestures { } }.padding(3.dp)) {
                Box(Modifier.fillMaxWidth().height(24.dp).clickable(enabled = lv > 0) { path = path.take(lv - 1) }, contentAlignment = Alignment.Center) { Text(head, color = s.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                Column(Modifier.fillMaxWidth().heightIn(max = fullH * .74f - 30.dp).clip(RoundedCornerShape(2.dp)).background(s.low.copy(alpha = .55f)).verticalScroll(rememberScrollState())) {
                    list.forEach { r -> val lit = r.sub.isNotEmpty() && path.getOrNull(lv) == r.sub
                        Row(Modifier.fillMaxWidth().height(33.dp).then(if (lit) Modifier.background(Brush.verticalGradient(listOf(s.glow.copy(alpha = .75f), s.glow.copy(alpha = .35f)))) else Modifier).clickable { if (r.sub.isNotEmpty()) path = if (lit) path.take(lv) else path.take(lv) + r.sub else r.go() }.padding(horizontal = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(24.dp), contentAlignment = Alignment.CenterStart) { if (r.app != null) LaunchAppPicture(r.app, 18.dp, d.accent, Color.White) else if (r.on) PIcon("check", s.glow, 16.dp) else if (r.icon.isNotEmpty()) PIcon(r.icon, s.ink, 16.dp) }
                            Text(r.label, color = s.ink, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (r.sub.isNotEmpty()) PIcon("forward", s.dim, 12.dp) }
                        if (r.line) Box(Modifier.fillMaxWidth().padding(vertical = 2.dp).height(1.dp).background(s.hi.copy(alpha = .35f))) } }
            } } }
    }
}

/** The shelf, the menu and the desktop of Enlightenment, in the settings manager. */
@Composable
internal fun E17Settings() {
    val ctx = LocalContext.current; val k = lxKit()
    @Composable fun Head(t: String) = Text(t, color = k.sub, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 6.dp))
    @Composable fun Pick(key: String, def: String, vararg l: Pair<String, String>) = LxPick(k, l.toList(), LauncherPrefs.lxStr(key, def), Modifier.padding(start = 4.dp)) { LauncherPrefs.setLx(ctx, key, it) }
    @Composable fun Flag(name: String, key: String, def: Boolean) = LxFlip(k, null, name, LauncherPrefs.lxOn(key, def)) { LauncherPrefs.setLx(ctx, key, it) }
    Column {
        Head(tr("Theme", "Tema")); Pick("e17.theme", "metal", "metal" to tr("Metal", "Metal"), "blue" to tr("Blue", "Mavi"), "black" to tr("Black", "Siyah"))
        Head(tr("Shelf", "Raf")); Pick("e17.pos", "bottom", "bottom" to tr("Bottom", "Alt"), "top" to tr("Top", "Üst"))
        Spacer(Modifier.height(6.dp)); Pick("e17.size", "m", "s" to tr("Small", "Küçük"), "m" to tr("Medium", "Orta"), "l" to tr("Large", "Büyük"))
        LxSlide(k, tr("Transparency", "Saydamlık"), E17.clear() / .9f) { LauncherPrefs.setLx(ctx, "e17.clear", it * .9f) }
        Flag(tr("Hides by itself", "Kendiliğinden gizlensin"), "e17.hide", false); Flag(tr("Animations", "Canlandırmalar"), "e17.anim", true)
        Head(tr("Clock", "Saat")); Pick("e17.clock", "digital", "digital" to tr("Digital", "Dijital"), "analog" to tr("Analogue", "Analog"))
        Head(tr("On the shelf", "Rafta")); E17.GADGETS.forEach { (id, en, t) -> Flag(tr(en, t), "e17.g.$id", true) }
        Head(tr("Desktop", "Masaüstü")); Pick("e17.icons", "s", "s" to tr("Small icons", "Küçük simge"), "m" to tr("Medium", "Orta"), "l" to tr("Large", "Büyük"))
        Flag(tr("Names under icons", "Simge adları"), "desk.names", true); Flag(tr("Blue dragon wallpaper", "Mavi ejderha duvar kâğıdı"), "e17.dragon", true)
    }
}
