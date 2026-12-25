package com.umutk.pulse

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.outlined.Crop
import com.umutk.pulse.features.themeWallpaper
import com.umutk.pulse.features.builtinWall
import android.content.Context
import android.content.Intent
import com.umutk.pulse.features.ThemeWallPicture
import com.umutk.pulse.features.setThemeWallPos
import com.umutk.pulse.features.themeWallPos
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import android.provider.Settings
import androidx.activity.compose.BackHandler
import com.umutk.pulse.features.DonutChart
import com.umutk.pulse.features.AccessNeededCard
import com.umutk.pulse.features.accessMissing
import com.umutk.pulse.features.ownProcesses
import com.umutk.pulse.features.NoteCount
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import com.umutk.pulse.Icon
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import rikka.shizuku.Shizuku
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------- shared bits

private val iconCache = java.util.concurrent.ConcurrentHashMap<String, androidx.compose.ui.graphics.ImageBitmap>()

/** The app's own launcher icon, loaded off the main thread and cached. The generic icon is only a fallback for packages that cannot be resolved. */
private fun loadAppIcon(ctx: android.content.Context, pkg: String): androidx.compose.ui.graphics.ImageBitmap? = iconCache[pkg] ?: try {
    ctx.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap().also { iconCache[pkg] = it }
} catch (e: Exception) {
    // an app hidden by Game Hub has no icon from the system any more: the copy Game Hub kept is used
    runCatching { android.graphics.BitmapFactory.decodeFile(java.io.File(ctx.noBackupFilesDir, "gamehub/icon_" + pkg.replace('.', '_') + ".png").path)?.asImageBitmap()?.also { iconCache[pkg] = it } }.getOrNull()
}

@Composable
fun AppIcon(name: String, size: androidx.compose.ui.unit.Dp = 28.dp) {
    val ctx = LocalContext.current
    val pkg = name.substringBefore(':')
    val bmp by produceState(iconCache[pkg], pkg) { value = withContext(Dispatchers.IO) { loadAppIcon(ctx, pkg) } }
    val icon = bmp
    if (icon != null) Image(icon, null, Modifier.size(size)) else PIcon("processes", T.sub, size * 0.8f, Modifier.padding(2.dp))
}

// asked for every process each time the list refreshes: loading a label opens the app's resources, so each is asked once
private val labels = java.util.concurrent.ConcurrentHashMap<String, String>()
fun labelOf(ctx: android.content.Context, name: String): String = labels.getOrPut(java.util.Locale.getDefault().toString() + name) { readLabel(ctx, name) }

private fun readLabel(ctx: android.content.Context, name: String): String {
    val pkg = name.substringBefore(':')
    return try { ctx.packageManager.getApplicationInfo(pkg, 0).loadLabel(ctx.packageManager).toString() + name.substringAfter(':', "").let { if (it.isEmpty()) "" else " ($it)" } } catch (e: Exception) { name }
}

/** True where the controls lie on pure black (the video player): buttons and fields get a thin edge on black instead of a grey fill. */
val LocalBlackControls = androidx.compose.runtime.compositionLocalOf { false }

