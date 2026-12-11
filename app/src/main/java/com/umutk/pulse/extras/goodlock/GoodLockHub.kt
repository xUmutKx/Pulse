package com.umutk.pulse.extras.goodlock

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.umutk.pulse.ExtraLookIcon
import com.umutk.pulse.Look
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * A manager for Samsung's Good Lock modules: which of them are installed and in what version, a check for newer versions in Samsung's own store, and a way to the
 * app info screen and to the module's page. Written from the description of the idea (a lighter client for the modules); nothing of another program's code is in it.
 */
private class Module(val label: String, val pkg: String, val version: String, val installedAt: Long, val code: Long = 0L)

/** The names of the modules; the installed apps are matched to them by their label, so the package names need not be known. */
private val NAMES = listOf("Good Lock", "QuickStar", "NavStar", "Keys Cafe", "LockStar", "ClockFace", "Home Up", "MultiStar", "NiceCatch", "Nice Shot", "One Hand Operation",
    "Theme Park", "Wonderland", "SoundAssistant", "RegiStar", "Routines+", "Edge lighting+", "Pentastic", "Camera Assistant", "Display Assistant", "Battery Guardian",
    "Good Guardians", "Edge Touch", "Thermal Guardian", "Memory Guardian", "App Booster")

/** The modules grouped by what they change, shown as the headings of the "Not installed" list. */
private val CATEGORIES = listOf(
    tr("Lock screen", "Kilit ekranı") to listOf("LockStar", "ClockFace"),
    tr("Home and edge", "Ana ekran ve kenar") to listOf("Home Up", "Edge lighting+", "Edge Touch", "NavStar", "Pentastic"),
    tr("Quick panel and routines", "Hızlı panel ve rutinler") to listOf("QuickStar", "Routines+", "Good Guardians"),
    tr("Camera and gallery", "Kamera ve galeri") to listOf("NiceCatch", "Nice Shot", "Camera Assistant"),
    tr("Sound, display and battery", "Ses, ekran ve pil") to listOf("SoundAssistant", "Display Assistant", "Battery Guardian"),
    tr("Look and theme", "Görünüm ve tema") to listOf("Theme Park", "Wonderland"),
    tr("Input and one hand", "Giriş ve tek el") to listOf("One Hand Operation", "Keys Cafe"),
    tr("Other", "Diğer") to listOf("MultiStar", "RegiStar", "Good Lock"),
)

private fun normalizedName(value: String) = value.lowercase().filter(Char::isLetterOrDigit)

private fun isModuleLabel(label: String, module: String): Boolean {
    val actual = normalizedName(label)
    val expected = normalizedName(module)
    return actual == expected || actual == "${expected}plus" || actual == "${expected}assistant"
}

private fun installed(c: Context): List<Module> {
    val pm = c.packageManager
    return pm.getInstalledApplications(0)
        .filter { it.flags and ApplicationInfo.FLAG_SYSTEM == 0 || it.packageName.startsWith("com.samsung") }
        .mapNotNull { ai ->
            val label = ai.loadLabel(pm).toString()
            if (!ai.packageName.startsWith("com.samsung") && !ai.packageName.startsWith("com.android.systemui.plugin")) return@mapNotNull null
            if (NAMES.none { isModuleLabel(label, it) }) return@mapNotNull null
            val pi = runCatching { pm.getPackageInfo(ai.packageName, 0) }.getOrNull()
            Module(label, ai.packageName, pi?.versionName.orEmpty(), pi?.lastUpdateTime ?: 0L, pi?.let { com.umutk.pulse.Compat.longVersion(it) } ?: 0L)
        }.sortedBy { it.label.lowercase() }
}

/** What Samsung's store says about an app: the newest version code and name. */
private class StoreInfo(val code: Long, val name: String)

