package com.umutk.pulse.extras.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * The rest of Kali's Plasma session, after what Kali ships (kali-themes: the Kali-Dark colours, the Breeze lock screen; Plasma's own overview, KRunner,
 * leave screen and context menus), drawn in Compose.
 */

/** The picture behind the lock and leave screens: the desktop's own wallpaper. */
@Composable
private fun PlasmaWall(look: String, modifier: Modifier, px: Int = 0) {
    val ctx = LocalContext.current
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    LaunchedEffect(look) { LinuxWalls.ensure(ctx, look) }
    val bmp = remember(look, land, LinuxWalls.rev, LauncherPrefs.wallFile, LauncherPrefs.wallFileLand, px) {
        val dm = ctx.resources.displayMetrics
        (if (LauncherPrefs.wallFile.isNotEmpty() || LauncherPrefs.wallFileLand.isNotEmpty()) launcherWallpaperBitmap(ctx, look, land) else null)
            ?: LinuxWalls.bitmap(ctx, look, land, if (px > 0) px else maxOf(dm.widthPixels, dm.heightPixels) / 2)
    }
    if (bmp != null) Image(bmp, null, modifier, contentScale = ContentScale.Crop) else Box(modifier.background(distro(look).fallback))
}

/** A round button of Breeze's lock and leave screens, the words under it. */
@Composable
private fun RoundAction(icon: String, label: String, on: Boolean = false, size: Dp = 48.dp, click: () -> Unit) {
    Column(Modifier.width(84.dp).clip(RoundedCornerShape(5.dp)).clickable(onClick = click).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size).clip(CircleShape).background(if (on) Plasma.hi else Color(0x33FFFFFF)).border(1.dp, if (on) Color.White else Color(0x55FFFFFF), CircleShape), contentAlignment = Alignment.Center) {
            PIcon(icon, Color.White, size * .45f)
        }
        Text(label, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 7.dp))
    }
}

// ---------------------------------------------------------------- the lock and sign-in screen

/** Breeze's lock screen and SDDM's sign-in: the blurred wallpaper with the big clock; the first touch brings the person, the password box and the ways out. */
@Composable
internal fun PlasmaLock(look: String, lock: Boolean, onUnlock: () -> Unit) {
    val ctx = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedVisible(Unit) { while (true) { now = System.currentTimeMillis(); delay(5000) } }
    var seen by remember { mutableStateOf(!lock) }
    var pass by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    val k by animateFloatAsState(if (seen) 1f else 0f, tween(260), label = "lock")
    fun go() { if (com.umutk.pulse.LoginPass.check(ctx, pass)) onUnlock() else { wrong = true; pass = "" } }
    LaunchedEffect(wrong) { if (wrong) { delay(3000); wrong = false } }
    val bat = remember(now) { (ctx.getSystemService(android.content.Context.BATTERY_SERVICE) as android.os.BatteryManager).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100) }
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) { detectTapGestures { seen = true } }) {
        PlasmaWall(look, Modifier.fillMaxSize().blur((22 * k).dp))
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .12f + .28f * k)))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(64.dp))
            Text(SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm" else "h:mm", Locale.getDefault()).format(Date(now)), color = Color.White, fontSize = 64.sp, lineHeight = 70.sp, fontWeight = FontWeight.Light)
            Text(SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date(now)), color = Color.White, fontSize = 18.sp)
            if (k > .01f) Column(Modifier.padding(top = 56.dp).graphicsLayerAlpha(k), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(100.dp).border(1.dp, Color(0x66FFFFFF), CircleShape).padding(3.dp), contentAlignment = Alignment.Center) { PlasmaUser(94.dp) }
                Text(LinuxUser.name(look), color = Color.White, fontSize = 17.sp, modifier = Modifier.padding(top = 10.dp, bottom = 16.dp))
                Row(Modifier.widthIn(max = 280.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(4.dp)).background(Plasma.bg).border(1.dp, if (pass.isEmpty()) Plasma.line else Plasma.hi, RoundedCornerShape(4.dp)).padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
                        if (pass.isEmpty()) Text(tr("Password", "Parola"), color = Plasma.dim, fontSize = 14.sp)
                        BasicTextField(pass, { pass = it; wrong = false }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 14.sp), cursorBrush = SolidColor(Plasma.hi),
                            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { go() }))
                    }
                    Box(Modifier.padding(start = 6.dp).size(36.dp).clip(RoundedCornerShape(4.dp)).background(Plasma.card).border(1.dp, Plasma.line, RoundedCornerShape(4.dp)).clickable { go() }, contentAlignment = Alignment.Center) { PIcon("forward", Color.White, 16.dp) }
                }
                Text(if (wrong) tr("Unlocking failed", "Kilit açılamadı") else "", color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp).height(20.dp))
                Row(Modifier.padding(top = 26.dp, bottom = 40.dp)) {
                    RoundAction("sleep", tr("Sleep", "Uyku")) { powerAction(ctx, "sleep") }
                    if (!lock) { RoundAction("refresh", tr("Restart", "Yeniden başlat")) { powerAction(ctx, "restart") }; RoundAction("power", tr("Shut Down", "Kapat")) { powerAction(ctx, "off") } }
                    else RoundAction("person", tr("Switch User", "Kullanıcı değiştir")) { powerAction(ctx, "signout") }
                }
            }
        }
        Row(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("battery", Color.White, 16.dp); Text("$bat%", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(start = 5.dp))
        }
    }
}