@Composable
fun PButton(text: String, modifier: Modifier = Modifier, danger: Boolean = false, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, compact: Boolean = false, onClick: () -> Unit) {
    val t = T
    if (oem) {
        val inDlg = InOemDialog.current
        val acc = Look.accent.copy(alpha = 1f)
        val fg = if (inDlg) LocalContentColor.current else if (danger) Color(0xFFC42B1C) else if (oneUi) t.text else onAccent(acc)
        val bg = if (inDlg) Color.Transparent else if (oneUi) t.text.copy(alpha = .08f) else if (danger) Color(0xFFC42B1C).copy(alpha = .12f) else acc
        Row(modifier.heightIn(min = 40.dp).background(bg, CircleShape).clickable(onClick = onClick).padding(horizontal = if (compact) 10.dp else 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) { Icon(icon, null, Modifier.size(16.dp), tint = fg); Spacer(Modifier.width(6.dp)) }
            Text(text, color = if (!inDlg && colorOs && danger) Color(0xFFC42B1C) else fg, fontSize = if (compact) 12.sp else 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    } else if (win95Authentic) {
        // 95 push button: 75x23 grey bevel that sinks while held; the outer padding keeps a ~40 dp touch target
        val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        val down by src.collectIsPressedAsState()
        Box(modifier.clickable(src, null, onClick = onClick).padding(vertical = 9.dp), propagateMinConstraints = true) {
            Box(Modifier.defaultMinSize(75.dp, 23.dp).background(Color(0xFFC0C0C0)).bevel(!down).padding(horizontal = 8.dp, vertical = 3.dp).offset(if (down) 1.dp else 0.dp, if (down) 1.dp else 0.dp), contentAlignment = Alignment.Center) {
                Text(text, color = Color.Black, fontSize = 12.sp, maxLines = 1)
            }
        }
    } else if (win7Authentic) {
        // Aero push button: grey gloss, blue glow while held; the outer padding keeps a ~40 dp touch target
        val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        val down by src.collectIsPressedAsState()
        Box(modifier.clickable(src, null, onClick = onClick).padding(vertical = 7.dp), propagateMinConstraints = true) {
            Row(Modifier.defaultMinSize(75.dp, 26.dp).aero7(down).padding(horizontal = 10.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (icon != null) { Icon(icon, null, Modifier.size(16.dp), tint = if (danger) Color(0xFFB00020) else Color.Black); Spacer(Modifier.width(6.dp)) }
                Text(text, color = if (danger) Color(0xFFB00020) else Color.Black, fontSize = 12.sp, maxLines = 1)
            }
        }
    } else if (xpAuthentic) {
        // Luna push button: white to beige, navy edge, orange rim while held; ~40 dp touch target
        val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        val down by src.collectIsPressedAsState()
        Box(modifier.clickable(src, null, onClick = onClick).padding(vertical = 7.dp), propagateMinConstraints = true) {
            Row(Modifier.defaultMinSize(75.dp, 26.dp).luna(down).padding(horizontal = 10.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (icon != null) { Icon(icon, null, Modifier.size(16.dp), tint = if (danger) Color(0xFFB00020) else Color.Black); Spacer(Modifier.width(6.dp)) }
                Text(text, color = if (danger) Color(0xFFB00020) else Color.Black, fontSize = 12.sp, maxLines = 1)
            }
        }
    } else if (t.tabs) {
        // Windows 10 gets a hint of rounding, far less than Material
        val r = if (t.id == "win10") 4.dp else t.radius
        Box(modifier.clip(RoundedCornerShape(r)).background(t.bg).then(if (t.bevel) Modifier.bevel(true) else Modifier.border(1.dp, t.line, RoundedCornerShape(r))).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
            if (icon != null) { Icon(icon, null, Modifier.size(16.dp), tint = if (danger) Color(0xFFB00020) else t.text); Spacer(Modifier.width(6.dp)) }
            Text(text, color = InWinBtnText.current ?: if (danger) Color(0xFFB00020) else t.text, fontSize = 13.sp)
        }
    } else {
        // single outline, no accent fill: the same for every look
        val shape = if (t.material) CircleShape else RoundedCornerShape(if (t.id == "win11") 6.dp else t.radius.coerceAtMost(12.dp))
        // inside a Windows dialog button the colour is the one that reads on that button (white on the accent fill)
        val fg = InWinBtnText.current ?: if (danger) Color(0xFFC42B1C) else t.text
        if (t.material && InMatDialogBtn.current) {
            // a Material 3 dialog action: a text button, no frame (its icon before the word, as the other buttons)
            val c = if (danger) fg else MaterialTheme.colorScheme.primary
            Row(modifier.clip(CircleShape).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (icon != null) { Icon(icon, null, Modifier.size(18.dp), tint = c); Spacer(Modifier.width(6.dp)) }
                Text(text, color = c, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
            return
        }
        if (t.material) {
            // a tonal button: a soft fill instead of a heavy outline; on a black screen (LocalBlackControls) a thin edge on black, no grey fill
            val black = LocalBlackControls.current
            // Material: the filled tonal button of Material 3, in the secondary container of the palette
            val m3 = t.id == "material" && !black && !danger && InWinBtnText.current == null
            val fg = if (m3) MaterialTheme.colorScheme.onSecondaryContainer else fg
            Row(modifier.clip(CircleShape).then(if (black) Modifier.border(1.dp, fg.copy(alpha = .28f), CircleShape) else if (m3) Modifier.background(MaterialTheme.colorScheme.secondaryContainer) else Modifier.background(fg.copy(alpha = if (danger) .12f else .09f)))
                .clickable(onClick = onClick).padding(horizontal = if (compact) 10.dp else 24.dp, vertical = if (compact) 6.dp else 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                // the icon was given but never drawn here
                if (icon != null) { Icon(icon, null, Modifier.size(if (compact) 16.dp else 18.dp), tint = fg); Spacer(Modifier.width(8.dp)) }
                Text(text, color = fg, fontSize = if (compact) 12.sp else 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
            return
        }
        Box(modifier.border(1.dp, if (danger) fg else if (t.id == "amoled") Color.White else t.line, shape).clickable(onClick = onClick).padding(horizontal = if (compact) 8.dp else if (t.material) 24.dp else 14.dp, vertical = if (t.material) 10.dp else 6.dp), contentAlignment = Alignment.Center) {
            Text(text, color = fg, fontSize = if (compact) 12.sp else if (t.material) 14.sp else 13.sp, fontWeight = if (t.material) FontWeight.Medium else null, maxLines = 1)
        }
    }
}

@Composable
private fun Header(text: String, trailing: String = "", onBack: (() -> Unit)? = null) {
    if (colorOs) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) Box(Modifier.size(40.dp).clickable { onBack() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
            Box(Modifier.weight(1f)) { OemTitle(text) }
            if (trailing.isNotEmpty()) Text(trailing, color = T.sub, fontSize = 12.sp)
        }
        return
    }
    if (oneUi) { OemTitle(text) { if (trailing.isNotEmpty()) Text(trailing, color = T.sub, fontSize = 12.sp) }; return }
    Row(Modifier.fillMaxWidth().padding(bottom = 2.dp), verticalAlignment = Alignment.Bottom) {
        if (onBack != null) Box(Modifier.size(40.dp).clickable { onBack() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 20.dp) }
        // 95 had no big page titles: plain small system text
        if (win95Authentic) Text(text, color = Color.Black, fontSize = 13.sp, fontFamily = FontFamily.SansSerif, modifier = Modifier.weight(1f))
        // Win7: the Aero "main instruction" heading, dark blue and light
        else if (win7Authentic) Text(text, color = Color(0xFF003399), fontSize = 17.sp, modifier = Modifier.weight(1f))
        else Text(text, color = T.text, fontSize = 22.sp, fontWeight = if (T.material) FontWeight.Normal else FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (trailing.isNotEmpty()) Text(trailing, color = T.sub, fontSize = 12.sp)
    }
}

// ---------------------------------------------------------------- app history

@Composable
fun HistoryPage() {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(Extra.usageGranted(ctx)) }
    var rows by remember { mutableStateOf<List<UsageRow>>(emptyList()) }
    var unlocks by remember { mutableStateOf(0) }
    var notes by remember { mutableStateOf(0) }
    var notesOn by remember { mutableStateOf(NoteCount.enabled(ctx)) }
    var pie by remember { mutableStateOf(false) }
    var screenOnly by remember { mutableStateOf(false) }
    // the range shown: today, the last 7 days, the last 30 days
    var range by remember { mutableStateOf(1) }
    var limitFor by remember { mutableStateOf<Pair<String, String>?>(null) }
    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val ob = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) { granted = Extra.usageGranted(ctx); notesOn = NoteCount.enabled(ctx) }
        }
        lifecycle.addObserver(ob); onDispose { lifecycle.removeObserver(ob) }
    }
    LaunchedEffect(granted, screenOnly, range) {
        while (granted) {
            rows = withContext(Dispatchers.IO) { if (screenOnly) Extra.usageScreenOn(ctx, range) else Extra.usageToday(ctx, range) }
            unlocks = withContext(Dispatchers.IO) { Extra.unlocksToday(ctx) }
            delay(10000)
        }
    }
    LaunchedVisible(Unit) { while (true) { notes = NoteCount.today(ctx); delay(5000) } }
    val total = rows.sumOf { it.ms }
    limitFor?.let { (pk, lb) -> com.umutk.pulse.applock.AppLimitDialog(pk, lb) { limitFor = null } }
    Column(Modifier.fillMaxSize().padding(horizontal = pageGutter)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Header("App history", when (range) { 1 -> tr("today", "bugün"); 7 -> tr("7 days", "7 gün"); else -> tr("30 days", "30 gün") }) }
            // icons instead of the words: the phone (total) and the lit screen (screen on)
            Box(Modifier.size(40.dp).clickable { screenOnly = false }, contentAlignment = Alignment.Center) { PIcon("apps", if (!screenOnly) Look.accent else T.sub, 22.dp) }
            Box(Modifier.size(40.dp).clickable { screenOnly = true }, contentAlignment = Alignment.Center) { PIcon("phone", if (screenOnly) Look.accent else T.sub, 22.dp) }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PChip(range == 1, tr("Today", "Bugün")) { range = 1 }
            PChip(range == 7, tr("Week", "Hafta")) { range = 7 }
            PChip(range == 30, tr("Month", "Ay")) { range = 30 }
            Spacer(Modifier.weight(1f))
            // the report as a spreadsheet file (app, package, category by the app's own declaration, minutes) in Download/Pulse
            var note by remember { mutableStateOf("") }
            val scope = rememberCoroutineScope()
            Box(Modifier.size(36.dp).clickable {
                scope.launch {
                    note = runCatching { withContext(Dispatchers.IO) { exportUsage(ctx, rows, range) } }.getOrElse { tr("Could not save", "Kaydedilemedi") }
                    android.widget.Toast.makeText(ctx, note, android.widget.Toast.LENGTH_LONG).show()
                }
            }, contentAlignment = Alignment.Center) { PIcon("download", T.text, 20.dp) }
        }
        PCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                HistoryStat("Screen time", if (granted) hms(total) else "-")
                HistoryStat("Unlocks", if (granted) "$unlocks" else "-")
                HistoryStat("Notifications", if (notesOn) "$notes" else "Off")
            }
            if (!notesOn) PButton("Allow notification count") {
                com.umutk.pulse.ListenerAccess.open(ctx)
            }
        }
        if (!granted) {
            PCard {
                Text("Showing how long each app was open needs the \"usage access\" permission.", color = T.text, fontSize = 14.sp)
                PButton("Allow") { ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
        } else if (rows.isEmpty()) Center("Nothing recorded today")
        else {
            // the ring and the list together: one scroll, the ring on top, the apps with their bars under it
            val slices = rows.take(12).map { it.label to it.ms } + (rows.drop(12).sumOf { it.ms }.takeIf { it > 0 }?.let { listOf(tr("Others", "Diğer") to it) }.orEmpty())
            val top = rows.firstOrNull()?.ms?.coerceAtLeast(1) ?: 1
            LazyColumn(Modifier.weight(1f)) {
                item { Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { DonutChart(slices, Modifier.fillMaxWidth(), centerText = hms(total)) } }
                items(rows.take(80), key = { it.pkg }) { r ->
                    // a tap sets a daily time limit for the app
                    Column(Modifier.clickable { limitFor = r.pkg to r.label }.padding(vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(r.pkg, 26.dp); Spacer(Modifier.width(8.dp))
                            Text(r.label, Modifier.weight(1f), color = T.text, fontSize = 14.sp, maxLines = 1)
                            if (com.umutk.pulse.applock.AppLimits.minutes(ctx, r.pkg) > 0) { PIcon("timer", Look.accent, 16.dp); Spacer(Modifier.width(6.dp)) }
                            Text(hms(r.ms), color = T.sub, fontSize = 13.sp)
                        }
                        BarMeter(r.ms.toFloat() / top, Look.accent, Modifier.padding(start = 34.dp, top = 4.dp), h = 4.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = T.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = T.sub, fontSize = 11.sp)
    }
}

// ---------------------------------------------------------------- startup apps

@Composable
fun StartupPage() {
    val ctx = LocalContext.current
    val s by Sampler.snap.collectAsState()
    var list by remember { mutableStateOf<List<Boot>>(emptyList()) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { list = withContext(Dispatchers.IO) { Startup.list(ctx) } }
    Column(Modifier.fillMaxSize().padding(horizontal = pageGutter)) {
        Header("Startup apps", "${list.count { it.enabled }} enabled / ${list.size}")
        if (accessMissing()) AccessNeededCard(tr("Startup apps", "Başlangıç uygulamaları"), tr("The list is complete. Switching apps on and off needs root or Shizuku.", "Liste eksiksiz. Uygulamaları açıp kapatmak için root veya Shizuku gerekir."), Modifier.padding(bottom = 6.dp))
        else Text(tr("Apps that start themselves when the phone boots. Switch one off and it stays quiet at boot.", "Telefon açılırken kendiliğinden başlayan uygulamalar. Birini kapatırsan açılışta sessiz kalır."), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
        LazyColumn(Modifier.fillMaxSize()) {
            items(list.distinctBy { it.pkg + it.receiver }, key = { it.pkg + it.receiver }) { b ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(b.pkg, 30.dp); Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(b.label, color = T.text, fontSize = 14.sp, maxLines = 1)
                        Text(if (b.enabled) "Enabled" else "Disabled", color = if (b.enabled) Look.accent else T.sub, fontSize = 11.sp)
                    }
                    PSwitch(b.enabled, { on -> if (!accessMissing()) scope.launch { withContext(Dispatchers.IO) { Startup.set(b, on) }; list = withContext(Dispatchers.IO) { Startup.list(ctx) } } }, enabled = !accessMissing())
                }
            }
        }
    }
}

// ---------------------------------------------------------------- details (flat table) and device

@Composable
fun DetailsPage() {
    val ctx = LocalContext.current
    var list by remember { mutableStateOf<List<Proc>>(emptyList()) }
    var sort by remember { mutableStateOf("pid") }
    var q by remember { mutableStateOf("") }
    val hs = rememberScrollState()
    LaunchedVisible(Unit) { while (true) { list = withContext(Dispatchers.IO) { Sampler.processes().ifEmpty { ownProcesses(ctx) } }; delay(3000) } }
    val f = list.filter { q.isBlank() || it.name.contains(q, true) || it.user.contains(q, true) || it.pid.toString() == q }
    val shown = when (sort) { "cpu" -> f.sortedByDescending { it.cpu }; "mem" -> f.sortedByDescending { it.rssMb }; "name" -> f.sortedBy { it.name.lowercase() }; "user" -> f.sortedBy { it.user }; "vsz" -> f.sortedByDescending { it.vszMb }; else -> f.sortedBy { it.pid } }
    val mono = FontFamily.Monospace
    val cols = listOf(Triple("PID", "pid", 60.dp), Triple("Status", "", 78.dp), Triple("User", "user", 92.dp), Triple("CPU", "cpu", 52.dp), Triple("Memory", "mem", 76.dp), Triple("Virtual", "vsz", 84.dp), Triple("Priority", "", 66.dp), Triple("Parent", "", 66.dp))
    Column(Modifier.fillMaxSize().padding(horizontal = pageGutter)) {
        Header("Details", "${list.size} processes · ${list.count { it.state == "R" }} running")
        PField(q, { q = it }, "Filter by name, PID or user", Modifier.fillMaxWidth().padding(bottom = 6.dp))
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Text("Name", Modifier.width(150.dp).clickable { sort = "name" }, color = if (sort == "name") Look.accent else T.sub, fontSize = 12.sp)
            Row(Modifier.weight(1f).horizontalScroll(hs)) { cols.forEach { (t, k, w) -> Text(t, Modifier.width(w).clickable { if (k.isNotEmpty()) sort = k }, color = if (sort == k) Look.accent else T.sub, fontSize = 12.sp) } }
        }
        AccessNeededCard(tr("Details", "Ayrıntılar"), tr("Showing this app's own processes only.", "Yalnızca bu uygulamanın kendi işlemleri gösteriliyor."), Modifier.padding(bottom = 6.dp))
        if (list.isEmpty()) Center(tr("No processes could be read", "İşlemler okunamadı"))
        else LazyColumn(Modifier.fillMaxSize()) {
            itemsIndexed(shown.take(400), key = { i, p -> if (p.pid > 0) p.pid else -(i + 1) }) { _, p ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Text(p.name, Modifier.width(150.dp), color = T.text, fontSize = 12.sp, maxLines = 1, fontFamily = mono)
                    Row(Modifier.weight(1f).horizontalScroll(hs)) {
                        listOf("${p.pid}" to 60.dp, (if (p.state == "R") "Running" else if (p.state == "Z") "Zombie" else if (p.state == "T") "Stopped" else "Sleeping") to 78.dp, p.user to 92.dp, "%.0f".format(p.cpu) to 52.dp,
                            "${p.rssMb} MB" to 76.dp, "${p.vszMb} MB" to 84.dp, "${p.nice}" to 66.dp, "${p.ppid}" to 66.dp).forEach { (t, w) -> Text(t, Modifier.width(w), color = T.sub, fontSize = 12.sp, fontFamily = mono, maxLines = 1) }
                    }
                }
            }
        }
    }
}

@Composable
fun DevicePage() {
    val ctx = LocalContext.current
    var secs by remember { mutableStateOf<List<Section>>(emptyList()) }
    LaunchedVisible(Unit) { while (true) { secs = withContext(Dispatchers.IO) { Device.sections(ctx) }; delay(3000) } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = pageGutter), verticalArrangement = Arrangement.spacedBy(if (T.material) 12.dp else 10.dp)) {
        // a copy of all of it (and of each card) for a bug report
        val cpu = remember { Extra.cpuRows() }
        fun txt(l: List<Section>) = l.joinToString("\n\n") { sc -> "== " + sc.title + "\n" + sc.rows.joinToString("\n") { (k, v) -> "$k: $v" } }
        fun copy(t: String) { (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("Pulse", t)); android.widget.Toast.makeText(ctx, tr("Copied", "Kopyalandı"), android.widget.Toast.LENGTH_SHORT).show() }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Header("Device") }
            Box(Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).clickable { copy(txt(secs + Section("CPU", cpu))) }, contentAlignment = Alignment.Center) { PIcon("copy", T.text, 20.dp) }
        }
        @Composable fun Title(t: String, rows: List<Pair<String, String>>) = Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t, color = Look.accent, fontSize = if (T.material) 16.sp else 15.sp, fontWeight = if (T.material) FontWeight.Medium else FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Box(Modifier.size(32.dp).clip(androidx.compose.foundation.shape.CircleShape).clickable { copy(txt(listOf(Section(t, rows)))) }, contentAlignment = Alignment.Center) { PIcon("copy", T.sub, 16.dp) }
        }
        secs.forEach { sc -> PCard { Title(sc.title, sc.rows); InfoRows(sc.rows) } }
        PCard { Title("CPU", cpu); InfoRows(cpu) }
        Spacer(Modifier.height(12.dp))
    }
}

