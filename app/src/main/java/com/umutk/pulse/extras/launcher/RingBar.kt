package com.umutk.pulse.extras.launcher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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

/** The taskbar as a ring of metal lying at the foot of the desktop: the programs stand round it and turn with the finger. */
internal object RingBar {
    fun on(look: String) = look in LINUX_LOOKS && LauncherPrefs.lxOn("ring.on", false)
    val STYLES = listOf("black", "silver", "neon")
    fun style() = LauncherPrefs.lxStr("ring.style", "black")
    fun names() = LauncherPrefs.lxOn("ring.names", false)
    /** Turns on its own, slowly. */
    fun turns() = LauncherPrefs.lxOn("ring.turn", false)
    fun size() = when (LauncherPrefs.lxStr("ring.size", "m")) { "s" -> .8f; "l" -> 1.2f; else -> 1f }
    fun colour(): Color = SatSys.colour() ?: SpaceKit.theme().glow
    val height: Dp get() = (112 * size()).dp
    /** How flat it lies: the sine of the angle it is seen at. */
    const val LIE = .30f

    fun items(state: LauncherState, look: String): List<LaunchApp> {
        fun own(en: String, trk: String, id: String, icon: String) = LaunchApp(tr(en, trk), id, null, iconKey = icon)
        val gallery = own("Gallery", "Galeri", "pulse:x:win:gallery", "image")
        val base = listOf(own("Files", "Dosyalar", "pulse:x:page:filestabs", "folder"), own("Browser", "Tarayıcı", "pulse:x:browser", "globe"), gallery, own("Terminal", "Uçbirim", "pulse:x:page:terminal", "terminal"),
            own("Music", "Müzik", "pulse:x:music", "music"), own("Settings", "Ayarlar", "pulse:settings", "settings"))
        return base + state.dock.filter { a -> base.none { it.pkg == a.pkg } }.take(5)
    }
}

