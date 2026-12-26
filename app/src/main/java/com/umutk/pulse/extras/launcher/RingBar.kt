package com.umutk.pulse.extras.launcher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The taskbar as a ring lying at the foot of the desktop: smoked glass with lamps in it, or metal. The programs stand on it and turn with the finger. */
internal object RingBar {
    fun on(look: String) = look in LINUX_LOOKS && LauncherPrefs.lxOn("ring.on", false)
    /** The ring is the only taskbar: the panel under it goes away. */
    fun alone(look: String) = on(look) && LauncherPrefs.lxOn("ring.alone", true)
    fun style() = LauncherPrefs.lxStr("ring.style", "glass")
    fun names() = LauncherPrefs.lxOn("ring.names", false)
    /** Turns on its own, slowly. */
    fun turns() = LauncherPrefs.lxOn("ring.turn", false)
    fun num(k: String, d: Float) = LauncherPrefs.lxStr("ring.$k", "").toFloatOrNull() ?: d
    fun size() = num("k", when (LauncherPrefs.lxStr("ring.size", "m")) { "s" -> .8f; "l" -> 1.2f; else -> 1f }).coerceIn(.6f, 1.6f)
    fun icon() = num("icon", 1f).coerceIn(.6f, 1.6f)
    fun clear() = num("clear", .35f).coerceIn(0f, .95f)
    fun light() = num("light", 1f).coerceIn(0f, 1.4f)
    fun speed() = num("speed", 1f).coerceIn(.2f, 4f)
    /** How far above the foot of the desktop it lies, in dp. */
    fun lift() = num("lift", 0f).coerceIn(0f, 320f)
    /** Folded away to its middle. */
    fun folded() = LauncherPrefs.lxOn("ring.fold", false)
    /** The lamps' colour: the blue and gold of the glass, or the theme's own. */
    fun own() = LauncherPrefs.lxStr("ring.lamp", "duo") == "theme"
    fun colour(): Color = SatSys.colour() ?: SpaceKit.theme().glow
    fun radius() = 165f * size()
    val height: Dp get() = if (folded()) 60.dp else (radius() * (2 * LIE + GlassRing.THICK) + 38 * icon() + 22).dp
    /** How flat it lies: the sine of the angle it is seen at. */
    const val LIE = .36f

    /** Everything that may stand on it; what the person took off is left out by [items]. */
    fun fixed(): List<LaunchApp> {
        fun own(en: String, trk: String, id: String, icon: String) = LaunchApp(tr(en, trk), id, null, iconKey = icon)
        return listOf(own("Files", "Dosyalar", "pulse:x:page:filestabs", "folder"), own("Browser", "Tarayıcı", "pulse:x:browser", "globe"), own("Terminal", "Uçbirim", "pulse:x:page:terminal", "terminal"), own("Gallery", "Galeri", "pulse:x:win:gallery", "image"),
            own("Music", "Müzik", "pulse:x:music", "music"), own("Camera", "Kamera", "pulse:x:camera", "camera"), own("Calendar", "Takvim", "pulse:x:calendar", "calendar"), own("Weather", "Hava", "pulse:x:weather", "weather"), own("Settings", "Ayarlar", "pulse:settings", "settings"))
    }
    fun all(state: LauncherState): List<LaunchApp> { val base = fixed(); return base + state.dock.filter { a -> base.none { it.pkg == a.pkg } }.take(6) }
    fun off(): Set<String> = LauncherPrefs.lxStr("ring.off", "").split('\n').filter { it.isNotBlank() }.toSet()
    fun put(c: android.content.Context, pkg: String, on: Boolean) = LauncherPrefs.setLx(c, "ring.off", (if (on) off() - pkg else off() + pkg).joinToString("\n"))
    fun items(state: LauncherState): List<LaunchApp> { val o = off(); return all(state).filter { it.pkg !in o } }