// ---------------------------------------------------------------- services

@Composable
fun ServicesPage() {
    val ctx = LocalContext.current
    val s by Sampler.snap.collectAsState()
    var running by remember { mutableStateOf<List<Svc>>(emptyList()) }
    var declared by remember { mutableStateOf<List<Svc>>(emptyList()) }
    val can = !accessMissing()
    // All declared opens first; Running and Disabled are one tap away.
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    val tab = picked ?: "all"
    var q by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    LaunchedVisible(can) { while (true) { running = withContext(Dispatchers.IO) { Extra.services(ctx) }; delay(6000) } }
    LaunchedEffect(Unit) { declared = withContext(Dispatchers.IO) { Extra.declaredServices(ctx) } }
    val runKeys = remember(running) { running.map { it.pkg + "/" + it.cls }.toSet() }
    val base = if (tab == "run") running else if (tab == "off") declared.filter { !it.enabled } else declared
    val list = base.filter { q.isBlank() || it.label.contains(q, true) || it.cls.contains(q, true) || it.pkg.contains(q, true) }
    Column(Modifier.fillMaxSize().padding(horizontal = pageGutter)) {
        Header("Services")
        // the three counts share one line; the type shrinks until they fit the screen
        var countSize by remember { mutableStateOf(12f) }
        Text("${running.size} running  ·  ${declared.size} declared  ·  ${declared.count { !it.enabled }} disabled", color = T.sub, fontSize = countSize.sp, maxLines = 1, softWrap = false,
            onTextLayout = { if (it.didOverflowWidth && countSize > 8f) countSize -= .5f }, modifier = Modifier.padding(bottom = 6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PChip(tab == "run", "Running") { picked = "run" }; PChip(tab == "all", "All declared") { picked = "all" }; PChip(tab == "off", "Disabled") { picked = "off" }
        }
        PField(q, { q = it }, "Search services", Modifier.fillMaxWidth().padding(vertical = 6.dp))
        if (tab == "run" && !can) AccessNeededCard(tr("Running services", "Çalışan hizmetler"), tr("Showing this app's own running services only. Other apps' services need root or Shizuku. The other two tabs show everything.", "Yalnızca bu uygulamanın çalışan hizmetleri gösteriliyor. Diğer uygulamaların hizmetleri için root veya Shizuku gerekir. Diğer iki sekme her şeyi gösterir."), Modifier.padding(bottom = 6.dp))
        if (list.isEmpty()) Center(tr("Nothing here yet", "Burada henüz bir şey yok"))
        else LazyColumn(Modifier.fillMaxSize()) {
            // the same service can be listed more than once (one per process): one row each, or the list crashes on a repeated key
            items(list.distinctBy { it.pkg + "/" + it.cls }.take(400), key = { it.pkg + "/" + it.cls }) { v ->
                val live = (v.pkg + "/" + v.cls) in runKeys || (v.cls.startsWith(".") && (v.pkg + "/" + v.pkg + v.cls) in runKeys) || tab == "run"
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(v.pkg, 28.dp); Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(v.label, color = T.text, fontSize = 14.sp, maxLines = 1)
                        Text(v.cls.substringAfterLast('.') + if (live) " · running" else if (!v.enabled) " · disabled" else "", color = if (live) Look.accent else T.sub, fontSize = 11.sp, maxLines = 1)
                    }
                    if (tab == "run") PButton("Stop") { scope.launch { withContext(Dispatchers.IO) { Extra.stopService(v) }; running = withContext(Dispatchers.IO) { Extra.services(ctx) } } }
                    else PSwitch(v.enabled, { on -> if (can) scope.launch { withContext(Dispatchers.IO) { Extra.setServiceEnabled(v, on) }; declared = withContext(Dispatchers.IO) { Extra.declaredServices(ctx) } } }, enabled = can)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- settings: icon categories

private class Cat(val id: String, val icon: String, val title: String, val sub: String)

@Composable
fun SettingsPage() {
    val ctx = LocalContext.current
    var cat by rememberSaveable { mutableStateOf<String?>(null) }
    InnerBackStep(cat != null) { cat = null }
    val cats = listOf(
        Cat("look", "palette", "Appearance", "Theme: ${T.name}"),
        Cat("general", "table", "General", "Start page, pages shown, units, text size"),
        Cat("functions", "settings", tr("Functions", "İşlevler"), tr("Notification history, refresh rate, report, permissions", "Bildirim geçmişi, yenileme hızı, rapor, izinler")),
        Cat("monitor", "performance", "Monitor and alerts", if (Opt.ovOn || Opt.notifOn) "On" else "Floating numbers, notification, temperature / battery / memory alerts"),
        Cat("about", "info", "About", "Version, privacy, licences"),
    )
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = pageGutter), verticalArrangement = Arrangement.spacedBy(if (T.material) 12.dp else 8.dp)) {
        Header(if (cat == null) "Settings" else cats.first { it.id == cat }.title)
        when (cat) {
            null -> {
                // search over the settings categories
                var q by remember { mutableStateOf("") }
                PField(q, { q = it }, tr("Search settings", "Ayarlarda ara"), Modifier.fillMaxWidth().padding(vertical = 6.dp))
                // the categories as a plain list: the icon, the name and what is inside (the way Poweramp's settings list its groups)
                // a search finds the settings rows too (by their text), each one opens its category
                if (q.isNotBlank()) {
                    val rows = SETTINGS_ROWS.filter { (_, en, tu) -> en.contains(q, true) || tu.contains(q, true) }
                    rows.forEach { (catId, en, tu) ->
                        val catName = cats.firstOrNull { it.id == catId }?.title.orEmpty()
                        Row(Modifier.fillMaxWidth().clickable { cat = catId }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Text(tr(en, tu), color = T.text, fontSize = 15.sp); Text(catName, color = T.sub, fontSize = 12.sp) }
                            Text("›", color = T.sub, fontSize = 22.sp)
                        }
                    }
                }
                cats.filter { q.isBlank() || it.title.contains(q, true) || it.sub.contains(q, true) }.forEach { c ->
                    // the ad credit and Premium sit between Monitor and About (play build only)
                    if (c.id == "about") AdPassCard()
                    Row(Modifier.fillMaxWidth().clickable { cat = c.id }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { PIcon(c.icon, T.text, 26.dp) }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) { Text(c.title, color = T.text, fontSize = 16.sp, fontWeight = if (T.material) FontWeight.Medium else null); Text(c.sub, color = T.sub, fontSize = 12.sp) }
                        Text("›", color = T.sub, fontSize = 22.sp)
                    }
                }
            }
            "look" -> {
                if (T.material) MaterialSection(ctx) else {
                com.umutk.pulse.extras.ui.FlatSection(tr("Mode", "Mod")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (id, n) ->
                        PChip(Look.mode == id, n) { Cfg.setMode(ctx, id) }
                    }
                }
                if (T.tabs && T.id != "win10") Text("The 7 / XP / 95 themes stay light, as they were in their day; dark mode works in Windows 11, 10 and Material.", color = T.sub, fontSize = 11.sp)
                }
                if (T.id == "win11") {
                    com.umutk.pulse.extras.ui.FlatSection(tr("Window material", "Pencere malzemesi")) {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val onLauncher = com.umutk.pulse.features.Backdrop.mode == "launcher"
                            // the phone's own wallpaper (the launcher's desktop picture only when it cannot be read), made small (soft) once:
                            // every card shows its material over it
                            val wall by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, com.umutk.pulse.features.Backdrop.image) {
                                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching {
                                    val b = com.umutk.pulse.features.Backdrop.phoneWallpaper(ctx) ?: run {
                                        com.umutk.pulse.extras.launcher.LauncherPrefs.load(ctx)
                                        com.umutk.pulse.extras.launcher.launcherWallpaperBitmap(ctx, "win11", false)?.asAndroidBitmap()
                                    } ?: return@runCatching null
                                    android.graphics.Bitmap.createScaledBitmap(b, 48, (48f * b.height / b.width).toInt().coerceAtLeast(1), true).asImageBitmap()
                                }.getOrNull() }
                            }
                            val darkGlass = onLauncher && com.umutk.pulse.features.Backdrop.launcherDark
                            Effects.list.forEach { (id, n) -> MaterialPreview(id, n, Look.effect == id && !onLauncher, wall) {
                                Cfg.setEffect(ctx, id)
                                if (onLauncher) Thread { com.umutk.pulse.features.Backdrop.set(ctx.applicationContext, if (Opt.frosted) "phone" else "off") }.start()
                            } }
                            // the launcher tiles are gone: their preview was broken; "Launcher blur" below sets the same glass
                        }
                        if (Look.effect == "blur") {
                            Text(tr("Blur amount", "Bulanıklık"), color = T.sub, fontSize = 12.sp)
                            PSlider(Look.blurDp / 30f, { Look.blurDp = it * 30f }, 0f..1f) { Cfg.setBlur(ctx) }
                            Text(tr("Tint (darkness)", "Koyuluk"), color = T.sub, fontSize = 12.sp)
                            PSlider(Look.blurTint, { Look.blurTint = it }, 0f..1f) { Cfg.setBlur(ctx) }
                        }
                        // frosted glass: the dialogs blur the screen, the app shows the phone wallpaper blurred behind the material
                        PSwitchRowW11(tr("Frosted glass", "Buzlu cam"), Opt.frosted) { on ->
                            Opt.frosted = on; Opt.save(ctx)
                            if (on) {
                                if (Look.effect == "none") Cfg.setEffect(ctx, "frosted")
                                if (com.umutk.pulse.features.Backdrop.mode == "off") Thread { com.umutk.pulse.features.Backdrop.set(ctx.applicationContext, "phone") }.start()
                            }
                        }
                        PSwitchRowW11(tr("Follow the wallpaper", "Duvar kağıdına uy"), com.umutk.pulse.features.Backdrop.mode == "phone") { on ->
                            val app = ctx.applicationContext
                            Thread {
                                com.umutk.pulse.features.Backdrop.set(app, if (on) "phone" else "off")
                                // Android 11 and later give the wallpaper picture only to apps with all-files access: its page opens once, and the
                                // picture is read again when Pulse comes back (below)
                                if (on && com.umutk.pulse.features.Backdrop.needsAccess && android.os.Build.VERSION.SDK_INT >= 30 && !android.os.Environment.isExternalStorageManager())
                                    runCatching { app.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, android.net.Uri.parse("package:${app.packageName}")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }.start()
                        }
                        // back from the access page (or the wallpaper changed): the phone wallpaper is read again
                        val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                        androidx.compose.runtime.DisposableEffect(owner) {
                            val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
                                val m = com.umutk.pulse.features.Backdrop.mode
                                if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME && (m == "phone" || m == "launcher") && com.umutk.pulse.features.Backdrop.needsAccess)
                                    Thread { com.umutk.pulse.features.Backdrop.set(ctx.applicationContext, m) }.start()
                            }
                            owner.lifecycle.addObserver(obs); onDispose { owner.lifecycle.removeObserver(obs) }
                        }
                        // the blur of the picture behind the app: every material with a picture (the launcher's glass too), not only frosted glass
                        if (Opt.frosted || com.umutk.pulse.features.Backdrop.mode != "off") {
                            // the launcher's blur on any picture, a custom one too: a real blur like the launcher's windows, starting at the launcher's amount
                            if (com.umutk.pulse.features.Backdrop.mode != "launcher" && android.os.Build.VERSION.SDK_INT >= 31)
                                PSwitchRowW11(tr("Launcher blur", "Başlatıcı bulanıklığı"), com.umutk.pulse.features.Backdrop.launcherBlur) { on -> com.umutk.pulse.features.Backdrop.setLauncherBlur(ctx.applicationContext, on) }
                            Text("${tr("Blur", "Bulanıklık")} ${com.umutk.pulse.features.Backdrop.blur.toInt()}", color = T.sub, fontSize = 12.sp)
                            PSlider(com.umutk.pulse.features.Backdrop.blur / com.umutk.pulse.features.Backdrop.MAX_BLUR, { com.umutk.pulse.features.Backdrop.blur = it * com.umutk.pulse.features.Backdrop.MAX_BLUR }, 0f..1f) {
                                Thread { com.umutk.pulse.features.Backdrop.saveBlur(ctx.applicationContext) }.start()
                            }
                        }
                        Text("${tr("See-through", "Şeffaflık")} ${Opt.glass}%", color = T.sub, fontSize = 12.sp)
                        PSlider(Opt.glass / 70f, { Opt.glass = (it * 70f).toInt() }, 0f..1f) { Opt.save(ctx) }
                    }
                    // every icon group shows its styles at once: one tap picks a style
                    com.umutk.pulse.extras.ui.PeekSection(tr("Icons (Windows 11)", "İkonlar (Windows 11)")) {
                        IconCat.entries.forEach { cat ->
                            val cur = IconStyle.of(cat)
                            Text(tr(cat.en, cat.trName), color = T.text, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconStyle.choices(cat).forEach { (id, _, _) -> IconStyleTile(cat, id, cur == id) { Cfg.setIconStyle(ctx, cat, id) } }
                            }
                        }
                    }
                }
                }
                com.umutk.pulse.extras.ui.FlatSection(tr("Theme", "Tema")) {
                // theme locks: a look other than the one in use is locked until one ad opens them all for 2 minutes
                val themeGate = com.umutk.pulse.ads.rememberAdGate(tr("Unlock themes", "Temaları aç"), tr("Watch a short ad to pick any theme for 2 minutes.", "2 dakika boyunca istediğin temayı seçmek için kısa bir reklam izle."), key = com.umutk.pulse.ads.ThemeLock.KEY, minutes = com.umutk.pulse.ads.ThemeLock.MINUTES, pass = false)
                // the lock state is read again every few seconds, so the padlocks close when the 2 minutes run out
                val lockTick by produceStateVisible("") { while (true) { value = Themes.joinToString("") { if (com.umutk.pulse.ads.ThemeLock.isLocked(ctx, it.id)) "1" else "0" }; kotlinx.coroutines.delay(5000) } }
                @Composable fun ThemeRow(pair: List<PTheme>, center: Boolean = false) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, if (center) Alignment.CenterHorizontally else Alignment.Start)) {
                        pair.forEach { th ->
                            val locked = remember(th.id, lockTick) { com.umutk.pulse.ads.ThemeLock.isLocked(ctx, th.id) }
                            Column((if (center) Modifier.fillMaxWidth(.5f) else Modifier.weight(1f)).semantics { contentDescription = th.name }.clickable { if (locked) themeGate { Cfg.setTheme(ctx, th.id) } else Cfg.setTheme(ctx, th.id) }.then(if (th.id == Look.theme.id) Modifier.border(2.dp, Look.accent, RoundedCornerShape(10.dp)) else Modifier.border(1.dp, T.line, RoundedCornerShape(10.dp))).padding(8.dp)) {
                                Box(Modifier.fillMaxWidth()) {
                                    Box(Modifier.fillMaxWidth().alpha(if (locked) .45f else 1f)) { ThemePreview(th) }
                                    if (locked) PIcon("lock", T.text, 26.dp, Modifier.align(Alignment.Center))
                                }
                                Text(th.name, color = T.text, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
                fun byId(vararg ids: String) = ids.map { id -> Themes.first { it.id == id } }
                val folded = listOf("aurora", "sakura", "ocean", "ember", "frost")
                // Material You and AMOLED are plain appearance choices; the Windows looks have their own group, 95 centred on top
                ThemeRow(byId("material", "amoled"))
                Text("Windows", color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                ThemeRow(byId("win11", "win10")); ThemeRow(byId("win7", "xp"))
                ThemeRow(byId("win95"), center = true)
                Row(Modifier.fillMaxWidth().clickable { ThemeFold.open = !ThemeFold.open }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Other colors", "Diğer renkler"), color = T.sub, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    PIcon("chevron", T.sub, 20.dp, Modifier.graphicsLayer { rotationZ = if (ThemeFold.open) 180f else 0f })
                }
                if (ThemeFold.open) Themes.filter { it.id in folded + listOf("oneui") }.chunked(2).forEach { ThemeRow(it) }
                // the picture's position, only where the look really draws a picture: Windows 11 (the app background) and authentic Windows 7 / XP
                val bd = com.umutk.pulse.features.Backdrop
                var editWall by remember { mutableStateOf(false) }
                val wallLook = (T.id == "win7" || T.id == "xp") && Opt.authentic
                if ((T.id == "win11" && bd.image != null) || wallLook) PButton(tr("Edit picture", "Resmi düzenle"), icon = androidx.compose.material.icons.Icons.Outlined.Crop) { editWall = true }
                if (editWall) { if (wallLook) com.umutk.pulse.features.ThemeWallEditor(T.id) { editWall = false } else com.umutk.pulse.features.BackdropEditor { editWall = false } }
                // one picker for the selected look only, not under every card
                ThemeWallpaperRow(T.id)
                }
                if (T.material || !T.tabs || T.id == "win10" || T.id == "win11") {
                    com.umutk.pulse.extras.ui.FlatSection(tr("Accent colour", "Vurgu rengi")) {
                    // one accent row for every look; the first circle is automatic (the wallpaper's colour with Material You, else the look's own),
                    // and a picked swatch wins over it, Material You on or off
                    val lockedByYou = false
                    val autoAcc = if (T.id == "material") materialYou(T, T.dark)?.primary ?: (if (T.dark) MaterialDefaultAccent else Color(0xFF111111)) else Themes.firstOrNull { it.id == T.id }?.accent ?: T.accent
                    Row(Modifier.alpha(if (lockedByYou) .38f else 1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(34.dp).background(autoAcc, androidx.compose.foundation.shape.CircleShape).then(if ((if (T.material) Look.matIdx else Look.winIdx) == -1) Modifier.border(3.dp, T.text, androidx.compose.foundation.shape.CircleShape) else Modifier).clickable(enabled = !lockedByYou) { Cfg.setAccent(ctx, -1) })
                        accentsFor(T.material).forEachIndexed { i, c ->
                            Box(Modifier.size(34.dp).background(c, androidx.compose.foundation.shape.CircleShape).then(if ((if (T.material) Look.matIdx else Look.winIdx) == i) Modifier.border(3.dp, T.text, androidx.compose.foundation.shape.CircleShape) else Modifier).clickable(enabled = !lockedByYou) { Cfg.setAccent(ctx, if (T.material) i else 100 + i) })
                        }
                    }
                    }
                }
                // Material / AMOLED see-through: the picture behind the app is chosen here, with big previews
                if ((T.id == "material" || T.id == "amoled") && Look.seeThrough) com.umutk.pulse.extras.ui.FlatSection(tr("Picture behind app", "Uygulama arkası resim")) { BackdropSettings() }
                // the picture behind the Windows 11 windows: phone wallpaper, the bundled A-D packs, or your own
                if (T.id == "win11") com.umutk.pulse.extras.ui.FlatSection(tr("Picture behind windows", "Pencere arkası resim")) { BackdropSettings() }
            }
            "general" -> GeneralSettings()
            "functions" -> FunctionsSettings()
            "monitor" -> MonitorSettings()
            else -> AboutPage()
        }
        Spacer(Modifier.height(12.dp))
    }
}