private fun Modifier.graphicsLayerAlpha(a: Float) = this.then(Modifier.graphicsLayer { alpha = a })

/** The person of the session: their own picture, else Kali's dragon in its blue disc, as Kali sets it. */
@Composable
internal fun PlasmaUser(size: Dp) {
    if (LinuxUser.photo(LocalContext.current) != null) LinuxUser.Avatar(size) else KaliPicture("kde-start.png", size) { LinuxUser.Avatar(size) }
}

// ---------------------------------------------------------------- the leave screen

/** Plasma's leave screen: the whole desktop dims, the ways out stand in a row, and the picked one runs by itself after half a minute. */
@Composable
internal fun PlasmaLeave(look: String) {
    val ctx = LocalContext.current
    val pick = LinuxLogout.pick
    var left by remember(pick) { mutableIntStateOf(30) }
    fun shut() { LinuxLogout.open = false; LinuxLogout.pick = "" }
    fun go(k: String) { shut(); if (k == "lock") LauncherSession.lockOpen = true else powerAction(ctx, k) }
    LaunchedEffect(pick) { if (pick.isNotEmpty()) { while (left > 0) { delay(1000); left-- }; go(pick) } }
    BackHandler { shut() }
    val all = listOf(Triple("sleep", "sleep", tr("Sleep", "Uyku")), Triple("restart", "refresh", tr("Restart", "Yeniden başlat")), Triple("off", "power", tr("Shut Down", "Kapat")),
        Triple("signout", "signout", tr("Log Out", "Oturumu kapat")), Triple("lock", "lock", tr("Lock", "Kilitle")))
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { shut() } }, contentAlignment = Alignment.Center) {
        PlasmaWall(look, Modifier.fillMaxSize().blur(26.dp))
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .6f)))
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            PlasmaUser(92.dp)
            Text(LinuxUser.name(look), color = Color.White, fontSize = 18.sp, modifier = Modifier.padding(top = 10.dp, bottom = 26.dp))
            val say = when (pick) {
                "off" -> tr("Shutting down in $left seconds", "$left saniye içinde kapanıyor")
                "restart" -> tr("Restarting in $left seconds", "$left saniye içinde yeniden başlıyor")
                "signout" -> tr("Logging out in $left seconds", "$left saniye içinde oturum kapanıyor")
                "sleep" -> tr("Sleeping in $left seconds", "$left saniye içinde uyuyor")
                else -> ""
            }
            all.chunked(if (LocalConfiguration.current.screenWidthDp >= 460) 5 else 3).forEach { row -> Row { row.forEach { (k, icon, label) -> RoundAction(icon, label, k == pick, 56.dp) { go(k) } } } }
            Text(say, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(top = 20.dp).height(20.dp))
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (pick.isNotEmpty()) PlasmaButton(tr("OK", "Tamam"), true) { go(pick) }
                PlasmaButton(tr("Cancel", "İptal"), false) { shut() }
            }
        }
    }
}