    /** The glass as it was last reckoned: it comes back at once when the desktop does. */
    private var kept: Pair<String, androidx.compose.ui.graphics.ImageBitmap>? = null
    fun picture(key: String) = kept?.takeIf { it.first == key }?.second
    fun paint(key: String, w: Int, h: Int, cx: Float, cy: Float, r: Float, one: Int?, clear: Float, light: Float, fine: Boolean): androidx.compose.ui.graphics.ImageBitmap {
        val a = GlassRing.paint(w, h, cx, cy, r, LIE, clear, light, one, fine); val b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        // the points are multiplied by their cover already, which is how a bitmap keeps them
        val raw = java.nio.IntBuffer.wrap(IntArray(a.size) { val p = a[it]; (p and 0xFF00FF00.toInt()) or (p and 0xFF shl 16) or (p shr 16 and 0xFF) }); b.copyPixelsFromBuffer(raw)
        return b.asImageBitmap().also { kept = key to it }
    }
}

@Composable
internal fun RingTaskbar(state: LauncherState, look: String, modifier: Modifier) {
    val ctx = LocalContext.current; val dens = LocalDensity.current; val scope = rememberCoroutineScope(); val lite = LauncherPrefs.lxOn("lite", false)
    val list = remember(state.dock, LauncherPrefs.lx) { RingBar.items(state) }; val n = list.size.coerceAtLeast(1); val glow = RingBar.colour(); val style = RingBar.style(); val k = RingBar.size(); val one = if (RingBar.own() || style != "glass") glow.toArgb() and 0xFFFFFF else null
    val spin = remember { Animatable((PI / 2).toFloat()) }; val folded = RingBar.folded()
    // 0 folded to its middle, 1 open
    val open = remember { Animatable(0f) }; LaunchedEffect(folded) { if (folded) open.animateTo(0f, androidx.compose.animation.core.tween(260)) else open.animateTo(1f, spring(.72f, 170f)) }
    BoxWithConstraints(modifier.padding(bottom = RingBar.lift().dp).width((RingBar.radius() * 2.3f).dp).fillMaxWidth(.99f).height(RingBar.height)) {
        val den = dens.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val icon = 38 * RingBar.icon(); val r = minOf(w * .465f, RingBar.radius() * den); val cy = if (folded) h / 2 else icon * den + 4 * den + r * RingBar.LIE; val lie = RingBar.LIE; val mid = r * (if (style == "glass") GlassRing.MID else 1f)
        var held by remember { mutableStateOf(false) }
        if (RingBar.turns() && !lite && !folded) LaunchedVisible(held, RingBar.speed()) { if (!held) { val sp = RingBar.speed(); var last = withFrameNanos { it }; while (true) { val now = withFrameNanos { it }; if (now - last > 30_000_000L) { spin.snapTo(spin.value + (now - last) / 1e9f * .12f * sp); last = now } } } }
        if (!folded || open.value > .02f) {
            val grow = Modifier.fillMaxSize().graphicsLayer { val o = open.value; alpha = (o * 1.4f).coerceIn(0f, 1f); scaleX = .25f + .75f * o; scaleY = .25f + .75f * o; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, (cy / h).coerceIn(0f, 1f)) }
            if (style == "glass") {
                // reckoned away from the desktop's own thread, smaller on a small phone
                val part = if (lite) .5f else if (com.umutk.pulse.BuildConfig.ABI32) .66f else 1f; val clear = RingBar.clear(); val light = RingBar.light(); val key = "$w,$h,$r,$cy,$one,$clear,$light,$part"
                var pic by remember { mutableStateOf(RingBar.picture(key)) }
                LaunchedEffect(key) { if (w >= 8 && h >= 8) pic = RingBar.picture(key) ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { kotlinx.coroutines.delay(60); RingBar.paint(key, (w * part).toInt(), (h * part).toInt(), w * part / 2, cy * part, r * part, one, clear, light, part == 1f) } }
                pic?.let { androidx.compose.foundation.Image(it, null, grow, contentScale = androidx.compose.ui.layout.ContentScale.FillBounds) }
            } else {
                val stage = remember(lite) { BodyStage(!lite, if (lite) .7f else 1f, 33) }; val metal = when (style) { "silver" -> 0xC9CFD8; "neon" -> 0x10131C; else -> 0x23262D }
                LaunchedEffect(stage, w, h, r, style, glow) { stage.list = listOf(GlBodies.Piece("ring:100:${if (style == "neon") 9 else 15}:${if (style == "neon") 4 else 6}:$metal:${glow.toArgb() and 0xFFFFFF}", SkyBody.turn(0f, -kotlin.math.asin(lie), 0f), w / 2, cy, r / 100f, gloss = if (style == "silver") 1.2f else 1f)) }
                Box(grow.drawBehind { val a = if (style == "neon") .42f else .22f; drawOval(Brush.radialGradient(listOf(glow.copy(alpha = a), glow.copy(alpha = 0f)), Offset(w / 2, cy), r * 1.12f), Offset(w / 2 - r * 1.15f, cy - r * .5f), androidx.compose.ui.geometry.Size(r * 2.3f, r)) })
                GlView(stage, grow, false)
            }
        }
        Box(Modifier.fillMaxSize().pointerInput(n, r, folded) {
            if (folded) return@pointerInput
            val v = VelocityTracker(); var down = 0f; var side = 0f
            detectDragGestures(onDragStart = { held = true; v.resetTracking(); down = 0f; side = 0f }, onDragCancel = { held = false }, onDragEnd = {
                if (down > 46 * den && down > side * 1.6f) { held = false; LauncherPrefs.setLx(ctx, "ring.fold", true) } else {
                val sp = (-v.calculateVelocity().x / r).coerceIn(-9f, 9f) * RingBar.speed().coerceAtMost(2f)
                // it comes to rest with a program right in front
                scope.launch { spin.animateDecay(sp, exponentialDecay(1.6f)); val step = (2 * PI / n).toFloat(); val base = (PI / 2).toFloat(); spin.animateTo(base + Math.round((spin.value - base) / step) * step, spring(.6f, 160f)); held = false } }
            }) { c, d -> c.consume(); v.addPosition(c.uptimeMillis, c.position); down += d.y; side += kotlin.math.abs(d.x)
                // the far side runs the other way under the finger
                val way = if (c.position.y < cy - r * lie * .3f) 1f else -1f; scope.launch { spin.snapTo(spin.value + way * d.x / r * RingBar.speed().coerceIn(.5f, 2f)) } }
        })
        if (!folded || open.value > .02f) {
            // the lit seats the programs stand over; the one that was touched sends a wave out
            var hit by remember { mutableIntStateOf(-1) }; val wave = remember { Animatable(1f) }; val near0 by remember(n) { androidx.compose.runtime.derivedStateOf { Math.floorMod(Math.round((PI / 2 - spin.value) / (2 * PI / n)).toInt(), n) } }
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { val o = open.value; val rx0 = icon * den * .60f
                for (i in 0 until n) { val a = spin.value + i * 2f * PI.toFloat() / n; val near = sin(a); val s = (.84f + .20f * near) * o; val px = w / 2 + cos(a) * mid * o; val py = cy + near * mid * lie * o; val l = GlassRing.lamp((cos(a) * mid / r + 1) / 2, one); val c = Color(l[0], l[1], l[2]); val rx = rx0 * s; val ry = rx * lie * 1.05f
                    fun oval(k: Float, col: Color, wide: Float) = drawOval(col, Offset(px - rx * k, py - ry * k), androidx.compose.ui.geometry.Size(rx * 2 * k, ry * 2 * k), style = Stroke(wide * den))
                    if (style == "glass") drawOval(Color.Black.copy(alpha = .34f * o), Offset(px - rx * 1.12f, py - ry * 1.12f), androidx.compose.ui.geometry.Size(rx * 2.24f, ry * 2.24f))
                    val b = o * RingBar.light().coerceIn(.25f, 1f); oval(1f, c.copy(alpha = .16f * b), 6f); oval(1f, c.copy(alpha = .30f * b), 3.2f); oval(1f, c.copy(alpha = .95f * b), 1.5f); oval(.9f, Color.White.copy(alpha = .35f * b), .6f)
                    if (i == hit && wave.value < 1f) oval(1f + wave.value * 1.1f, c.copy(alpha = (1f - wave.value) * .9f), 2f) } }
            list.forEachIndexed { i, app -> fun ang() = spin.value + i * 2f * PI.toFloat() / n
                val order by remember(n, i) { androidx.compose.runtime.derivedStateOf { Math.round(sin(ang()) * 12) } }
                Box(Modifier.offset { val a = ang(); val o = open.value; IntOffset((w / 2 + cos(a) * mid * o - icon * den / 2).toInt(), (cy + sin(a) * mid * lie * o - icon * den * .97f).toInt()) }.zIndex(20f + order).size(icon.dp)
                    .graphicsLayer { val near = sin(ang()); val o = open.value; val pop = if (i == hit) 1f + .22f * sin(wave.value * PI.toFloat()) else 1f; val s = (.84f + .20f * near) * (.3f + .7f * o) * pop; scaleX = s; scaleY = s; alpha = (.72f + .28f * (near + 1) / 2) * o; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 1f); if (i == hit) translationY = -10 * den * sin(wave.value * PI.toFloat()) }
                    .clickable(remember { MutableInteractionSource() }, null) { hit = i; scope.launch { wave.snapTo(0f); wave.animateTo(1f, androidx.compose.animation.core.tween(420)) }; if (app.pkg.startsWith("pulse:")) openDesktopItem(ctx, app.pkg, look) else state.open(app) }, contentAlignment = Alignment.Center) {
                    LaunchAppPicture(app, (icon * .90f).dp, glow.copy(alpha = .85f), Color.White) } }
            if (RingBar.names()) list.getOrNull(near0)?.let { Text(it.label, color = Color.White, fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Center, style = TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, blurRadius = 5f)), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp).zIndex(50f)) }
        }
        // the middle: the menu, breathing; folded, it opens the ring again
        val hole = (46 * k.coerceIn(.8f, 1.2f)).dp; var beat by remember { mutableFloatStateOf(0f) }
        if (!lite) LaunchedVisible(Unit) { val from = withFrameNanos { it }; while (true) { withFrameNanos { beat = ((it - from) / 1e9f) }; kotlinx.coroutines.delay(30) } }
        Box(Modifier.align(Alignment.TopCenter).offset(y = with(dens) { cy.toDp() } - hole / 2).zIndex(19f).size(hole).drawBehind {
            val g = .35f + .2f * sin(beat * 2.2f); drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = g), Color.Transparent), radius = size.width * .8f), size.width * .8f); drawCircle(Brush.verticalGradient(listOf(Color(0xF0282C36), Color(0xF0080A0F)))); drawCircle(glow, size.width / 2 - 1.dp.toPx(), style = Stroke(1.5.dp.toPx())) }
            .clip(CircleShape).clickable { if (folded) LauncherPrefs.setLx(ctx, "ring.fold", false) else FloatMenu.open = !FloatMenu.open }, contentAlignment = Alignment.Center) { MixLogo(look, (26 * k.coerceIn(.8f, 1.2f)).dp) { LaunchAppPicture(LaunchApp("", "pulse:x:linux:kali", null, iconKey = "apps"), (26 * k.coerceIn(.8f, 1.2f)).dp, glow, Color.White) } }
    }
}