/** Settings > Appearance for the Material looks: Material You, mode or AMOLED black, accent and corner size. */
@Composable
private fun MaterialSection(ctx: android.content.Context) {
    val canDynamic = android.os.Build.VERSION.SDK_INT >= 31
    val dynamicOn = T.id == "material" && Look.dynamic && canDynamic
    if (T.id == "material") Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Material You", color = T.text, fontSize = 15.sp)
            Text(if (canDynamic) "Colours from your wallpaper" else "Needs Android 12 or newer", color = T.sub, fontSize = 12.sp)
        }
        PSwitch(Look.dynamic && canDynamic, { Cfg.setDynamic(ctx, it) }, enabled = canDynamic)
    }
    // the wallpaper behind the app (Material and AMOLED)
    if (T.id == "material" || T.id == "amoled") Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(tr("See-through background", "Şeffaf arka plan"), color = T.text, fontSize = 15.sp)
            Text(tr("Wallpaper behind the app", "Arkada duvar kâğıdı"), color = T.sub, fontSize = 12.sp)
        }
        PSwitch(Look.seeThrough, { Cfg.setSeeThrough(ctx, it) })
    }
    com.umutk.pulse.extras.ui.SettingsSection(tr("Mode", "Mod")) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (id, n) ->
            val mid = if (T.id == "oneui" || T.id == "coloros") T.id else "material"
            PChip(T.id == mid && Look.mode == id, n) { Cfg.setTheme(ctx, mid); Cfg.setMode(ctx, id) }
        }
    }
    }
    com.umutk.pulse.extras.ui.SettingsSection(tr("Corner size", "Köşe boyutu")) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("small" to "Small", "medium" to "Medium", "large" to "Large").forEach { (id, n) -> PChip(Look.corner == id, n) { Cfg.setCorner(ctx, id) } }
    }
    }
}

