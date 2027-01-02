package com.umutk.pulse.extras.launcher

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.PIcon
import com.umutk.pulse.features.TermMono
import com.umutk.pulse.tr
import kotlin.math.hypot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------- the parts of the rows

@Composable
internal fun LxFlip(k: LxKit, icon: String?, name: String, on: Boolean, set: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(k.shape).clickable { set(!on) }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { PIcon(icon, k.accent, 20.dp); Spacer(Modifier.size(12.dp)) }
        Text(name, color = k.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Box(Modifier.size(38.dp, 20.dp).clip(CircleShape).background(if (on) k.accent else k.line), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
            Box(Modifier.padding(3.dp).size(14.dp).clip(CircleShape).background(Color.White))
        }
    }
}

@Composable
internal fun LxGo(k: LxKit, icon: String, name: String, on: Boolean = false, more: Boolean = true, go: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(k.shape).clickable(onClick = go).padding(vertical = 11.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, k.accent, 20.dp)
        Text(name, color = k.text, fontSize = 14.sp, modifier = Modifier.padding(start = 12.dp).weight(1f))
        if (on) PIcon("check", k.accent, 15.dp) else if (more) PIcon("chevron", k.sub, 13.dp)
    }
}

@Composable
internal fun LxPick(k: LxKit, l: List<Pair<String, String>>, sel: String, modifier: Modifier = Modifier, set: (String) -> Unit) {
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { l.forEach { (id, n) -> LxButton(k, n, primary = id == sel) { set(id) } } }
}

@Composable
internal fun LxSlide(k: LxKit, name: String, value: Float, set: (Float) -> Unit) {
    var v by remember(value) { mutableFloatStateOf(value) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, color = k.text, fontSize = 14.sp, modifier = Modifier.weight(.4f))
        androidx.compose.material3.Slider(v, { v = it }, onValueChangeFinished = { set(v) }, modifier = Modifier.weight(.6f), colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = k.accent, activeTrackColor = k.accent, inactiveTrackColor = k.line))
    }
}

private fun openIn(ctx: Context, route: String, title: String) { if (LauncherPrefs.windowedApps && LauncherPrefs.look in LINUX_LOOKS) DesktopWindows.open(route, title) else openDesktopItem(ctx, "pulse:x:$route", LauncherPrefs.look) }

// ---------------------------------------------------------------- the window

/** What the distribution of the desktop is known for: fifteen things, each working here. */
@Composable
fun DistroCenter() {
    val k = lxKit(); val ctx = LocalContext.current; val look = LauncherPrefs.look.takeIf { it in LINUX_LOOKS } ?: "kali"; val id = DistroKit.distroId(look)
    var page by remember(id) { mutableStateOf("") }; var title by remember(id) { mutableStateOf("") }
    LxBody(k) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (page.isNotEmpty()) {
                Box(Modifier.size(34.dp).clip(k.shape).clickable { page = "" }, contentAlignment = Alignment.Center) { PIcon("back", k.text, 18.dp) }
                Text(title, color = k.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
            } else {
                MixLogo(look, 30.dp) { XfceMenuPicture(distro(look), 30.dp) }
                Text(DistroKit.name(id), color = k.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp).weight(1f))
                LxButton(k, "Linux Mix", icon = "palette") { openIn(ctx, "linux:mix", "Linux Mix") }
            }
        }
        when (page) {
            "" -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 10.dp)) {
                val list = remember(id) { DistroKit.of(id) }; val quiet = DistroKit.quietRev.let { DistroKit.isQuiet(ctx) }
                list.forEach { (f, name) ->
                    val pick = f.pick; val act = f.act
                    when {
                        pick != null -> Column(Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) { PIcon(f.icon, k.accent, 20.dp); Text(name, color = k.text, fontSize = 14.sp, modifier = Modifier.padding(start = 12.dp)) }
                            LxPick(k, pick(), f.now(), Modifier.padding(start = 32.dp, top = 7.dp)) { f.put(ctx, it) }
                        }
                        f.key.isNotEmpty() -> LxFlip(k, f.icon, name, LauncherPrefs.lxOn(f.key, f.def)) { LauncherPrefs.setLx(ctx, f.key, it); if (f.key == "dk.tile" && !it) DistroKit.untile() }
                        act != null -> LxGo(k, f.icon, name, on = (f.icon == "bell" && quiet) || (f.icon == "timer" && DistroKit.focusEnd != 0L), more = false) { act(ctx) }
                        f.page.isNotEmpty() -> LxGo(k, f.icon, name) { title = name; page = f.page }
                        else -> LxGo(k, f.icon, name) { openIn(ctx, f.route, name) }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
            "snaps" -> Snapshots(k)
            "conf" -> ConfText(k)
            "priv" -> Privacy(k)
            "pass" -> Passwords(k)
            else -> Fortune(k)
        }
    }
}