/** A push button of the Breeze style: a thin frame, the default one filled with the highlight. */
@Composable
internal fun PlasmaButton(label: String, main: Boolean, click: () -> Unit) {
    Box(Modifier.widthIn(min = 84.dp).clip(RoundedCornerShape(5.dp)).background(if (main) Plasma.hi.copy(alpha = .45f) else Plasma.card).border(1.dp, if (main) Plasma.hi else Plasma.line, RoundedCornerShape(5.dp)).clickable(onClick = click).padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center) { Text(label, color = Color.White, fontSize = 13.sp, maxLines = 1) }
}

// ---------------------------------------------------------------- KRunner

/** One answer of KRunner. */
private class Hit(val kind: String, val label: String, val app: LaunchApp?, val icon: String, val go: () -> Unit)

/** KRunner: the search box that hangs from the top of the screen; programs, sums, the ways out and the web. */
@Composable
internal fun PlasmaRunner(look: String) {
    if (!Plasma.runner) return
    val ctx = LocalContext.current; val d = distro(look)
    var q by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    fun shut() { Plasma.runner = false }
    BackHandler { shut() }
    val phone by produceState(emptyList<LaunchApp>()) { value = withContext(Dispatchers.IO) { loadApps(ctx).filter { !it.pkg.startsWith("pulse:x:win:fun:") } } }
    LaunchedEffect(Unit) { delay(60); runCatching { focus.requestFocus() } }
    fun openApp(a: LaunchApp) {
        if (a.pkg.startsWith("pulse:")) openDesktopItem(ctx, a.pkg, look)
        else ctx.packageManager.getLaunchIntentForPackage(a.pkg)?.let { i -> runCatching { ctx.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }
    val hits = remember(q, phone) {
        val t = q.trim()
        if (t.isEmpty()) emptyList() else buildList {
            if (t.any { it.isDigit() } && t.any { it in "+-*/^%×÷" }) com.umutk.pulse.extras.keyboard.KbCalc.eval(t.replace('×', '*').replace('÷', '/'))?.let { r ->
                val s = if (r == Math.rint(r) && Math.abs(r) < 1e15) r.toLong().toString() else java.math.BigDecimal(r).round(java.math.MathContext(10)).stripTrailingZeros().toPlainString()
                add(Hit(tr("Calculator", "Hesap makinesi"), s, null, "calc") {
                    (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("", s))
                })
            }
            (LinuxApps.entries(look) + phone).distinctBy { it.pkg }.filter { it.label.contains(t, true) }.sortedBy { !it.label.startsWith(t, true) }.take(7)
                .forEach { a -> add(Hit(tr("Applications", "Uygulamalar"), a.label, a, "apps") { openApp(a) }) }
            listOf(Triple("lock", tr("Lock Screen", "Ekranı kilitle"), "lock"), Triple("off", tr("Shut Down", "Kapat"), "power"), Triple("restart", tr("Restart", "Yeniden başlat"), "refresh"), Triple("signout", tr("Log Out", "Oturumu kapat"), "signout"))
                .filter { it.second.contains(t, true) }.forEach { (k, n, i) -> add(Hit(tr("Session", "Oturum"), n, null, i) { if (k == "lock") LauncherSession.lockOpen = true else { LinuxLogout.pick = k; LinuxLogout.open = true } }) }
            add(Hit(tr("Web Search", "Web araması"), t, null, "globe") {
                runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://duckduckgo.com/?q=" + android.net.Uri.encode(t))).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            })
        }
    }
    fun run(h: Hit) { shut(); h.go() }
    val shape = RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { shut() } }.statusBarsPadding().navigationBarsPadding().imePadding().padding(top = if (Plasma.atTop()) Plasma.height() else 0.dp), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxWidth(.94f).shadow(18.dp, shape).clip(shape).background(Plasma.bg).border(1.dp, Plasma.line, shape).pointerInput(Unit) { detectTapGestures { } }.padding(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(4.dp)).background(Plasma.well).border(1.dp, Plasma.hi, RoundedCornerShape(4.dp)).padding(horizontal = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("search", Plasma.dim, 15.dp)
                    Box(Modifier.padding(start = 8.dp).weight(1f)) {
                        if (q.isEmpty()) Text(tr("Search…", "Ara…"), color = Plasma.dim, fontSize = 14.sp)
                        BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 14.sp), cursorBrush = SolidColor(Plasma.hi), modifier = Modifier.fillMaxWidth().focusRequester(focus),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { hits.firstOrNull()?.let { run(it) } }))
                    }
                }
                Box(Modifier.padding(start = 4.dp).size(34.dp).clip(RoundedCornerShape(4.dp)).clickable { shut() }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 15.dp) }
            }
            if (hits.isNotEmpty()) Column(Modifier.padding(top = 6.dp).heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                hits.forEachIndexed { i, h ->
                    if (i == 0 || hits[i - 1].kind != h.kind) Text(h.kind, color = Plasma.dim, fontSize = 11.sp, modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 3.dp))
                    Row(Modifier.fillMaxWidth().plasmaPick(i == 0).clickable { run(h) }.padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (h.app != null) LaunchAppPicture(h.app, 24.dp, d.accent, Color.White) else Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) { PIcon(h.icon, Color.White, 18.dp) }
                        Text(h.label, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp))
                    }
                }
            }
        }
    }
}