/** The menu that floats: black glass with a lit edge, moved, resized, folded to a button and closed. */
internal object FloatMenu {
    var open by mutableStateOf(false)
    var small by mutableStateOf(false)
    var tab by mutableStateOf("home")
    class Tab(val id: String, val en: String, val trName: String, val icon: String)
    val TABS = listOf(Tab("home", "Home", "Ana", "home"), Tab("apps", "Apps", "Uygulamalar", "apps"), Tab("games", "Games", "Oyunlar", "games"), Tab("tools", "Tools", "Araçlar", "wrench"), Tab("settings", "Settings", "Ayarlar", "settings"),
        Tab("themes", "Themes", "Temalar", "palette"), Tab("assist", "Assistant", "Asistan", "bot"), Tab("power", "Power", "Güç", "power"))
}

private val INK = Color(0xFFF2F5FA)
private val DIM = Color(0xFF9AA4B5)

@Composable
internal fun FloatMenuLayer(state: LauncherState, look: String) {
    if (!FloatMenu.open || look !in LINUX_LOOKS) return
    val ctx = LocalContext.current; val glow = RingBar.colour()
    androidx.activity.compose.BackHandler { FloatMenu.open = false }
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        val aw = maxWidth.value; val ah = maxHeight.value; val dens = LocalDensity.current.density
        val saved = remember { LauncherPrefs.lxStr("fm.at", "").split(',').mapNotNull { it.toFloatOrNull() } }
        var w by remember(aw) { mutableFloatStateOf((saved.getOrNull(2) ?: 460f).coerceIn(280f, maxOf(280f, aw - 12f))) }; var h by remember(ah) { mutableFloatStateOf((saved.getOrNull(3) ?: 430f).coerceIn(260f, maxOf(260f, ah - 60f))) }
        var x by remember(aw) { mutableFloatStateOf((saved.getOrNull(0) ?: ((aw - w) / 2)).coerceIn(0f, maxOf(0f, aw - w))) }; var y by remember(ah) { mutableFloatStateOf((saved.getOrNull(1) ?: ((ah - h) / 2)).coerceIn(0f, maxOf(0f, ah - h))) }
        fun keep() = LauncherPrefs.setLx(ctx, "fm.at", "${x.toInt()},${y.toInt()},${w.toInt()},${h.toInt()}")
        val come = remember { Animatable(.86f) }; LaunchedEffect(FloatMenu.small) { come.snapTo(.86f); come.animateTo(1f, spring(.65f, 320f)) }
        val move = Modifier.pointerInput(aw, ah) { detectDragGestures(onDragEnd = { keep() }) { c, d -> c.consume(); x = (x + d.x / dens).coerceIn(-w * .4f, aw - 60f); y = (y + d.y / dens).coerceIn(0f, ah - 44f) } }
        if (FloatMenu.small) {
            Box(Modifier.offset(x.dp, y.dp).then(move).graphicsLayer { scaleX = come.value; scaleY = come.value }.size(54.dp).neonGlass(glow, 27.dp).clip(CircleShape).clickable { FloatMenu.small = false }, contentAlignment = Alignment.Center) { MixLogo(look, 28.dp) { PIcon("apps", glow, 24.dp) } }
            return@BoxWithConstraints
        }
        Box(Modifier.offset(x.dp, y.dp).size(w.dp, h.dp).graphicsLayer { scaleX = come.value; scaleY = come.value; alpha = ((come.value - .86f) / .08f).coerceIn(0f, 1f) }.neonGlass(glow, 20.dp).clip(RoundedCornerShape(20.dp))
            .pointerInput(Unit) { detectTapGestures { } }) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().then(move).padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    MixLogo(look, 20.dp) { PIcon("apps", glow, 18.dp) }
                    val t = FloatMenu.TABS.first { it.id == FloatMenu.tab }; Text(tr(t.en, t.trName), color = INK, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 9.dp).weight(1f))
                    Box(Modifier.size(34.dp).clip(CircleShape).clickable { FloatMenu.small = true }, contentAlignment = Alignment.Center) { Box(Modifier.size(12.dp, 1.6.dp).background(INK)) }
                    Box(Modifier.size(34.dp).clip(CircleShape).clickable { FloatMenu.open = false }, contentAlignment = Alignment.Center) { PIcon("close", INK, 14.dp) }
                }
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    val wide = w > 430f
                    Column(Modifier.width(if (wide) 128.dp else 52.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = 6.dp)) {
                        FloatMenu.TABS.forEach { t -> val on = t.id == FloatMenu.tab
                            Row(Modifier.fillMaxWidth().padding(vertical = 1.dp).height(40.dp).clip(RoundedCornerShape(11.dp)).background(if (on) glow.copy(alpha = .22f) else Color.Transparent).then(if (on) Modifier.border(1.dp, glow.copy(alpha = .7f), RoundedCornerShape(11.dp)) else Modifier)
                                .clickable { FloatMenu.tab = t.id }.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) { PIcon(t.icon, if (on) glow else INK, 20.dp)
                                if (wide) Text(tr(t.en, t.trName), color = if (on) INK else DIM, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 10.dp)) } }
                    }
                    Box(Modifier.padding(vertical = 8.dp).width(1.dp).fillMaxHeight().background(Brush.verticalGradient(listOf(Color.Transparent, glow.copy(alpha = .5f), Color.Transparent))))
                    Box(Modifier.weight(1f).fillMaxHeight().padding(8.dp)) { FloatPage(state, look, glow) }
                }
            }
            // the corner that makes it bigger
            Box(Modifier.align(Alignment.BottomEnd).size(30.dp).pointerInput(aw, ah) { detectDragGestures(onDragEnd = { keep() }) { c, d -> c.consume(); w = (w + d.x / dens).coerceIn(280f, maxOf(280f, aw - x)); h = (h + d.y / dens).coerceIn(260f, maxOf(260f, ah - y)) } }
                .drawBehind { for (i in 0..2) { val o = (9 + i * 5).dp.toPx(); drawLine(glow.copy(alpha = .8f), Offset(size.width - o, size.height - 5.dp.toPx()), Offset(size.width - 5.dp.toPx(), size.height - o), 1.4.dp.toPx()) } })
        }
    }
}