@Composable
private fun Snapshots(k: LxKit) {
    val ctx = LocalContext.current; val list = remember(DistroKit.snapRev) { DistroKit.snaps(ctx) }; var ask by remember { mutableStateOf<java.io.File?>(null) }
    val fmt = remember { java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
        LxButton(k, tr("Take one now", "Şimdi al"), primary = true, icon = "camera") { DistroKit.snap(ctx) }
        Spacer(Modifier.height(10.dp))
        list.forEach { f ->
            val p = remember(f.name) { runCatching { java.util.Properties().apply { f.inputStream().use { load(it) } } }.getOrNull() }; val look = p?.getProperty("look").orEmpty()
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(k.shape).background(k.panel).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(fmt.format(java.util.Date(f.name.substringBefore('.').toLongOrNull() ?: 0L)), color = k.text, fontSize = 14.sp)
                    Text(LinuxMix.ALL.firstOrNull { it.id == p?.getProperty("lx.mix.$look") }?.name ?: look, color = k.sub, fontSize = 12.sp)
                }
                if (ask == f) LxButton(k, tr("Restore", "Geri yükle"), primary = true) { ask = null; DistroKit.back(ctx, f) }
                else Box(Modifier.size(36.dp).clip(k.shape).clickable { ask = f }, contentAlignment = Alignment.Center) { PIcon("restore", k.accent, 20.dp) }
                Box(Modifier.size(36.dp).clip(k.shape).clickable { f.delete(); DistroKit.snapRev++ }, contentAlignment = Alignment.Center) { PIcon("delete", k.sub, 18.dp) }
            }
        }
    }
}

@Composable
private fun ConfText(k: LxKit) {
    val ctx = LocalContext.current; var t by remember { mutableStateOf(DistroKit.text()) }; var bad by remember { mutableIntStateOf(-1) }
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
        Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            LxButton(k, tr("Apply", "Uygula"), primary = true) { bad = DistroKit.apply(ctx, t); if (bad == 0) t = DistroKit.text() }
            LxButton(k, tr("Reload", "Yenile"), icon = "refresh") { t = DistroKit.text(); bad = -1 }
            if (bad > 0) Text(tr("Line", "Satır") + " $bad", color = Color(0xFFFF6B6B), fontSize = 13.sp) else if (bad == 0) PIcon("check", k.accent, 18.dp)
        }
        Box(Modifier.fillMaxSize().clip(k.shape).background(Color.Black).border(1.dp, k.line, k.shape).verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(10.dp)) {
            BasicTextField(t, { t = it; bad = -1 }, textStyle = TextStyle(color = Color(0xFFD6DEEB), fontSize = 12.sp, fontFamily = TermMono), cursorBrush = SolidColor(k.accent))
        }
    }
}