/** Breeze's picked row: the highlight's thin frame with a tint of it inside. */
internal fun Modifier.plasmaPick(on: Boolean): Modifier {
    val s = RoundedCornerShape(3.dp)
    return clip(s).background(if (on) Plasma.hi.copy(alpha = .38f) else Color.Transparent, s).border(1.dp, if (on) Plasma.hi else Color.Transparent, s)
}

// ---------------------------------------------------------------- the overview

/** KWin's overview: the real windows shrink to places side by side, the desktops stand in a row above them. */
internal object PlasmaView {
    fun open(look: String) = LauncherSession.taskViewOpen && Plasma.on(look)
    const val HEAD = 132f
    const val FOOT = 92f

    /** Where [w] goes: the middle of its place in dp and how small it gets, for a window [fw] x [fh] dp. */
    fun place(w: DWin, look: String, areaW: Float, areaH: Float, fw: Float, fh: Float): Triple<Float, Float, Float> {
        val all = DesktopWindows.list.filter { !it.min && LinuxDesk.shows(it, look) && !AppWindows.isTask(it) }.sortedBy { it.id }
        val n = all.size.coerceAtLeast(1); val i = all.indexOf(w).coerceAtLeast(0)
        val h = (areaH - HEAD - FOOT).coerceAtLeast(120f)
        val cols = Math.ceil(Math.sqrt(n * areaW.toDouble() / h)).toInt().coerceIn(1, n); val rows = (n + cols - 1) / cols
        val inRow = if (i / cols == rows - 1) n - (rows - 1) * cols else cols
        val cw = areaW / inRow; val ch = h / rows
        val k = minOf((cw - 20f) / fw, (ch - 44f) / fh, 1f).coerceAtLeast(.05f)
        return Triple(cw * (i % cols + .5f), HEAD + ch * (i / cols + .5f) - 8f, k)
    }
}