/** Black glass with a lit edge. */
internal fun Modifier.neonGlass(glow: Color, corner: Dp): Modifier = drawBehind {
    val r = CornerRadius(corner.toPx()); for (i in 5 downTo 1) drawRoundRect(glow.copy(alpha = .055f), Offset(-i * 2.dp.toPx(), -i * 2.dp.toPx()), androidx.compose.ui.geometry.Size(size.width + i * 4.dp.toPx(), size.height + i * 4.dp.toPx()), CornerRadius(corner.toPx() + i * 2.dp.toPx()))
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xE61A1E28), Color(0xE8080A10))), cornerRadius = r); drawRoundRect(Brush.linearGradient(listOf(Color(0x2EFFFFFF), Color(0x05FFFFFF), Color.Transparent), Offset.Zero, Offset(size.width * .7f, size.height * .6f)), cornerRadius = r)
    drawRoundRect(Brush.linearGradient(listOf(glow, glow.copy(alpha = .35f), glow), Offset.Zero, Offset(size.width, size.height)), cornerRadius = r, style = Stroke(1.5.dp.toPx()))
}

@Composable
private fun FloatPage(state: LauncherState, look: String, glow: Color) {
    val ctx = LocalContext.current; fun shut() { FloatMenu.open = false }
    fun run(a: LaunchApp) { if (a.pkg.startsWith("pulse:") && !a.pkg.startsWith("pulse:extra:")) openDesktopItem(ctx, a.pkg, look) else state.open(a); shut() }
    fun page(route: String) { openDesktopItem(ctx, "pulse:x:$route", look); shut() }
    @Composable fun Grid(l: List<LaunchApp>) = LazyVerticalGrid(GridCells.Adaptive(68.dp), Modifier.fillMaxSize()) { items(l, key = { it.pkg }) { a ->
        Column(Modifier.clip(RoundedCornerShape(12.dp)).appTap(state, a) { run(a) }.padding(vertical = 7.dp, horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) { LaunchAppPicture(a, 40.dp, glow, Color.White); Text(a.label, color = INK, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp)) } } }
    @Composable fun Flip(icon: String, name: String, on: Boolean, set: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { set(!on) }.padding(horizontal = 8.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, if (on) glow else DIM, 20.dp); Text(name, color = INK, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 11.dp).weight(1f))
        Box(Modifier.size(38.dp, 21.dp).clip(CircleShape).background(if (on) glow else Color(0xFF333A47)), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) { Box(Modifier.padding(3.dp).size(15.dp).clip(CircleShape).background(Color.White)) } }
    @Composable fun Flag(icon: String, en: String, trk: String, key: String, def: Boolean) { val on = LauncherPrefs.lxOn(key, def); Flip(icon, tr(en, trk), on) { LauncherPrefs.setLx(ctx, key, it) } }
    @Composable fun Go(icon: String, name: String, go: () -> Unit) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = go).padding(horizontal = 8.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) { PIcon(icon, glow, 20.dp); Text(name, color = INK, fontSize = 13.5.sp, maxLines = 1, modifier = Modifier.padding(start = 11.dp).weight(1f)); PIcon("chevron", DIM, 12.dp) }
    @Composable fun Pick(l: List<Pair<String, String>>, sel: String, set: (String) -> Unit) = Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { l.forEach { (id, name) -> val on = id == sel
        Text(name, color = if (on) Color.White else DIM, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (on) glow.copy(alpha = .35f) else Color(0xFF1C212C)).border(1.dp, if (on) glow else Color(0xFF2C3340), RoundedCornerShape(8.dp)).clickable { set(id) }.padding(horizontal = 11.dp, vertical = 6.dp)) } }
    @Composable fun Col(content: @Composable () -> Unit) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { content() }
    when (FloatMenu.tab) {
        "home" -> { var now by remember { mutableStateOf(java.util.Date()) }; LaunchedVisible(Unit) { while (true) { now = java.util.Date(); kotlinx.coroutines.delay(1000) } }
            Column(Modifier.fillMaxSize()) {
                Text(android.text.format.DateFormat.getTimeFormat(ctx).format(now), color = INK, fontSize = 34.sp, fontWeight = FontWeight.Light, modifier = Modifier.padding(start = 8.dp)); Text(java.text.SimpleDateFormat("EEEE, d MMMM", java.util.Locale.getDefault()).format(now), color = DIM, fontSize = 13.sp, modifier = Modifier.padding(start = 9.dp, bottom = 8.dp))
                val wins = DesktopWindows.list.filter { it.start != "win:pc" }
                if (wins.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { wins.sortedByDescending { it.z }.forEach { w ->
                    Text(w.title, color = INK, fontSize = 12.sp, maxLines = 1, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF1C212C)).border(1.dp, glow.copy(alpha = if (w.min) .2f else .6f), RoundedCornerShape(8.dp)).clickable { LinuxDesk.ws = w.ws; w.min = false; DesktopWindows.front(w); shut() }.padding(horizontal = 11.dp, vertical = 7.dp)) } }
                Grid((RingBar.items(state) + state.apps.sortedByDescending { it.installed }.take(8)).distinctBy { it.pkg }) } }
        "apps" -> { var q by remember { mutableStateOf("") }
            Column { Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF12161F)).border(1.dp, glow.copy(alpha = .45f), RoundedCornerShape(12.dp)).padding(horizontal = 11.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { PIcon("search", DIM, 16.dp)
                Box(Modifier.padding(start = 8.dp).weight(1f)) { if (q.isEmpty()) Text(tr("Search", "Ara"), color = DIM, fontSize = 14.sp); BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = INK, fontSize = 14.sp), cursorBrush = SolidColor(glow), modifier = Modifier.fillMaxWidth()) } }
                Grid(remember(q, state.apps) { state.apps.filter { !it.pkg.startsWith("pulse:x:win:fun:") && it.label.contains(q.trim(), true) } }) } }
        "games" -> Grid(remember(state.apps) { (listOf(LaunchApp(tr("Game Hub", "Oyun Merkezi"), "pulse:x:gamehub", null, iconKey = "games"), LaunchApp(tr("Games", "Oyunlar"), "pulse:games", null, iconKey = "play")) + state.apps.filter { startGroup(it) == StartGroup.GAMES || it.pkg in setOf("pulse:mines", "pulse:solitaire", "pulse:freecell") }).distinctBy { it.pkg } })
        "tools" -> Grid(remember { LinuxMix.HUB.flatMap { it.tools }.map { LaunchApp(tr(it.en, it.trName), "pulse:x:" + it.route, null, iconKey = it.icon) }.distinctBy { it.pkg } })
        "settings" -> Col { Flag("cube", "3D glass windows", "3B cam pencereler", "g3.on", false); Flag("planet", "Space", "Uzay", "sky.wall", false); Flag("rain", "Weather on the desktop", "Masaüstünde hava", "sky.wx", false); Flag("gauge", "Lite", "Hafif", "lite", false)
            Flag("tag", "Names under icons", "Simge adları", "desk.names", true); Flag("refresh", "Ring turns on its own", "Halka kendi dönsün", "ring.turn", false); Flag("align", "Names on the ring", "Halkada adlar", "ring.names", false)
            Pick(listOf("0.8" to "S", "1.0" to "M", "1.2" to "L", "1.45" to "XL"), RingBar.size().toString()) { LauncherPrefs.setLx(ctx, "ring.k", it) }; Go("settings", tr("All settings", "Tüm ayarlar")) { openLinuxSettings(ctx, look); shut() } }
        "themes" -> Col { Pick(listOf("glass" to tr("Glass", "Cam"), "black" to tr("Black", "Siyah"), "silver" to tr("Silver", "Gümüş"), "neon" to "Neon"), RingBar.style()) { LauncherPrefs.setLx(ctx, "ring.style", it) }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) { SpaceKit.THEMES.forEach { t -> val on = t.id == SpaceKit.theme().id; Box(Modifier.size(34.dp).clip(CircleShape).background(t.glow).border(if (on) 3.dp else 0.dp, if (on) Color.White else Color.Transparent, CircleShape).clickable { LauncherPrefs.setLx(ctx, "sky.theme", t.id) }) } }
            LinuxMix.ALL.forEach { m -> val on = LinuxMix.now()?.id == m.id; val b = remember(m.id) { LinuxMix.logo(ctx, m.id) }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (on) glow.copy(alpha = .2f) else Color.Transparent).clickable { LinuxMix.put(ctx, m) }.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) { if (b != null) androidx.compose.foundation.Image(b, null, Modifier.size(24.dp)) else Box(Modifier.size(20.dp).clip(CircleShape).background(m.accent)) }
                    Text(m.name, color = INK, fontSize = 13.5.sp, modifier = Modifier.padding(start = 10.dp).weight(1f)); if (on) PIcon("check", glow, 15.dp) } } }
        "assist" -> Col { FloatAssist(look, glow) { shut() } }
        else -> Col { Go("lock", tr("Lock", "Kilitle")) { LauncherSession.lockOpen = true; shut() }; Go("windows", tr("Show desktop", "Masaüstünü göster")) { LinuxDesk.showDesktop(look); shut() }; Go("close", tr("Close all windows", "Tüm pencereleri kapat")) { DesktopWindows.list.toList().forEach { DesktopWindows.close(it) }; shut() }
            Go("power", tr("Power off, restart, log out", "Kapat, yeniden başlat, çıkış")) { LinuxLogout.open = true; shut() } }
    }
}