@Composable
internal fun RingTaskbar(state: LauncherState, look: String, modifier: Modifier) {
    val ctx = LocalContext.current; val dens = LocalDensity.current; val scope = rememberCoroutineScope(); val lite = LauncherPrefs.lxOn("lite", false)
    val list = remember(state.dock, LauncherPrefs.lx) { RingBar.items(state, look) }; val n = list.size.coerceAtLeast(1); val glow = RingBar.colour(); val style = RingBar.style(); val k = RingBar.size()
    val spin = remember { Animatable((PI / 2).toFloat()) }; val stage = remember(lite) { BodyStage(!lite, if (lite) .7f else 1f, 33) }
    BoxWithConstraints(modifier.width((400 * k).dp).fillMaxWidth(.98f).height(RingBar.height)) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val r = minOf(w * .40f, h * 1.42f); val cy = h * .56f; val icon = 38 * k
        // turning on its own, until a finger is on it
        var held by remember { mutableStateOf(false) }
        if (RingBar.turns() && !lite) LaunchedVisible(held) { if (!held) { var last = withFrameNanos { it }; while (true) { val now = withFrameNanos { it }; if (now - last > 30_000_000L) { spin.snapTo(spin.value + (now - last) / 1e9f * .12f); last = now } } } }
        val metal = when (style) { "silver" -> 0xC9CFD8; "neon" -> 0x10131C; else -> 0x23262D }
        LaunchedEffect(stage, w, h, style, glow) {
            val lie = SkyBody.turn(0f, -kotlin.math.asin(RingBar.LIE), 0f)
            stage.list = listOf(GlBodies.Piece("ring:100:${if (style == "neon") 9 else 15}:${if (style == "neon") 4 else 6}:$metal:${glow.toArgb() and 0xFFFFFF}", lie, w / 2, cy + h * .10f, r / 100f, gloss = if (style == "silver") 1.2f else 1f)) }
        // the light it stands in
        Box(Modifier.fillMaxSize().drawBehind { val a = if (style == "neon") .42f else .22f; drawOval(Brush.radialGradient(listOf(glow.copy(alpha = a), glow.copy(alpha = 0f)), Offset(w / 2, cy + h * .14f), r * 1.12f), Offset(w / 2 - r * 1.15f, cy + h * .14f - r * .5f), androidx.compose.ui.geometry.Size(r * 2.3f, r)) })
        GlView(stage, Modifier.fillMaxSize(), false)
        Box(Modifier.fillMaxSize().pointerInput(n, r) {
            val v = VelocityTracker()
            detectHorizontalDragGestures(onDragStart = { held = true; v.resetTracking() }, onDragCancel = { held = false }, onDragEnd = {
                val sp = (-v.calculateVelocity().x / r).coerceIn(-9f, 9f)
                // it comes to rest with a program right in front
                scope.launch { spin.animateDecay(sp, exponentialDecay(1.6f)); val step = (2 * PI / n).toFloat(); val base = (PI / 2).toFloat(); spin.animateTo(base + Math.round((spin.value - base) / step) * step, spring(.6f, 160f)); held = false }
            }) { c, dx -> c.consume(); v.addPosition(c.uptimeMillis, c.position); scope.launch { spin.snapTo(spin.value - dx / r) } }
        })
        list.forEachIndexed { i, app ->
            val a = spin.value + i * 2f * PI.toFloat() / n; val near = sin(a)   // 1 in front, -1 behind
            val s = .84f + .28f * near
            Box(Modifier.offset { IntOffset((w / 2 + cos(a) * r - icon * density / 2).toInt(), (cy + h * .10f + near * r * RingBar.LIE - icon * density * (.62f + .30f * s)).toInt()) }.zIndex(1f + near).size(icon.dp)
                .graphicsLayer { scaleX = s; scaleY = s; alpha = .55f + .45f * (near + 1) / 2 }.clickable(remember { MutableInteractionSource() }, null) { if (app.pkg.startsWith("pulse:")) openDesktopItem(ctx, app.pkg, look) else state.open(app) }, contentAlignment = Alignment.Center) {
                LaunchAppPicture(app, (icon * .92f).dp, glow.copy(alpha = .85f), Color.White) }
            if (RingBar.names() && near > .93f) Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Center, style = TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, blurRadius = 5f)),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp))
        }
        // the middle: the menu, breathing
        val hole = (46 * k).dp; var beat by remember { mutableFloatStateOf(0f) }
        if (!lite) LaunchedVisible(Unit) { val from = withFrameNanos { it }; while (true) { withFrameNanos { beat = ((it - from) / 1e9f) }; kotlinx.coroutines.delay(30) } }
        Box(Modifier.align(Alignment.TopCenter).offset(y = with(dens) { (cy - h * .02f).toDp() } - hole / 2).zIndex(1f).size(hole).drawBehind {
            val g = .35f + .2f * sin(beat * 2.2f); drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = g), Color.Transparent), radius = size.width * .8f), size.width * .8f); drawCircle(Brush.verticalGradient(listOf(Color(0xF0282C36), Color(0xF0080A0F)))); drawCircle(glow, size.width / 2 - 1.dp.toPx(), style = Stroke(1.5.dp.toPx())) }
            .clip(CircleShape).clickable { FloatMenu.open = !FloatMenu.open }, contentAlignment = Alignment.Center) { MixLogo(look, (26 * k).dp) { LaunchAppPicture(LaunchApp("", "pulse:x:linux:kali", null, iconKey = "apps"), (26 * k).dp, glow, Color.White) } }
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
                Grid((RingBar.items(state, look) + state.apps.sortedByDescending { it.installed }.take(8)).distinctBy { it.pkg }) } }
        "apps" -> { var q by remember { mutableStateOf("") }
            Column { Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF12161F)).border(1.dp, glow.copy(alpha = .45f), RoundedCornerShape(12.dp)).padding(horizontal = 11.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { PIcon("search", DIM, 16.dp)
                Box(Modifier.padding(start = 8.dp).weight(1f)) { if (q.isEmpty()) Text(tr("Search", "Ara"), color = DIM, fontSize = 14.sp); BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = INK, fontSize = 14.sp), cursorBrush = SolidColor(glow), modifier = Modifier.fillMaxWidth()) } }
                Grid(remember(q, state.apps) { state.apps.filter { !it.pkg.startsWith("pulse:x:win:fun:") && it.label.contains(q.trim(), true) } }) } }
        "games" -> Grid(remember(state.apps) { (listOf(LaunchApp(tr("Game Hub", "Oyun Merkezi"), "pulse:x:gamehub", null, iconKey = "games"), LaunchApp(tr("Games", "Oyunlar"), "pulse:games", null, iconKey = "play")) + state.apps.filter { startGroup(it) == StartGroup.GAMES || it.pkg in setOf("pulse:mines", "pulse:solitaire", "pulse:freecell") }).distinctBy { it.pkg } })
        "tools" -> Grid(remember { LinuxMix.HUB.flatMap { it.tools }.map { LaunchApp(tr(it.en, it.trName), "pulse:x:" + it.route, null, iconKey = it.icon) }.distinctBy { it.pkg } })
        "settings" -> Col { Flag("cube", "3D glass windows", "3B cam pencereler", "g3.on", false); Flag("planet", "Space", "Uzay", "sky.wall", false); Flag("rain", "Weather on the desktop", "Masaüstünde hava", "sky.wx", false); Flag("gauge", "Lite", "Hafif", "lite", false)
            Flag("tag", "Names under icons", "Simge adları", "desk.names", true); Flag("refresh", "Ring turns on its own", "Halka kendi dönsün", "ring.turn", false); Flag("align", "Names on the ring", "Halkada adlar", "ring.names", false)
            Pick(listOf("s" to "S", "m" to "M", "l" to "L"), LauncherPrefs.lxStr("ring.size", "m")) { LauncherPrefs.setLx(ctx, "ring.size", it) }; Go("settings", tr("All settings", "Tüm ayarlar")) { openLinuxSettings(ctx, look); shut() } }
        "themes" -> Col { Pick(listOf("black" to tr("Black", "Siyah"), "silver" to tr("Silver", "Gümüş"), "neon" to "Neon"), RingBar.style()) { LauncherPrefs.setLx(ctx, "ring.style", it) }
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