/** Packages of the modules that are not installed, for the version their store page shows (a wrong name is simply not answered). */
private val KNOWN = mapOf(
    "Good Lock" to "com.samsung.android.goodlock", "QuickStar" to "com.samsung.android.qstuner",
    "NavStar" to "com.samsung.systemui.navillera", "Keys Cafe" to "com.samsung.android.keyscafe",
    "LockStar" to "com.samsung.systemui.lockstar", "ClockFace" to "com.samsung.android.app.clockface",
    "Home Up" to "com.samsung.android.app.homestar", "MultiStar" to "com.samsung.android.multistar",
    "NiceCatch" to "com.samsung.android.app.nicecatch", "Nice Shot" to "com.samsung.android.app.niceshot",
    "One Hand Operation" to "com.samsung.android.sidegesturepad", "Theme Park" to "com.samsung.android.themedesigner",
    "Wonderland" to "com.samsung.android.wonderland", "SoundAssistant" to "com.samsung.android.soundassistant",
    "RegiStar" to "com.samsung.android.app.registar", "Routines+" to "com.samsung.android.app.routines",
    "Pentastic" to "com.samsung.android.pentastic", "Camera Assistant" to "com.samsung.android.app.cameraassistant",
    "Display Assistant" to "com.samsung.android.displayassistant", "Battery Guardian" to "com.samsung.android.batteryguardian",
    "Good Guardians" to "com.samsung.android.goodguardians",
    "Thermal Guardian" to "com.samsung.android.thermalguardian", "Memory Guardian" to "com.samsung.android.memoryguardian",
    "App Booster" to "com.samsung.android.appbooster", "Edge Touch" to "com.samsung.android.edgetouch",
)

/**
 * The newest version of an app in Samsung's own store (the answer of the store's download service, the one the Galaxy Store itself asks): no download happens,
 * only the version code and name are read. Null when the store does not know the package or does not answer. (APKMirror's feed, used before, refuses apps with HTTP 403.)
 */
private fun storeInfo(pkg: String): StoreInfo? = runCatching {
    val model = if (android.os.Build.MANUFACTURER.equals("samsung", true)) android.os.Build.MODEL else "SM-S918B"
    val url = "https://vas.samsungapps.com/stub/stubDownload.as?appId=$pkg&deviceId=$model&mcc=450&mnc=11&csc=TUR&sdkVer=${android.os.Build.VERSION.SDK_INT}&pd=0&systemId=1&callerId=com.sec.android.app.samsungapps&abiType=64&extuk=0191d6627f38685f"
    val cn = URL(url).openConnection() as HttpURLConnection
    cn.connectTimeout = 10_000; cn.readTimeout = 15_000
    val xml = try { if (cn.responseCode != 200) return@runCatching null; cn.inputStream.bufferedReader().use { it.readText() } } finally { cn.disconnect() }
    if (Regex("<resultCode>(\\d+)</resultCode>").find(xml)?.groupValues?.get(1) != "1") return@runCatching null
    val code = Regex("<versionCode>(\\d+)</versionCode>").find(xml)?.groupValues?.get(1)?.toLongOrNull() ?: return@runCatching null
    StoreInfo(code, Regex("<versionName>(.*?)</versionName>").find(xml)?.groupValues?.get(1).orEmpty())
}.getOrNull()

/**
 * One screen: the installed modules first (a tap opens the module, an Update button when the feed has a newer one), then the
 * modules this phone does not have, grouped by what they change, each with a Download button.
 */