@Composable
private fun Privacy(k: LxKit) {
    val ctx = LocalContext.current; var map by remember { mutableStateOf<Map<DistroKit.Guard, List<DistroKit.Has>>?>(null) }; var open by remember { mutableStateOf<DistroKit.Guard?>(null) }; var turn by remember { mutableIntStateOf(0) }
    val owner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    // back from an app's settings: what was changed there shows
    DisposableEffect(owner) {
        val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) turn++ }
        owner.lifecycle.addObserver(o); onDispose { owner.lifecycle.removeObserver(o) }
    }
    LaunchedEffect(turn) { map = withContext(Dispatchers.IO) { DistroKit.guard(ctx) } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
        val m = map; val most = m?.values?.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
        DistroKit.GUARDS.forEach { g ->
            val l = m?.get(g).orEmpty()
            Column(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(k.shape).background(k.panel)) {
                Row(Modifier.fillMaxWidth().clickable { open = if (open === g) null else g }.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon(g.icon, k.accent, 20.dp)
                    Column(Modifier.padding(horizontal = 12.dp).weight(1f)) {
                        Text(tr(g.en, g.trName), color = k.text, fontSize = 14.sp)
                        Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(4.dp).clip(CircleShape).background(k.line)) { Box(Modifier.fillMaxWidth(l.size / most.toFloat()).height(4.dp).background(k.accent)) }
                    }
                    Text(if (m == null) "…" else "${l.size}", color = k.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                if (open === g) l.forEach { a ->
                    val ic = remember(a.pkg) { runCatching { ctx.packageManager.getApplicationIcon(a.pkg).toBitmap(72, 72).asImageBitmap() }.getOrNull() }
                    Row(Modifier.fillMaxWidth().clickable { runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + a.pkg)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                        .padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (ic != null) Image(ic, null, Modifier.size(24.dp))
                        Text(a.label, color = k.text, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp).weight(1f)); PIcon("settings", k.sub, 16.dp)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun Passwords(k: LxKit) {
    val ctx = LocalContext.current; var n by remember { mutableIntStateOf(18) }; var signs by remember { mutableStateOf(true) }; var turn by remember { mutableIntStateOf(0) }
    val p = remember(n, signs, turn) { DistroKit.password(n, signs) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
        Text(p, color = k.text, fontSize = 19.sp, fontFamily = TermMono, modifier = Modifier.fillMaxWidth().clip(k.shape).background(Color.Black).border(1.dp, k.line, k.shape).padding(14.dp))
        Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LxButton(k, tr("Copy", "Kopyala"), primary = true, icon = "copy") {
                val c = ClipData.newPlainText("", p)
                // the phone's clipboard preview shows dots instead of the password
                if (android.os.Build.VERSION.SDK_INT >= 24) c.description.extras = android.os.PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
                runCatching { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(c) }
            }
            LxButton(k, tr("New", "Yeni"), icon = "refresh") { turn++ }
        }
        LxPick(k, listOf(12, 18, 24, 32, 48).map { "$it" to "$it" }, "$n") { n = it.toInt() }
        LxFlip(k, null, "!@#", signs) { signs = it }
    }
}

private val SAYINGS = listOf(
    "There is no place like 127.0.0.1." to "127.0.0.1 gibisi yok.", "It works on my machine." to "Bende çalışıyor.", "A backup you never tried is a wish." to "Denenmemiş yedek, dilektir.",
    "Read the error. Then read it again." to "Hatayı oku. Sonra bir daha oku.", "Small steps, short commits." to "Küçük adım, kısa commit.", "The best code is the code you removed." to "En iyi kod, sildiğin koddur.",
    "If it is quiet, check the logs." to "Sessizse günlüğe bak.", "Tea first, then sudo." to "Önce çay, sonra sudo.", "A full disk tells no lies." to "Dolu disk yalan söylemez.",
    "Every shell has its pearl." to "Her kabuğun bir incisi vardır.", "Sleep is also a system call." to "Uyku da bir sistem çağrısıdır.", "Today's hack is tomorrow's feature." to "Bugünün hilesi, yarının özelliği.")
private val TUX = "    \\\n     \\\n       .--.\n      |o_o |\n      |:_/ |\n     //   \\ \\\n    (|     | )\n   /'\\_   _/`\\\n   \\___)=(___/"
private val COW = "   \\   ^__^\n    \\  (oo)\\_______\n       (__)\\       )\\/\\\n           ||----w |\n           ||     ||"

@Composable
private fun Fortune(k: LxKit) {
    var i by remember { mutableIntStateOf(SAYINGS.indices.random()) }; var tux by remember { mutableStateOf(false) }
    val s = SAYINGS[i].let { tr(it.first, it.second) }; val bar = "-".repeat(s.length + 2)
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Text(" $bar\n< $s >\n $bar\n" + if (tux) TUX else COW, color = Color(0xFFD6DEEB), fontSize = 12.sp, lineHeight = 15.sp, fontFamily = TermMono, softWrap = false,
            modifier = Modifier.fillMaxWidth().clip(k.shape).background(Color.Black).horizontalScroll(rememberScrollState()).padding(12.dp))
        Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LxButton(k, "fortune", primary = true) { i = (i + 1 + (0 until SAYINGS.size - 1).random()) % SAYINGS.size }
            LxButton(k, if (tux) "cow" else "tux") { tux = !tux }
        }
    }
}

// ---------------------------------------------------------------- what stays on the desktop

/** Tiling, corners, Night Light, Conky, xeyes, the focus timer and the slideshow of the Linux desktops: only what is turned on is there. */
@Composable
internal fun DistroLayer(look: String) {
    val ctx = LocalContext.current; val den = LocalDensity.current.density
    if (LauncherPrefs.lxOn("dk.tile", false)) LaunchedEffect(look) {
        snapshotFlow { listOf(LinuxDesk.ws, DistroKit.areaW.toInt(), DistroKit.areaH.toInt()) + DistroKit.here(look).map { it.id.toInt() }.sorted() }.collect { DistroKit.arrange(look) }
    }
    if (LauncherPrefs.lxOn("dk.awake", false)) { val v = LocalView.current; DisposableEffect(v) { val was = v.keepScreenOn; v.keepScreenOn = true; onDispose { v.keepScreenOn = was } } }
    var at by remember { mutableStateOf(Offset.Zero) }; var room by remember { mutableStateOf(Size.Zero) }
    // top left: the programs; top right: show the desktop; bottom left and right: the workspaces beside this one
    if (LauncherPrefs.lxOn("dk.corners", false)) LaunchedEffect(room, look) {
        if (room.width <= 0f) return@LaunchedEffect
        var armed = true; val e = 9f * den
        snapshotFlow { DeskPointer.pos }.collect { p ->
            if (p == null) return@collect
            val x = p.x - at.x; val y = p.y - at.y; val l = x < e; val r = x > room.width - e; val t = y < e; val b = y > room.height - e
            if ((l || r) && (t || b)) {
                if (armed) { armed = false; if (t && l) LauncherSession.startOpen = !LauncherSession.startOpen else if (t) LinuxDesk.showDesktop(look) else LinuxDesk.go(LinuxDesk.ws + if (l) -1 else 1) }
            } else if ((x > e * 4 && x < room.width - e * 4) || (y > e * 4 && y < room.height - e * 4)) armed = true
        }
    }
    val mins = LauncherPrefs.lxStr("dk.slide", "0").toIntOrNull() ?: 0
    if (mins > 0) LaunchedVisible(mins, look) {
        while (true) {
            delay(mins * 60_000L)
            val i = (LauncherPrefs.wallIndex(look) + 1) % LinuxWalls.count(look); LinuxWalls.ensure(ctx, look, i)
            LauncherPrefs.setWallIndex(look, i); LauncherPrefs.wallFileLand = ""; LauncherPrefs.save(ctx)
        }
    }
    Box(Modifier.fillMaxSize().onGloballyPositioned { at = it.positionInRoot(); room = Size(it.size.width.toFloat(), it.size.height.toFloat()) }) {
        val clear = !LauncherSession.startOpen && DesktopWindows.list.none { !it.min && LinuxDesk.shows(it, look) }
        if (clear && LauncherPrefs.lxOn("dk.conky", false) && room.width > 0f) Conky(look, room)
        if (LauncherPrefs.lxOn("dk.eyes", false) && !LauncherSession.startOpen && room.width > 0f) Eyes(room, at)
        if (DistroKit.focusEnd != 0L) FocusChip(look, Modifier.align(Alignment.TopCenter))
        val mode = LauncherPrefs.lxStr("dk.night", ""); var night by remember(mode) { mutableStateOf(DistroKit.nightOn()) }
        if (mode == "eve") LaunchedVisible(mode) { while (true) { night = DistroKit.nightOn(); delay(60_000) } }
        if (night) Canvas(Modifier.fillMaxSize()) { drawRect(Color(0xFFFFB46B), blendMode = BlendMode.Multiply) }
    }
}

/** A place kept as a share of the screen, moved by dragging. */
@Composable
private fun Placed(key: String, dx: Float, dy: Float, room: Size, w: Float, h: Float, content: @Composable () -> Unit) {
    val ctx = LocalContext.current; val den = LocalDensity.current.density
    var x by remember(room) { mutableFloatStateOf(LauncherPrefs.lxStr("$key.x", "").toFloatOrNull() ?: dx) }; var y by remember(room) { mutableFloatStateOf(LauncherPrefs.lxStr("$key.y", "").toFloatOrNull() ?: dy) }
    val mx = (room.width - w * den).coerceAtLeast(1f); val my = (room.height - h * den).coerceAtLeast(1f)
    Box(Modifier.offset { IntOffset((x * mx).toInt(), (y * my).toInt()) }.pointerInput(room) {
        detectDragGestures(onDragEnd = { LauncherPrefs.setLx(ctx, "$key.x", x); LauncherPrefs.setLx(ctx, "$key.y", y) }) { c, p -> c.consume(); x = (x + p.x / mx).coerceIn(0f, 1f); y = (y + p.y / my).coerceIn(0f, 1f) }
    }) { content() }
}

@Composable
private fun Conky(look: String, room: Size) {
    val ctx = LocalContext.current; val accent = distro(look).accent; var rows by remember { mutableStateOf<List<Triple<String, String, Float>>>(emptyList()) }
    LaunchedVisible(look) {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager; var rx = android.net.TrafficStats.getTotalRxBytes(); var tx = android.net.TrafficStats.getTotalTxBytes()
        while (true) {
            rows = withContext(Dispatchers.IO) { runCatching {
                val cpu = cpuFreqs().average().toFloat().let { if (it.isNaN()) 0f else it.coerceIn(0f, 1f) }
                val mi = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }; val used = mi.totalMem - mi.availMem
                val fs = android.os.StatFs(android.os.Environment.getDataDirectory().path); val all = fs.blockCountLong * fs.blockSizeLong; val busy = all - fs.availableBlocksLong * fs.blockSizeLong
                val r = android.net.TrafficStats.getTotalRxBytes(); val t = android.net.TrafficStats.getTotalTxBytes(); val dr = (r - rx).coerceAtLeast(0L) / 2; val dt = (t - tx).coerceAtLeast(0L) / 2; rx = r; tx = t
                val up = android.os.SystemClock.elapsedRealtime() / 60000; val bat = (ctx.getSystemService(Context.BATTERY_SERVICE) as? android.os.BatteryManager)?.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 0
                listOf(Triple("uptime", "%dd %02d:%02d".format(up / 1440, up / 60 % 24, up % 60), -1f), Triple("cpu", "%.0f%%".format(cpu * 100), cpu), Triple("ram", lxSize(used), used / mi.totalMem.coerceAtLeast(1L).toFloat()),
                    Triple("disk", lxSize(busy), busy / all.coerceAtLeast(1L).toFloat()), Triple("bat", "$bat%", bat / 100f), Triple("down", lxSize(dr) + "/s", -1f), Triple("up", lxSize(dt) + "/s", -1f))
            }.getOrDefault(rows) }
            delay(2000)
        }
    }
    val style = TextStyle(color = Color.White, fontSize = 11.5.sp, fontFamily = TermMono, shadow = Shadow(Color(0xCC000000), Offset(0f, 2f), 6f))
    Placed("dk.conky", .94f, .12f, room, 168f, 190f) {
        Column(Modifier.size(168.dp, 190.dp)) {
            Text(android.os.Build.MODEL, style = style.copy(color = accent, fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 5.dp))
            rows.forEach { (n, v, f) ->
                Row(Modifier.fillMaxWidth()) { Text(n, style = style, modifier = Modifier.weight(1f)); Text(v, style = style) }
                if (f >= 0f) Box(Modifier.padding(top = 2.dp, bottom = 4.dp).fillMaxWidth().height(3.dp).background(Color(0x44FFFFFF))) { Box(Modifier.fillMaxWidth(f.coerceIn(0f, 1f)).height(3.dp).background(accent)) }
            }
        }
    }
}

@Composable
private fun Eyes(room: Size, at: Offset) {
    var me by remember { mutableStateOf(Offset.Zero) }
    Placed("dk.eyes", .06f, .2f, room, 84f, 58f) {
        Canvas(Modifier.size(84.dp, 58.dp).onGloballyPositioned { me = it.positionInRoot() }) {
            val p = (DeskPointer.pos ?: (at + Offset(room.width / 2, room.height / 2))) - me
            for (i in 0..1) {
                val w = size.width * .46f; val h = size.height; val o = Offset(i * size.width * .54f, 0f); val c = o + Offset(w / 2, h / 2); val line = size.width * .035f
                drawOval(Color.White, o, Size(w, h)); drawOval(Color.Black, o + Offset(line / 2, line / 2), Size(w - line, h - line), style = Stroke(line))
                val d = p - c; val r = hypot(d.x, d.y).coerceAtLeast(1f); val q = minOf(1f, r / (w * .8f))
                drawOval(Color.Black, Offset(c.x + d.x / r * w * .24f * q - w * .13f, c.y + d.y / r * h * .28f * q - h * .13f), Size(w * .26f, h * .26f))
            }
        }
    }
}

@Composable
private fun FocusChip(look: String, modifier: Modifier) {
    val ctx = LocalContext.current; var left by remember { mutableStateOf(0L) }; val accent = distro(look).accent
    LaunchedEffect(DistroKit.focusEnd) {
        val end = DistroKit.focusEnd
        while (end != 0L) {
            left = (end - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            if (left == 0L) {
                runCatching { android.media.RingtoneManager.getRingtone(ctx, android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION))?.play() }
                DistroKit.focusWork = !DistroKit.focusWork; DistroKit.focusEnd = android.os.SystemClock.elapsedRealtime() + (if (DistroKit.focusWork) 25 else 5) * 60_000L; break
            }
            delay(500)
        }
    }
    Row(modifier.statusBarsPadding().padding(top = 40.dp).clip(CircleShape).background(Color(0xE6101318)).border(1.dp, accent, CircleShape).padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(if (DistroKit.focusWork) "timer" else "sleep", accent, 16.dp)
        Text("%02d:%02d".format(left / 60000, left / 1000 % 60), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp))
        Box(Modifier.size(24.dp).clip(CircleShape).clickable { DistroKit.focusEnd = 0L }, contentAlignment = Alignment.Center) { PIcon("close", Color(0xFFB8BEC8), 12.dp) }
    }
}