/** What the overview draws behind the windows: the dimmed desktop, the search, the desktops, and the phone's last apps at the foot. */
@Composable
internal fun PlasmaOverview(look: String) {
    val open = PlasmaView.open(look)
    val k by animateFloatAsState(if (open) 1f else 0f, tween(220), label = "overview")
    if (k <= 0f) return
    val ctx = LocalContext.current
    fun shut() { LauncherSession.taskViewOpen = false }
    if (open) BackHandler { shut() }
    val phone by produceState(emptyList<PhoneRecent>()) { value = withContext(Dispatchers.IO) { recentPhoneApps(ctx) } }
    val cfg = LocalConfiguration.current
    val ratio = (cfg.screenWidthDp.toFloat() / cfg.screenHeightDp.coerceAtLeast(1)).coerceIn(.45f, 2.2f)
    Box(Modifier.fillMaxSize().graphicsLayerAlpha(k).background(Color(0xB3101218)).pointerInput(Unit) { detectTapGestures { shut() } }) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.padding(top = 8.dp).widthIn(max = 320.dp).fillMaxWidth(.7f).height(32.dp).clip(RoundedCornerShape(4.dp)).background(Plasma.bg).border(1.dp, Plasma.line, RoundedCornerShape(4.dp))
                .clickable { shut(); Plasma.runner = true }.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("search", Plasma.dim, 14.dp); Text(tr("Search…", "Ara…"), color = Plasma.dim, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
            }
            Row(Modifier.padding(top = 10.dp).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                (0 until LinuxDesk.count()).forEach { i ->
                    val on = i == LinuxDesk.ws; val s = RoundedCornerShape(4.dp)
                    Box(Modifier.padding(horizontal = 5.dp).height(72.dp).width((72 * ratio).dp.coerceIn(40.dp, 130.dp)).clip(s).border(if (on) 2.dp else 1.dp, if (on) Plasma.hi else Color(0x55FFFFFF), s).clickable { LinuxDesk.go(i) }) {
                        PlasmaWall(look, Modifier.fillMaxSize(), 220)
                        MiniWindows(i, Modifier.fillMaxSize())
                        if (LinuxDesk.count() > 1 && i == LinuxDesk.count() - 1) Box(Modifier.align(Alignment.TopEnd).size(20.dp).clickable { LinuxDesk.setCount(ctx, LinuxDesk.count() - 1) }.background(Plasma.bg.copy(alpha = .8f)), contentAlignment = Alignment.Center) { PIcon("close", Color.White, 10.dp) }
                    }
                }
                if (LinuxDesk.count() < 8) Box(Modifier.padding(horizontal = 5.dp).size(32.dp).clip(CircleShape).background(Plasma.bg).border(1.dp, Plasma.line, CircleShape).clickable { LinuxDesk.setCount(ctx, LinuxDesk.count() + 1) }, contentAlignment = Alignment.Center) { PIcon("add", Color.White, 14.dp) }
            }
        }
        if (phone.isNotEmpty()) Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            phone.forEach { r ->
                Column(Modifier.width(72.dp).clip(RoundedCornerShape(4.dp)).clickable {
                    shut(); ctx.packageManager.getLaunchIntentForPackage(r.pkg)?.let { i -> runCatching { ctx.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (r.icon != null) Image(r.icon, null, Modifier.size(38.dp)) else Box(Modifier.size(38.dp))
                    Text(r.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

/** The windows of desktop [i] as small frames. */
@Composable
internal fun MiniWindows(i: Int, modifier: Modifier) {
    val cfg = LocalConfiguration.current
    val sw = cfg.screenWidthDp.toFloat().coerceAtLeast(1f); val sh = cfg.screenHeightDp.toFloat().coerceAtLeast(1f)
    val wins = DesktopWindows.list.filter { it.ws == i && !it.min }.sortedBy { it.z }
    Canvas(modifier) {
        wins.forEach { w ->
            val at = if (w.max) Offset.Zero else Offset((w.x / sw).coerceIn(0f, .9f) * size.width, (w.y / sh).coerceIn(0f, .9f) * size.height)
            val s = if (w.max) size else Size((if (w.wDp > 0f) w.wDp / sw else .6f).coerceIn(.15f, 1f) * size.width, (if (w.hDp in 1f..9999f) w.hDp / sh else .5f).coerceIn(.15f, 1f) * size.height)
            drawRect(Color(0xE623252E), at, s); drawRect(Color(0x88FFFFFF), at, s, style = Stroke(1.2f))
        }
    }
}

/** Plasma's pager: the desktops in two rows of the panel, the one in view in the highlight, the windows as frames. */
@Composable
internal fun PlasmaPager(room: Dp) {
    val n = LinuxDesk.count(); val rows = if (n > 1) 2 else 1; val cols = (n + rows - 1) / rows
    val h = (room - 8.dp) / rows
    val ctx = LocalConfiguration.current
    val w = (h * (ctx.screenWidthDp.toFloat() / ctx.screenHeightDp.coerceAtLeast(1)).coerceIn(.8f, 1.7f))
    Column(Modifier.wheelWorkspaces().padding(horizontal = 4.dp)) {
        (0 until rows).forEach { r ->
            Row { (0 until cols).forEach { c ->
                val i = r * cols + c
                if (i < n) Box(Modifier.padding(.5.dp).size(w, h - 1.dp).background(if (i == LinuxDesk.ws) Plasma.hi.copy(alpha = .75f) else Color(0x26FFFFFF))
                    .pointerInput(i) { detectTapGestures(onLongPress = { LauncherSession.taskViewOpen = true }) { LinuxDesk.go(i) } }) { MiniWindows(i, Modifier.fillMaxSize()) }
            } }
        }
    }
}

/** What covers a window while the overview shows: a touch picks it, the cross closes it, its name stands under it. [k] is how small the window is drawn. */
@Composable
internal fun PlasmaWindowCover(w: DWin, k: Float) {
    val up = (1f / k).coerceIn(1f, 8f)
    Box(Modifier.fillMaxSize().clickable { DesktopWindows.front(w); LauncherSession.taskViewOpen = false }) {
        Box(Modifier.align(Alignment.TopEnd).padding(4.dp * up).size(26.dp * up).clip(CircleShape).background(Plasma.hi).clickable { DesktopWindows.close(w) }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 12.dp * up) }
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp * up).clip(RoundedCornerShape(4.dp * up)).background(Plasma.bg).padding(horizontal = 8.dp * up, vertical = 4.dp * up), verticalAlignment = Alignment.CenterVertically) {
            FlatRemix.keyOf("pulse:x:" + w.start)?.let { FlatRemixIcon(it, 14.dp * up) }
            Text(w.title, color = Color.White, fontSize = (12f * up).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 5.dp * up))
        }
    }
}

// ---------------------------------------------------------------- the menus

/** Plasma's desktop menu. */
@Composable
internal fun PlasmaDesktopMenu(look: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var sub by remember { mutableStateOf("") }
    fun toggle(k: String) { sub = if (sub == k) "" else k }
    val d = distro(look)
    LinuxMenu(onClose, 270.dp) {
        LxItem("add", tr("Create New", "Yeni oluştur"), more = true, open = sub == "new") { toggle("new") }
        if (sub == "new") LxSub {
            LxItem("apps", tr("Link to Application…", "Uygulama bağlantısı…")) { onClose(); HomeSheetState.pickApp = true }
            LxItem("notes", tr("Text File…", "Metin dosyası…"), flat = "editor") { onClose(); openDesktopItem(ctx, "pulse:x:linux:edit", look) }
        }
        LxItem("folder", tr("Open in Dolphin", "Dolphin'de aç"), flat = "filemanager") { onClose(); openDesktopItem(ctx, "pulse:x:page:filestabs", look) }
        LxItem("terminal", tr("Open Terminal Here", "Uçbirimi burada aç"), "Ctrl+Alt+T", flat = "terminal") { onClose(); openDesktopItem(ctx, "pulse:x:page:terminal", look) }
        LxSep()
        LxItem("apps", tr("Icons", "Simgeler"), more = true, open = sub == "icons") { toggle("icons") }
        if (sub == "icons") LxSub {
            LxItem("sort", tr("Arrange", "Düzenle")) { onClose(); LauncherPrefs.lx = LauncherPrefs.lx.filterKeys { !it.startsWith("icon.pos.$look.") }; LauncherPrefs.save(ctx) }
            LxItem(null, tr("Names", "Adlar"), checked = LauncherPrefs.labels) { LauncherPrefs.labels = !LauncherPrefs.labels; LauncherPrefs.save(ctx) }
        }
        LxItem("laptop", tr("Virtual Desktops", "Sanal masaüstleri"), more = true, open = sub == "ws") { toggle("ws") }
        if (sub == "ws") LxSub {
            (0 until LinuxDesk.count()).forEach { i -> LxItem(null, tr("Desktop ${i + 1}", "Masaüstü ${i + 1}"), "Ctrl+F${i + 1}".takeIf { i < 4 }.orEmpty(), checked = i == LinuxDesk.ws) { onClose(); LinuxDesk.go(i) } }
            LxItem("add", tr("Add Desktop", "Masaüstü ekle"), enabled = LinuxDesk.count() < 8) { LinuxDesk.setCount(ctx, LinuxDesk.count() + 1) }
        }
        LxItem("gridView", tr("Overview", "Genel bakış"), "Meta+W") { onClose(); LauncherSession.taskViewOpen = true }
        LxSep()
        LxItem("tune", tr("Add or Manage Widgets…", "Araç takımı ekle, yönet…")) { onClose(); HomeSheetState.sheet = true }
        LxItem("palette", "Linux Mix") { onClose(); DesktopWindows.open("linux:mix", "Linux Mix") }
        LxItem("tune", tr("Configure Panel…", "Paneli yapılandır…")) { onClose(); DesktopWindows.open("linux:settings:panel", "Panel") }
        LxItem("image", tr("Desktop and Wallpaper…", "Masaüstü ve duvar kâğıdı…"), flat = "pictures") {
            onClose(); if (LauncherPrefs.windowedApps) DesktopWindows.open("linux:settings:desk", tr("Desktop and Wallpaper", "Masaüstü ve duvar kâğıdı")) else LinuxDesk.wallPick = true
        }
        LxItem("settings", tr("System Settings", "Sistem Ayarları"), flat = "settings") { onClose(); openLinuxSettings(ctx, look) }
        LxSep()
        LxItem("details", tr("More", "Diğer"), more = true, open = sub == "more") { toggle("more") }
        if (sub == "more") LxSub {
            LxItem("pointer", tr("Mouse and Touchpad…", "Fare ve dokunmatik yüzey…")) { onClose(); DesktopWindows.open("page:pointer", tr("Mouse and Touchpad", "Fare ve dokunmatik yüzey")) }
            LxItem("bird", tr("Desktop bird…", "Masaüstü kuşu…")) { onClose(); DesktopWindows.open("linux:settings:bird", tr("Desktop bird", "Masaüstü kuşu")) }
            LxItem("pointer", tr("Desktop assistant…", "Masaüstü asistanı…")) { onClose(); DesktopWindows.open("page:buddy", tr("Desktop assistant", "Masaüstü asistanı")) }
            LxSep()
            lxDesks(d).forEach { (k, n) -> LxItem(null, n, checked = lxDesk(d) == k) { onClose(); setLxDesk(ctx, d, k) } }
            LxSep()
            Distro.values().forEach { x -> LxItem(null, x.en, checked = x.id == look) { onClose(); if (x.id != look) switchLauncherLook(ctx, x.id) } }
        }
        LxSep()
        LxItem("lock", tr("Lock Screen", "Ekranı kilitle"), "Meta+L") { onClose(); LauncherSession.lockOpen = true }
        LxItem("signout", tr("Leave…", "Çık…"), "Ctrl+Alt+Del") { onClose(); LinuxLogout.pick = ""; LinuxLogout.open = true }
    }
}

/** KWin's window menu. */
@Composable
internal fun PlasmaWindowMenu(w: DWin, onClose: () -> Unit) {
    var sub by remember { mutableStateOf("") }
    val area = LocalConfiguration.current.screenWidthDp.toFloat()
    LinuxMenu(onClose, 250.dp) {
        if (LinuxDesk.count() > 1) {
            LxItem("laptop", tr("Move to Desktop", "Masaüstüne taşı"), more = true, open = sub == "ws") { sub = if (sub == "ws") "" else "ws" }
            if (sub == "ws") LxSub { (0 until LinuxDesk.count()).forEach { i -> LxItem(null, tr("Desktop ${i + 1}", "Masaüstü ${i + 1}"), checked = i == w.ws, enabled = i != w.ws) { onClose(); LinuxDesk.moveTo(w, i) } } }
        }
        if (w.min) LxItem("restore", tr("Restore", "Geri yükle")) { onClose(); w.min = false; DesktopWindows.front(w) }
        else LxItem(null, tr("Minimize", "Küçült"), "Meta+PgDn") { onClose(); DesktopWindows.minimize(w) }
        LxItem(null, tr("Maximize", "Büyüt"), "Meta+PgUp", checked = w.max) { onClose(); w.max = !w.max }
        LxItem("details", tr("More Actions", "Diğer eylemler"), more = true, open = sub == "more") { sub = if (sub == "more") "" else "more" }
        if (sub == "more") LxSub {
            LxItem(null, tr("Keep Above Others", "Diğerlerinin üzerinde tut"), checked = w.above) { onClose(); w.above = !w.above; DesktopWindows.front(w) }
            LxItem(null, tr("Tile Left", "Sola yasla"), "Meta+Left") { onClose(); DesktopWindows.snap(w, -1, area) }
            LxItem(null, tr("Tile Right", "Sağa yasla"), "Meta+Right") { onClose(); DesktopWindows.snap(w, 1, area) }
        }
        LxSep()
        LxItem("close", tr("Close", "Kapat"), "Alt+F4") { onClose(); DesktopWindows.close(w) }
    }
}