@Composable
fun GoodLockHub(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var mods by remember { mutableStateOf<List<Module>?>(null) }
    val store = remember { androidx.compose.runtime.mutableStateMapOf<String, StoreInfo>() }
    var feedErr by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    BackHandler { onBack() }
    // the installed modules are read, then Samsung's store is asked for each of them (and for the known ones that are missing), all at the same time
    fun reload() {
        scope.launch {
            checking = true; feedErr = null
            val ms = withContext(Dispatchers.IO) { installed(ctx) }
            mods = ms
            val pkgs = (ms.map { it.pkg } + KNOWN.values).distinct()
            val got = withContext(Dispatchers.IO) { kotlinx.coroutines.coroutineScope { pkgs.map { pk -> async { pk to storeInfo(pk) } }.awaitAll() } }
            got.forEach { (pk, i) -> if (i != null) store[pk] = i }
            if (got.none { it.second != null }) feedErr = tr("no answer", "cevap yok")
            checking = false
        }
    }
    LaunchedEffect(Unit) { reload() }
    // the opening cover stays until the installed modules are read
    LaunchedEffect(mods != null) { if (mods != null) com.umutk.pulse.extras.ui.Opening.ready.value = true }
    // a module is outdated when the store lists a higher version code than the installed one
    fun latest(m: Module): String? = store[m.pkg]?.name?.takeIf { it.isNotBlank() }
    fun hasUpdate(m: Module): Boolean = store[m.pkg]?.let { it.code > m.code && m.code > 0L } == true
    val list = mods.orEmpty()
    val acc = stableAccent()
    // the names of the modules this phone does not have, in their groups (a name in no group goes to "Other")
    val missing = NAMES.filter { n -> list.none { isModuleLabel(it.label, n) } }
    val grouped = CATEGORIES.map { (title, names) -> title to names.filter { it in missing } }.toMutableList()
    val placed = grouped.flatMap { it.second }.toSet()
    val rest = missing.filter { it !in placed }
    if (rest.isNotEmpty()) grouped[grouped.lastIndex] = grouped.last().first to (grouped.last().second + rest)
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable { onBack() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
            Text("Good Lock", color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Box(Modifier.size(40.dp).clickable { reload() }, contentAlignment = Alignment.Center) { PIcon("refresh", T.text, 22.dp) }
            ExtraLookIcon()
        }
        // a failed check is said out loud, never shown as "no updates"
        feedErr?.let { Text(tr("The update check failed ($it). Versions shown are the installed ones only.", "Güncelleme denetimi başarısız ($it). Yalnızca kurulu sürümler gösteriliyor."), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp)) }
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Heading(tr("Installed", "Kurulu") + " (${list.size})") }
            items(list, key = { it.pkg }) { m ->
                val upd = hasUpdate(m)
                // a tap opens the module itself
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(T.panel)
                    .clickable { openModule(ctx, m.pkg) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    ModIcon(m.pkg, m.label)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.label, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(m.version + (latest(m)?.takeIf { upd }?.let { "  →  $it" } ?: ""), color = if (upd) acc else T.sub, fontSize = 13.sp)
                    }
                    if (upd) GetButton(m.pkg, m.label, acc, filled = true) { reload() }
                    Spacer(Modifier.width(6.dp))
                    // the system asks for the confirmation itself
                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).clickable { com.umutk.pulse.features.AppUninstall.run(ctx, m.pkg) { reload() } }, contentAlignment = Alignment.Center) {
                        PIcon("delete", T.sub, 20.dp)
                    }
                }
            }
            grouped.forEach { (title, names) ->
                if (names.isNotEmpty()) {
                    item { Heading(title) }
                    items(names, key = { "n_$it" }) { n ->
                        // no transparent panel behind the row: the picture and the Download button stand on the wallpaper
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            ModPlaceholder(n)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(n, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                KNOWN[n]?.let { store[it]?.name }?.takeIf { it.isNotBlank() }?.let { Text(it, color = T.sub, fontSize = 13.sp) }
                            }
                            val known = KNOWN[n]
                            if (known != null) GetButton(known, n, acc, filled = false) { reload() }
                            else Row(Modifier.clip(RoundedCornerShape(10.dp)).border(1.dp, acc, RoundedCornerShape(10.dp)).clickable { openMirror(ctx, n) }.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                PIcon("download", acc, 16.dp); Spacer(Modifier.width(5.dp))
                                Text(tr("Download", "İndir"), color = acc, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, color = Look.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
}

/** A module's own picture when it is installed; the first letter on a colour of its name otherwise. */
@Composable
private fun ModIcon(pkg: String, label: String) {
    val ctx = LocalContext.current
    val bmp = remember(pkg) { runCatching { ctx.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull() }
    if (bmp != null) androidx.compose.foundation.Image(bmp, null, Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
    else ModPlaceholder(label)
}

/** A picture stand-in for a module that is not installed: its first letter on its own colour. */
@Composable
private fun ModPlaceholder(name: String) {
    val hue = (kotlin.math.abs(name.hashCode()) % 360).toFloat()
    val tint = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, .5f, .7f)))
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(tint), contentAlignment = Alignment.Center) {
        Text(name.take(1).uppercase(), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * The module's own screen: its launcher entry, else any screen it has, else the app's info page, so a tap always does something
 * and never just starts Good Lock.
 */
private fun openModule(ctx: Context, pkg: String) {
    val pm = ctx.packageManager
    val launch = pm.getLaunchIntentForPackage(pkg)
    val any = runCatching { pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).setPackage(pkg), 0).firstOrNull()?.activityInfo }.getOrNull()
    val intent = launch ?: any?.let { Intent(Intent.ACTION_MAIN).setClassName(it.packageName, it.name) }
    if (intent != null && runCatching { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
    runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/**
 * This screen's accent, read only while the screen is in front: on the way out Pulse's own look comes back (AppLookGuard)
 * and the buttons would flash in its colour for a frame or two.
 */
@Composable
private fun stableAccent(): Color {
    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    val now = Look.accent
    var kept by remember { mutableStateOf(now) }
    androidx.compose.runtime.SideEffect { if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) kept = now }
    return if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) now else kept
}

// one download at a time per module, kept across recompositions and list reloads (package -> progress, -1 while unknown)
private val loading = androidx.compose.runtime.mutableStateMapOf<String, Float>()

/**
 * Update (filled) or Download (outlined): fetches the module from Samsung's store server inside Pulse and opens the installer;
 * while it runs the button fills up as a progress bar. When the store gives no file, the module's APKMirror page opens instead.
 */
@Composable
private fun GetButton(pkg: String, label: String, acc: Color, filled: Boolean, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val p = loading[pkg]
    val fg = if (filled) com.umutk.pulse.onAccent(acc) else acc
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier.clip(shape).then(if (filled) Modifier.background(acc) else Modifier.border(1.dp, acc, shape))
            .clickable(enabled = p == null) {
                loading[pkg] = -1f
                scope.launch {
                    val f = withContext(Dispatchers.IO) { ModuleDownload.fetch(ctx.applicationContext, pkg) { v -> scope.launch { if (pkg in loading) loading[pkg] = v } } }
                    loading.remove(pkg)
                    if (f != null) { ModuleDownload.install(ctx, f); onDone() } else openStore(ctx, pkg, label)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        // the part already downloaded, drawn in the text colour at low strength so the label stays readable in every look
        if (p != null && p >= 0f) Box(Modifier.matchParentSize()) { Box(Modifier.fillMaxWidth(p.coerceIn(0f, 1f)).fillMaxHeight().background(fg.copy(alpha = .22f))) }
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("download", fg, 16.dp); Spacer(Modifier.width(5.dp))
            val text = when {
                p == null -> if (filled) tr("Update", "Güncelle") else tr("Download", "İndir")
                p < 0f -> "…"
                else -> "${(p * 100).toInt()}%"
            }
            Text(text, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

/** The app's page in the Galaxy Store (where the update is made), else its page on the store's website. */
private fun openStore(ctx: Context, pkg: String, fallback: String? = null) {
    val label = runCatching { ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString() }
        .getOrDefault(fallback ?: NAMES.firstOrNull { KNOWN[it] == pkg } ?: pkg)
    openMirror(ctx, label)
}

/** Search APKMirror directly for the module; no third-party search-results page or Galaxy Store redirect. */
private fun openMirror(ctx: Context, label: String, link: String? = null) {
    val url = link?.takeIf { it.startsWith("https://www.apkmirror.com/") }
        ?: "https://www.apkmirror.com/?post_type=app_release&searchtype=apk&s=${Uri.encode(label)}"
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