@Composable
private fun FloatAssist(look: String, glow: Color, shut: () -> Unit) { val ctx = LocalContext.current
    val on = DeskBuddy.on() && !DeskBuddy.hidden
    @Composable fun One(name: String, sel: Boolean, pic: @Composable () -> Unit, go: () -> Unit) = Column(Modifier.width(84.dp).clip(RoundedCornerShape(12.dp)).background(if (sel) glow.copy(alpha = .22f) else Color(0xFF141924)).border(1.dp, if (sel) glow else Color(0xFF2C3340), RoundedCornerShape(12.dp)).clickable(onClick = go).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        pic(); Text(name, color = INK, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp)) }
    LazyVerticalGrid(GridCells.Adaptive(84.dp), Modifier.fillMaxWidth().height(330.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        item { One("Tux", TuxPet.on(look), { val stage = remember { BodyStage(true, 1f, 60) }; val d = LocalDensity.current.density; LaunchedEffect(Unit) { val s = 60 * d; stage.list = TuxPet.pose(s / 2, s * .52f, s / 128f, .35f, 0f, 0f, .7f, 0f, 0f, 0f, false, 0f, .1f) }; GlView(stage, Modifier.size(60.dp), false) }) { LauncherPrefs.setLx(ctx, "tux.on", !TuxPet.on(look)) } }
        items(DeskBuddy.KINDS) { k -> One(DeskBuddy.kindName(k), on && DeskBuddy.kind() == k, { androidx.compose.foundation.Canvas(Modifier.size(60.dp)) { with(DeskBuddy) { drawBuddy(k, look, "idle", .1f, false, true, false) } } }) {
            if (on && DeskBuddy.kind() == k) LauncherPrefs.setLx(ctx, "buddy.on", false) else { DeskBuddy.hidden = false; LauncherPrefs.setLx(ctx, "buddy.kind", k); LauncherPrefs.setLx(ctx, "buddy.on", true) } } } }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (on) listOf("voice" to { DeskBuddy.chat = true; shut() }, "settings" to { DesktopWindows.open("page:buddy", tr("Desktop assistant", "Masaüstü asistanı")); shut() }).forEach { (i, go) -> Box(Modifier.size(42.dp).clip(CircleShape).background(glow.copy(alpha = .25f)).clickable { go() }, contentAlignment = Alignment.Center) { PIcon(i, INK, 19.dp) } } }
}