// ---------------------------------------------------------------- the 3D tab of Linux Mix

@Composable
internal fun Mix3D(k: LxKit, open: (String, String) -> Unit) {
    val ctx = LocalContext.current; val look = LauncherPrefs.look.takeIf { it in LINUX_LOOKS } ?: "kali"
    @Composable fun Head(s: String) = Text(s, color = k.sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 7.dp))
    @Composable fun Flag(icon: String?, name: String, key: String, def: Boolean) = LxFlip(k, icon, name, LauncherPrefs.lxOn(key, def)) { LauncherPrefs.setLx(ctx, key, it) }
    @Composable fun Pick(key: String, def: String, l: List<Pair<String, String>>) = LxPick(k, l, LauncherPrefs.lxStr(key, def), Modifier.padding(start = 4.dp, top = 2.dp, bottom = 8.dp)) { LauncherPrefs.setLx(ctx, key, it) }
    val sizes = listOf("s" to tr("Small", "Küçük"), "m" to tr("Medium", "Orta"), "l" to tr("Large", "Büyük"))
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 10.dp)) {
        Head(tr("Graphics", "Grafik"))
        LxPick(k, DistroKit.levels(), DistroKit.level(), Modifier.padding(start = 4.dp)) { DistroKit.level(ctx, it) }
        Head(tr("Windows", "Pencereler"))
        Flag("cube", tr("Glass windows", "Cam pencereler"), "g3.on", false)
        if (Glass3d.on(look)) {
            Flag(null, tr("New ones open behind", "Yeniler arkada açılsın"), "g3.behind", true)
            LxSlide(k, tr("Transparency", "Saydamlık"), Glass3d.clear() / .9f) { LauncherPrefs.setLx(ctx, "g3.clear", it * .9f) }
            LxSlide(k, tr("Glow", "Parıltı"), Glass3d.glow()) { LauncherPrefs.setLx(ctx, "g3.glow", it) }
        }
        LxGo(k, "laptop", tr("Glass computer", "Cam bilgisayar")) { LauncherPrefs.setLx(ctx, "pc.glass", true); open("win:pc", "Windows 11 PC") }
        Head(tr("Taskbar", "Görev çubuğu"))
        Flag("mic", tr("Voice helper", "Sesli yardımcı"), "holo.on", false)
        if (Holo.on(look)) Flag("bell", tr("Helper in notifications", "Yardımcı bildirimlerde"), "holo.note", false)
        Flag("ring", tr("Ring taskbar", "Halka görev çubuğu"), "ring.on", false)
        if (RingBar.on(look)) {
            Pick("ring.style", "glass", listOf("glass" to tr("Glass", "Cam"), "black" to tr("Black", "Siyah"), "silver" to tr("Silver", "Gümüş"), "neon" to "Neon"))
            if (RingBar.style() == "glass") Pick("ring.lamp", "duo", listOf("duo" to tr("Blue and gold", "Mavi ve altın"), "theme" to tr("Theme colour", "Tema rengi")))
            fun span(key: String, now: Float, lo: Float, hi: Float): Pair<Float, (Float) -> Unit> = ((now - lo) / (hi - lo)).coerceIn(0f, 1f) to { v -> LauncherPrefs.setLx(ctx, "ring.$key", lo + (hi - lo) * v) }
            span("k", RingBar.size(), .6f, 1.6f).let { (v, set) -> LxSlide(k, tr("Size", "Boyut"), v, set) }
            span("icon", RingBar.icon(), .6f, 1.6f).let { (v, set) -> LxSlide(k, tr("Icons", "Simgeler"), v, set) }
            span("lift", RingBar.lift(), 0f, 320f).let { (v, set) -> LxSlide(k, tr("Height above the edge", "Kenardan yükseklik"), v, set) }
            if (RingBar.style() == "glass") { span("clear", RingBar.clear(), 0f, .95f).let { (v, set) -> LxSlide(k, tr("Transparency", "Saydamlık"), v, set) }; span("light", RingBar.light(), 0f, 1.4f).let { (v, set) -> LxSlide(k, tr("Light", "Işık"), v, set) } }
            span("speed", RingBar.speed(), .2f, 4f).let { (v, set) -> LxSlide(k, tr("Turning speed", "Dönüş hızı"), v, set) }
            Flag(null, tr("Only the ring", "Yalnız halka"), "ring.alone", true); Flag(null, tr("Names on the ring", "Halkada adlar"), "ring.names", false); Flag(null, tr("Turns on its own", "Kendi dönsün"), "ring.turn", false)
            val gone = RingBar.off(); RingBar.fixed().forEach { a -> LxFlip(k, a.iconKey, a.label, a.pkg !in gone) { RingBar.put(ctx, a.pkg, it) } }
        }
        Head(tr("Desktop", "Masaüstü"))
        Pick("desk.shape", "plain", listOf("plain" to tr("Icons", "Simge"), "disc" to tr("Discs", "Disk"), "case" to tr("Game cases", "Oyun kutusu")))
        if (DeskShape.of(look) == "disc") { Flag(null, tr("Disc player", "Disk çalar"), "disc.box", true); if (DeskShape.player(look)) { Pick("disc.kind", "console", listOf("console" to tr("Console", "Konsol"), "box" to tr("Box", "Kutu"))); Pick("disc.size", "m", sizes); Flag(null, tr("Discs fly into it", "Diskler içine uçsun"), "disc.move", true) } }
        Flag("tag", tr("Names under icons", "Simge adları"), "desk.names", true); Flag("planet", tr("Space", "Uzay"), "sky.wall", false); Flag("rain", tr("Weather", "Hava"), "sky.wx", false)
        if (DeskWeather.on()) { Flag(null, tr("Sun", "Güneş"), "wx.sun", true); Flag(null, tr("Moon", "Ay"), "wx.moon", true); Flag(null, tr("Clouds", "Bulutlar"), "wx.cloud", true); Flag(null, tr("Rain and snow", "Yağmur ve kar"), "wx.rain", true); Flag(null, tr("Wind", "Rüzgâr"), "wx.wind", true); Flag(null, tr("Lightning", "Şimşek"), "wx.bolt", true); Flag(null, tr("Fog", "Sis"), "wx.fog", true) }
        Flag("bird", "Tux", "tux.on", false)
        if (TuxPet.on(look)) { Pick("tux.size", "m", sizes); Flag(null, tr("Walks", "Yürüsün"), "tux.walk", true) }
        Flag("shield", tr("Shandu and Gendu", "Shandu ve Gendu"), "guards.on", false)
        if (Guards.on(look)) { Pick("guards.size", "m", sizes); Flag(null, tr("They talk by themselves", "Kendiliğinden konuşsunlar"), "guards.talk", true) }
        LxFlip(k, "pointer", tr("Space cursor", "Uzay imleci"), DeskPointer.theme(look) == "space") { LauncherPrefs.setLx(ctx, "cur.theme", if (it) "space" else "adwaita") }
        Spacer(Modifier.height(16.dp))
    }
}