/** Tiny picture of what a theme looks like: its window, nav, card edge and graph style. */
@Composable
fun ThemePreview(thRaw: PTheme) {
    // the Material looks are shown with the colours they really get: the wallpaper's Material You scheme, the chosen accent and corners
    val eff = if (thRaw.material) effective(thRaw) else thRaw
    // preview only: AMOLED is all white on black; dark Material gets a visible purple-navy tone instead of near black
    val th = if (thRaw.id == "amoled") amoledWindow()
        else if (thRaw.id == "material" && eff.dark) PTheme("material", eff.name, true, androidx.compose.ui.graphics.Color(0xFF2A2640), androidx.compose.ui.graphics.Color(0xFF3B3658), eff.text, eff.sub, eff.accent, androidx.compose.ui.graphics.Color(0xFF4F4A70), eff.radius, material = true, glassA = eff.glassA)
        else eff
    if (th.id == "coloros") { ColorOsPreview(th); return }
    val winBg = th.wall ?: androidx.compose.ui.graphics.SolidColor(th.bg)
    val cardShape = RoundedCornerShape(th.radius.coerceAtMost(8.dp))
    if (th.id == "oneui") { Box(Modifier.fillMaxWidth().aspectRatio(1.3f).background(winBg)) { OneUiPreview(th) }; return }
    // AMOLED is black on a black dialog: a visible grey edge so its preview does not vanish
    Box(Modifier.fillMaxWidth().aspectRatio(1.3f).background(winBg).border(1.dp, if (thRaw.id == "amoled") Color(0xFF5A5A5A) else th.line)) {
        // the look's own wallpaper behind the little window, so the choice is seen before picking anything
        // a small preview decoded in the background at the card's size (the full picture is read only for the look in use)
        com.umutk.pulse.features.ThemeWallThumb(thRaw.id, Modifier.fillMaxSize())
        Column {
            if (th.id == "oneui") Spacer(Modifier.height(14.dp))
            if (th.title != null) Box(Modifier.fillMaxWidth().height(12.dp).background(th.title)) else if (th.tabs) Box(Modifier.fillMaxWidth().height(10.dp).background(th.bg).border(1.dp, th.line))
            Row(Modifier.fillMaxSize().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Column(Modifier.width(12.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(4) { i ->
                        val on = i == 1
                        Box(Modifier.size(if (th.material) 12.dp else 9.dp, 9.dp).background(
                            if (on) th.accent.copy(alpha = if (th.material) .3f else 1f) else th.sub.copy(alpha = .4f),
                            if (th.id == "coloros") androidx.compose.foundation.shape.CircleShape else if (th.material) RoundedCornerShape(5.dp) else RoundedCornerShape(th.radius.coerceAtMost(2.dp))))
                    }
                }
                Box(Modifier.fillMaxSize()
                    .background(if (th.glassA > 0f) th.panel.copy(alpha = th.glassA) else if (th.classicGraph) Color.Black else th.panel, cardShape)
                    .then(if (th.bevel) Modifier.bevel(false) else if (th.classicGraph || th.tabs) Modifier.border(1.dp, th.line, cardShape) else if (!th.material) Modifier.border(1.dp, th.line, cardShape) else Modifier)) {
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize().padding(3.dp)) {
                        val p = androidx.compose.ui.graphics.Path()
                        val ys = listOf(.7f, .5f, .6f, .3f, .45f, .2f, .35f)
                        ys.forEachIndexed { i, y -> val x = size.width * i / (ys.size - 1); if (i == 0) p.moveTo(x, size.height * y) else p.lineTo(x, size.height * y) }
                        val col = if (th.classicGraph) Color(0xFF00FF00) else th.accent
                        // Material preview: the same smooth M3 line as the real graphs
                        if (th.material) { m3Line(ys.mapIndexed { i, y -> androidx.compose.ui.geometry.Offset(size.width * i / (ys.size - 1), size.height * y) }, col, size.height); return@Canvas }
                        if (!th.classicGraph) {
                            val fill = androidx.compose.ui.graphics.Path().apply { addPath(p); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
                            drawPath(fill, col.copy(alpha = .22f))
                        }
                        drawPath(p, col, style = androidx.compose.ui.graphics.drawscope.Stroke(if (th.classicGraph) 2f else 3f))
                    }
                }
            }
        }
    }
}

/** Refresh rate: how often the numbers are read; used in About now. Folded away until opened. */
@Composable
fun RefreshSettings() {
    val ctx = LocalContext.current
    var open by rememberSaveable { mutableStateOf(false) }
    fun label(v: Long) = when (v) { 500L -> tr("0.5 s", "0,5 sn"); 1000L -> tr("1 s", "1 sn"); 2000L -> tr("2 s", "2 sn"); else -> tr("5 s", "5 sn") }
    PCard {
        Row(Modifier.fillMaxWidth().clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
            Text(label(Cfg.interval), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
            PIcon("chevron", T.sub, 20.dp, Modifier.graphicsLayer { rotationZ = if (open) 180f else 0f })
        }
        if (open) {
            Text(tr("How often to read data? Faster = smoother graphs, a little more battery.", "Veriler ne sıklıkla okunsun? Daha hızlı = daha akıcı grafik, biraz daha fazla pil."), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            listOf(500L, 1000L, 2000L, 5000L).forEach { v ->
                Row(Modifier.fillMaxWidth().clickable { Cfg.setInterval(ctx, v) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PRadio(Cfg.interval == v) { Cfg.setInterval(ctx, v) }
                    Text(label(v), color = T.text, fontSize = 15.sp)
                }
            }
        }
    }
}

/** Permissions: root status and a retry; used in About now. */
@Composable
fun RootSettings() {
    val ctx = LocalContext.current
    PCard {
        Text(if (Shell.root == true) "Root is available: all processes, kernel data, services and startup apps are unlocked." else "No root: overall memory, network, battery and device info work; process, service and kernel details are limited.", color = T.text, fontSize = 14.sp)
        val scope = rememberCoroutineScope()
        PButton("Try root again") { scope.launch { withContext(Dispatchers.IO) { Shell.detectRoot() } } }
        Shell.shizuku
        val installed = Shell.shizukuInstalled(ctx)
        val sv = runCatching { if (Shizuku.pingBinder()) "v${Shizuku.getVersion()}" else "-" }.getOrDefault("-")
        Text("Shizuku: installed=$installed, binder=${Shell.shizuku > 0}, permission=${Shell.shizuku == 2}, version=$sv\n" + (if (Shell.shizukuErr.isNotBlank()) "error: ${Shell.shizukuErr}\n" else "") + "su: " + Shell.rootLog.ifBlank { "not checked yet" }, color = T.sub, fontSize = 11.sp)
        if (Shell.shizukuMsg.isNotBlank()) Text(Shell.shizukuMsg, color = T.sub, fontSize = 11.sp)
        PButton("Ask Shizuku") { Shell.askShizuku(ctx) }
    }
}


/** One icon style to pick: a few icons drawn in that style (the picture says it, no name). */
@Composable
private fun IconStyleTile(cat: IconCat, id: String, selected: Boolean, onClick: () -> Unit) {
    val keys = when (cat) {
        IconCat.SIDEBAR -> listOf("settings", "folder", "image")
        IconCat.MENU -> listOf("settings", "folder", "image")
        IconCat.APPS -> listOf("extraFiles", "extraPhotos", "extraCalendar")
        IconCat.TOOLS -> listOf("tool_toolkit", "tool_installer", "tool_authenticator")
        IconCat.SCREENS -> listOf("search", "delete", "edit")
    }
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).border(if (selected) 2.dp else 1.dp, if (selected) Look.accent else T.line, RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(LocalIconStyleOverride provides id, LocalFluentIcons provides (id != "line")) {
            keys.forEach { k -> PIcon(k, T.text, 24.dp) }
        }
    }
}


/** A small swatch of the Windows 11 background, the chosen one outlined in the accent. */
@Composable
private fun BackgroundPreview(label: String, bg: Color, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Column(Modifier.width(104.dp).clip(shape).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(64.dp).clip(shape).background(bg).border(if (selected) 2.dp else 1.dp, if (selected) Look.accent else T.line, shape))
        Text(label, color = T.text, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
    }
}

/**
 * A small picture of a window material: a coloured backdrop with a panel over it. The panel is more see-through for the
 * deeper-looking materials, and Acrylic and Glass get a bright edge, the way the real effect reads.
 */
@Composable
private fun MaterialPreview(id: String, label: String, selected: Boolean, wall: androidx.compose.ui.graphics.ImageBitmap? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    val panel = when (id) {
        "none" -> Color(0xFF2B2B2B).copy(alpha = 1f)
        "mica" -> Color(0xFF2B2B2B).copy(alpha = .8f)
        "micaAlt" -> Color(0xFF1E1E1E).copy(alpha = .7f)
        "acrylic" -> Color(0xFFFFFFFF).copy(alpha = .12f)
        "frosted" -> Color(0xFF000000).copy(alpha = .48f)
        "launcher" -> Color(0xFF202020).copy(alpha = .4f)
        "launcherDark" -> Color(0xFF0E0E10).copy(alpha = .62f)
        else -> Color(0xFFFFFFFF).copy(alpha = .06f)
    }
    val edge = if (id == "acrylic" || id == "tabbed") Color.White.copy(alpha = .55f) else T.line
    Column(Modifier.width(96.dp).clip(shape).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(64.dp).clip(shape)
            .background(androidx.compose.ui.graphics.Brush.linearGradient(if (id.startsWith("launcher")) listOf(Color(0xFF0A1E6E), Color(0xFF2F6BFF), Color(0xFF7FB2FF)) else listOf(Color(0xFF3C6FA8), Color(0xFFB0532F), Color(0xFF5B2A7A))))
            .border(if (selected) 2.dp else 1.dp, if (selected) Look.accent else T.line, shape),
            contentAlignment = Alignment.Center) {
            // the real launcher desktop (made small, so it reads blurred) behind the card's material
            if (wall != null) androidx.compose.foundation.Image(wall, null, Modifier.matchParentSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop, filterQuality = androidx.compose.ui.graphics.FilterQuality.High)
            Box(Modifier.fillMaxWidth(.78f).height(40.dp).clip(RoundedCornerShape(8.dp)).background(panel)
                .border(1.dp, edge, RoundedCornerShape(8.dp)))
        }
        Text(label, color = T.text, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
    }
}

/** The usage of the chosen range as a CSV: app, package, category, minutes; one line per app, with the total at the end. Returns the message to show. */
private suspend fun exportUsage(ctx: android.content.Context, rows: List<UsageRow>, days: Int): String {
    val pm = ctx.packageManager
    fun cat(pkg: String): String = runCatching {
        if (android.os.Build.VERSION.SDK_INT < 26) return@runCatching ""
        val c = pm.getApplicationInfo(pkg, 0).category
        if (c < 0) tr("Other", "Diğer") else android.content.pm.ApplicationInfo.getCategoryTitle(ctx, c)?.toString().orEmpty()
    }.getOrDefault("")
    fun q(t: String) = "\"" + t.replace("\"", "\"\"") + "\""
    val sb = StringBuilder("app,package,category,minutes\n")
    rows.forEach { sb.append(q(it.label)).append(',').append(q(it.pkg)).append(',').append(q(cat(it.pkg))).append(',').append(it.ms / 60_000L).append('\n') }
    sb.append("total,,,").append(rows.sumOf { it.ms } / 60_000L).append('\n')
    val name = "pulse-usage-${days}d-" + System.currentTimeMillis() / 1000 + ".csv"
    docScanSave(ctx, name, "text/csv") { it.write(sb.toString().toByteArray()) }
    return tr("Saved $name in Download/Pulse", "$name kaydedildi, Download/Pulse içinde")
}

/** The ad credit: one 60-second rewarded ad opens every ad-gated feature for an hour (the play build; nothing in the foss build). */
@Composable
fun AdPassCard() {
    if (!com.umutk.pulse.ads.PulseAds.ENABLED) return
    val ctx = LocalContext.current
    var left by remember { mutableStateOf(0L) }
    LaunchedVisible(Unit) {
        while (true) {
            left = com.umutk.pulse.ads.AdUnlocks.until(ctx, com.umutk.pulse.ads.AdUnlocks.PASS) - System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val gate = com.umutk.pulse.ads.rememberAdGate(
        tr("Ad credit", "Reklam kredisi"),
        tr("Watch the ad to open the apps for 5 minutes.", "Uygulamaları 5 dakika açmak için reklamı izle."),
        key = com.umutk.pulse.ads.AdUnlocks.PASS,
        minutes = com.umutk.pulse.ads.AdUnlocks.PASS_MINUTES,
    )
    val mins = (left / 60_000L).coerceAtLeast(0L)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(T.panel).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(tr("Ad credit", "Reklam kredisi"), color = T.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(
                if (mins > 0) tr("Open: $mins min left", "Açık: $mins dk kaldı") else tr("One ad = 5 minutes open", "Bir reklam = 5 dakika açık"),
                color = T.sub, fontSize = 12.sp,
            )
        }
        CardButton("video", tr("Watch", "İzle")) { gate { } }
    }
    PremiumCard()
}

/** Premium: one purchase, no ads, every feature. The purchase is Google Play's one-time product, made inside Pulse (play build). */
@Composable
fun PremiumCard() {
    if (!com.umutk.pulse.ads.PulseAds.ENABLED) return
    val ctx = LocalContext.current
    var owned by remember { mutableStateOf(com.umutk.pulse.ads.Premium.on(ctx)) }
    var note by remember { mutableStateOf("") }
    var features by remember { mutableStateOf(false) }
    // the purchase sheet of Google Play, opened inside Pulse; the card shows the result
    val buy: () -> Unit = {
        val act = ctx.findActivity()
        if (act != null) {
            note = tr("Opening Google Play…", "Google Play açılıyor…")
            com.umutk.pulse.ads.PulseAds.buyPremium(act) { ok ->
                owned = com.umutk.pulse.ads.Premium.on(ctx)
                note = if (ok || owned) tr("Thank you. Pulse Premium is active.", "Teşekkürler. Pulse Premium açık.")
                    else tr("The purchase did not finish. Nothing was charged.", "Satın alma tamamlanmadı. Ücret alınmadı.")
            }
        }
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(T.panel).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon("star", T.accent, 22.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("Premium", color = T.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            val msg = note.ifEmpty { if (owned) tr("Owned: no ads, everything open", "Sahipsiniz: reklam yok, her şey açık") else "" }
            if (msg.isNotEmpty()) Text(msg, color = T.sub, fontSize = 12.sp)
        }
        CardButton("info", tr("Features", "Özellikler")) { features = true }
        if (!owned) {
            Spacer(Modifier.width(6.dp))
            CardButton("apps", tr("Get", "Al")) { buy() }
        }
    }
    if (features) PremiumFeatures(owned, onBuy = buy) { features = false }
}

private tailrec fun Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** What Premium unlocks: each line with its own icon (the look's icon set). */
@Composable
private fun PremiumFeatures(owned: Boolean, onBuy: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val rows = listOf(
        "apps" to tr("Every feature, no waiting for an ad", "Her özellik, reklam beklemeden"),
        "video" to tr("No ads anywhere", "Hiçbir yerde reklam yok"),
        "lock" to tr("Every theme open, all the time", "Her tema her zaman açık"),
        "music" to tr("Music recap, Game Hub, Poweramp and lyrics share", "Müzik özeti, Game Hub, Poweramp ve şarkı sözü paylaşımı"),
        "folder" to tr("Files, Office and Photos without limits", "Dosyalar, Office ve Fotoğraflar sınırsız"),
        "performance" to tr("Monitor and alerts", "Monitör ve uyarılar"),
        "star" to tr("One payment, one account, one device", "Tek ödeme, bir hesap, bir cihaz"),
    )
    WinAlert(
        onDismissRequest = onClose,
        title = { Text("Premium", color = T.text) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                rows.forEach { (icon, label) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon(icon, T.accent, 20.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(label, color = T.text, fontSize = 13.sp)
                    }
                }
            }
        },
        confirmButton = {
            if (!owned) com.umutk.pulse.PButton(tr("Get", "Al")) {
                onBuy()
                onClose()
            }
        },
        dismissButton = { com.umutk.pulse.PButton(tr("Close", "Kapat")) { onClose() } },
    )
}

/** A small bordered button with a Fluent-style icon (the look's own icon set through PIcon). */
@Composable
private fun CardButton(icon: String, label: String, onClick: () -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(8.dp)).border(1.dp, T.line, RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, T.text, 16.dp)
        Spacer(Modifier.width(6.dp))
        Text(label, color = T.text, fontSize = 13.sp)
    }
}


/** A full-width row with the look's switch, for the Windows 11 material settings. */
@Composable
private fun PSwitchRowW11(title: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!on) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        PSwitch(on, onChange)
    }
}
