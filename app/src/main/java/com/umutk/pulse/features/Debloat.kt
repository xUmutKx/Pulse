package com.umutk.pulse.features

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.graphics.graphicsLayer
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.FilterList
import com.umutk.pulse.PCheck
import com.umutk.pulse.onAccent
import androidx.compose.foundation.shape.RoundedCornerShape
import com.umutk.pulse.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.umutk.pulse.tr
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.AppIcon
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PChip
import com.umutk.pulse.PIcon
import com.umutk.pulse.PHead
import com.umutk.pulse.Shell
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.URL

// The recommendation list of the Universal Android Debloater project: package name -> removal level and what the app does.
// Downloaded on demand and kept in the app's own storage; the licence of that list does not limit how Pulse uses it here.
private const val LIST_URL = "https://raw.githubusercontent.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation/main/resources/assets/uad_lists.json"
private const val PREF_REMOVED = "debloat_removed"
// the names of the apps the phone had (kept after they are gone, so the reinstall list shows them), and the packages seen on this phone
private const val PREF_NAMES = "debloat_names"
private const val PREF_SEEN = "debloat_seen"

private fun savedNames(c: Context): Map<String, String> =
    c.getSharedPreferences("p", Context.MODE_PRIVATE).getString(PREF_NAMES, "").orEmpty().lines().mapNotNull { l -> l.split('\t', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()

private fun rememberNames(c: Context, labels: Map<String, String>) {
    val merged = savedNames(c) + labels
    c.getSharedPreferences("p", Context.MODE_PRIVATE).edit().putString(PREF_NAMES, merged.entries.joinToString("\n") { "${it.key}\t${it.value.replace('\n', ' ')}" }).apply()
}

private fun seenPkgs(c: Context): Set<String> = c.getSharedPreferences("p", Context.MODE_PRIVATE).getStringSet(PREF_SEEN, emptySet()).orEmpty()

private fun rememberSeen(c: Context, installed: Set<String>) {
    val all = seenPkgs(c) + installed
    c.getSharedPreferences("p", Context.MODE_PRIVATE).edit().putStringSet(PREF_SEEN, all).apply()
}
private const val PREF_PICKED = "debloat_picked"

/** One package from the list: how safe it is to remove, and a short text about it. */
class DebloatInfo(
    val removal: String,
    val description: String,
    val list: String = "",
    val dependencies: List<String> = emptyList(),
    val neededBy: List<String> = emptyList(),
    val labels: List<String> = emptyList(),
)

private fun JSONObject.strings(name: String): List<String> =
    optJSONArray(name)?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } }.orEmpty()

/** Canta's badge colours (green, yellow, red, magenta). */
private fun badgeColor(level: String): Color = when (level) {
    "Recommended" -> Color(0xFF4CAF50); "Advanced" -> Color(0xFFFFEB3B); "Expert" -> Color(0xFFE53935); "Unsafe" -> Color(0xFFE040FB); else -> T.sub
}

@Composable
private fun LevelBadge(level: String) {
    val badge = badgeColor(level)
    Text(level, color = badge, fontSize = 9.sp, maxLines = 1, softWrap = false, modifier = Modifier.background(badge.copy(alpha = .14f), RoundedCornerShape(50)).padding(horizontal = 6.dp, vertical = 1.dp))
}

private fun listFile(ctx: Context) = File(ctx.filesDir, "uad_lists.json")

/** The downloaded list, or nothing yet. */
fun debloatList(ctx: Context): Map<String, DebloatInfo> = runCatching {
    // the copy downloaded from the internet wins; the one bundled with the app is the offline fallback
    val text = if (listFile(ctx).exists()) listFile(ctx).readText() else ctx.assets.open("debloat/uad_lists.json").bufferedReader().use { it.readText() }
    val o = JSONObject(text)
    o.keys().asSequence().associateWith { k ->
        o.getJSONObject(k).let {
            DebloatInfo(it.optString("removal", "Unknown"), it.optString("description", ""), it.optString("list", ""),
                it.strings("dependencies"), it.strings("neededBy"), it.strings("labels"))
        }
    }
}.getOrDefault(emptyMap())

/** Fetches the list and keeps it. Returns a line for the screen. Blocking: call it off the main thread. */
fun downloadDebloatList(ctx: Context): String = runCatching {
    val text = URL(LIST_URL).openStream().bufferedReader().use { it.readText() }
    val n = JSONObject(text).length()
    listFile(ctx).writeText(text)
    "Downloaded $n entries"
}.getOrElse { "Download failed: ${it.message}" }

/** The list's removal words, as Canta shows them: Recommended, Advanced, Expert or Unsafe. */
fun safetyOf(removal: String): String = when (removal) {
    "Recommended" -> "Recommended"
    "Advanced" -> "Advanced"
    "Expert" -> "Expert"
    "Unsafe" -> "Unsafe"
    else -> "Unknown"
}

private fun removedOf(ctx: Context): List<String> =
    ctx.getSharedPreferences("p", Context.MODE_PRIVATE).getString(PREF_REMOVED, "").orEmpty().split('\n').filter { it.isNotBlank() }

private fun pickedOf(ctx: Context): Set<String> =
    ctx.getSharedPreferences("p", Context.MODE_PRIVATE).getString(PREF_PICKED, "").orEmpty().split('\n').filter { it.isNotBlank() }.toSet()

private fun savePicked(ctx: Context, set: Set<String>) {
    ctx.getSharedPreferences("p", Context.MODE_PRIVATE).edit().putString(PREF_PICKED, set.joinToString("\n")).apply()
}

private fun saveRemoved(ctx: Context, list: List<String>) {
    ctx.getSharedPreferences("p", Context.MODE_PRIVATE).edit().putString(PREF_REMOVED, list.joinToString("\n")).apply()
}

/** Installed apps by package name and label. Packages already removed for this user are not listed here. */
private fun installedLabels(ctx: Context): Map<String, String> =
    ctx.packageManager.getInstalledApplications(0).associate { it.packageName to ctx.packageManager.getApplicationLabel(it).toString() }

/** Packages installed for this user, read with pm as root. Anything removed by Canta or another tool is missing from it. Null when root is not there. */
private fun installedPkgs(): Set<String>? = runCatching {
    Shell.run("pm list packages --user 0").lines().filter { it.startsWith("package:") }.map { it.removePrefix("package:").trim() }.toSet()
}.getOrNull()?.takeIf { it.isNotEmpty() }

/** Packages that ship with the phone (FLAG_SYSTEM), so the User filter can hide them. */
private fun systemPkgs(ctx: Context): Set<String> =
    ctx.packageManager.getInstalledApplications(0).filter { it.flags and ApplicationInfo.FLAG_SYSTEM != 0 }.map { it.packageName }.toSet()

private val SAFETY_ORDER = listOf("Recommended", "Advanced", "Expert", "Unsafe", "Unknown")

/** The bag with a crossed-out bin: the debloat icon. Drawn in the theme's colour, like the other icons. */
@Composable
fun DebloatIcon(tint: Color, size: Dp = 22.dp) {
    val path = remember { PathParser().parsePathString(DEBLOAT_PATH).toPath().apply { fillType = PathFillType.EvenOdd } }
    Canvas(Modifier.size(size)) { scale(this.size.width / 24f, pivot = Offset.Zero) { drawPath(path, tint) } }
}

// bag outline with a handle; the cross inside is a hole (even-odd fill)
private const val DEBLOAT_PATH = "M8,8V6a4,4 0 0 1 8,0v2h2a2,2 0 0 1 2,2v10a2,2 0 0 1 -2,2H6a2,2 0 0 1 -2,-2V10a2,2 0 0 1 2,-2z " +
    "M10,13L11,12L12,13L13,12L14,13L13,14L14,15L13,16L12,15L11,16L10,15L11,14Z"

/** Debloater: remove the system apps the list marks, see what is removed, and bring them back. Uses root (pm / cmd package). */
/**
 * The apps that are on the phone's system partition but removed for this user (by Canta, by pm uninstall --user 0, or by Pulse), read from the system itself: its list holds them
 * with the "installed" flag off. This needs no root: only bringing one back does. Returns package -> name.
 */
// (only apps of the system partition: a downloaded app that left its data behind has nothing to be brought back from)
private fun removedBySystem(ctx: Context): Map<String, String> = runCatching {
    val pm = ctx.packageManager
    val all = pm.getInstalledPackages(PackageManager.MATCH_UNINSTALLED_PACKAGES)
    val out = LinkedHashMap<String, String>()
    for (p in all) {
        val ai = p.applicationInfo ?: continue
        if (ai.flags and ApplicationInfo.FLAG_INSTALLED != 0 || ai.flags and ApplicationInfo.FLAG_SYSTEM == 0) continue
        out[p.packageName] = runCatching { ai.loadLabel(pm).toString() }.getOrDefault(p.packageName).ifBlank { p.packageName }
    }
    out
}.getOrDefault(emptyMap())

/** An arrow going back round, the same in every look: the Windows icon pack has two windows under "restore". */
@Composable
private fun BackGlyph(tint: Color, size: Dp) {
    val paths = remember { com.umutk.pulse.FluentPaths.map.getValue("restore").map { PathParser().parsePathString(it).toPath() } }
    androidx.compose.foundation.Canvas(Modifier.size(size)) { val k = this.size.width / 24f; drawContext.canvas.save(); drawContext.canvas.scale(k, k); paths.forEach { drawPath(it, tint) }; drawContext.canvas.restore() }
}

/** What the page needs and takes a while to read: the list (1.4 MB), the apps removed by the system and every app's name. Kept, so the page opens at once. */
private class DebloatData(val list: Map<String, DebloatInfo>, val gone: Map<String, String>, val labels: Map<String, String>,
    /** system apps that carry an update over the version they came with, and the ones that are switched off */
    val updated: Set<String> = emptySet(), val off: Set<String> = emptySet(), val sys: Set<String> = emptySet())
@Volatile private var debloatData: DebloatData? = null

/** Reads it (off the main thread). The app manager does this as it opens, before the button is pressed. */
@Synchronized
fun warmDebloat(ctx: Context) {
    val gone = removedBySystem(ctx)
    val labels = savedNames(ctx) + installedLabels(ctx).also { rememberNames(ctx, it) } + gone.filter { it.value != it.key }
    debloatData = DebloatData(debloatData?.list?.takeIf { it.isNotEmpty() } ?: debloatList(ctx), gone, labels, updatedPkgs(ctx), offPkgs(ctx), systemPkgs(ctx))
}

// (the removed ones too: their updates stay on the phone and go on taking room)
private fun updatedPkgs(ctx: Context): Set<String> = ctx.packageManager.getInstalledApplications(PackageManager.MATCH_UNINSTALLED_PACKAGES).filter { it.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0 }.map { it.packageName }.toSet()
private fun offPkgs(ctx: Context): Set<String> = ctx.packageManager.getInstalledApplications(0).filter { !it.enabled }.map { it.packageName }.toSet()

/** Runs a line with root or Shizuku. */
private fun priv(cmd: String): String {
    val p = com.umutk.pulse.extras.blackout.Privilege
    if (p.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) runCatching { p.detect() }
    return if (p.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) Shell.run(cmd) else p.run(cmd).text
}

/** Takes the updates off a system app, so the version the phone came with is left (the space of the updates is free again). Null when it worked. */
private fun toFactory(ctx: Context, pkg: String): String? {
    val out = if (android.os.Build.VERSION.SDK_INT >= 29) priv("pm uninstall-system-updates $pkg") else priv("pm uninstall $pkg")
    val left = runCatching { ctx.packageManager.getApplicationInfo(pkg, PackageManager.MATCH_UNINSTALLED_PACKAGES).flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0 }.getOrDefault(false)
    return if (!left) null else out.trim().take(120).ifEmpty { tr("Not reset", "Döndürülemedi") }
}

/**
 * [toFactory] for any app, removed ones too, and each stays as it was: Android takes the updates only off an app that is installed, so a removed one is put back for a moment
 * and removed again at once when the direct way is refused. Null when it worked.
 */
private fun factoryOf(ctx: Context, pkg: String, wipe: Boolean = false): String? {
    fun there() = runCatching { ctx.packageManager.getApplicationInfo(pkg, 0).flags and ApplicationInfo.FLAG_INSTALLED != 0 }.getOrDefault(false)
    val was = there(); var err = toFactory(ctx, pkg)
    // the data a removed app left behind goes when it is there for a moment and removed whole
    if (!was && wipe && err == null) priv("cmd package install-existing --user 0 $pkg")
    if (!was) {
        if (err != null) { priv("cmd package install-existing --user 0 $pkg"); err = toFactory(ctx, pkg) }
        if (there()) { val out = priv("pm uninstall ${if (wipe) "" else "-k "}--user 0 $pkg"); if (there()) err = out.trim().take(120).ifEmpty { tr("Not removed again", "Yeniden kaldırılamadı") } }
    }
    return err
}

/** What a removed app still takes: the copy it came with (in the phone's system, never free again), the update over it, and the data it left. */
private class GoneSize(val system: Long, val update: Long, val data: Long) { val free get() = update + data }

/**
 * The sizes of [pkgs], read with one command: the update's whole folder (with its libraries and compiled code, which are often larger than the app file) and the data left behind.
 * Without root only the app's files can be read.
 */
private fun goneSizes(ctx: Context, pkgs: List<String>): Map<String, GoneSize> {
    if (pkgs.isEmpty()) return emptyMap()
    val pm = ctx.packageManager; val out = HashMap<String, GoneSize>(); val dirs = HashMap<String, String>()
    for (pkg in pkgs) { val ai = runCatching { pm.getApplicationInfo(pkg, PackageManager.MATCH_UNINSTALLED_PACKAGES) }.getOrNull() ?: continue
        val files = (listOfNotNull(ai.sourceDir) + ai.splitSourceDirs.orEmpty()).sumOf { File(it).length() }; val own = ai.sourceDir.orEmpty().startsWith("/data/")
        if (own) dirs[pkg] = File(ai.sourceDir).parent.orEmpty(); out[pkg] = if (own) GoneSize(0L, files, 0L) else GoneSize(files, 0L, 0L) }
    val ask = pkgs.filter { it in out && PKG_NAME.matches(it) }
    for (part in ask.chunked(60)) { val said = runCatching { priv(part.joinToString("; ") { p -> val d = dirs[p]?.takeIf { "'" !in it }
            (if (d != null) "echo \"u $p \$(du -sk '$d' 2>/dev/null | cut -f1)\"; " else "") + "echo \"d $p \$(du -sk /data/user/0/$p /data/user_de/0/$p /data/media/0/Android/data/$p /data/media/0/Android/obb/$p 2>/dev/null | cut -f1 | tr '\\n' ' ')\"" }) }.getOrDefault("")
        for (l in said.lines()) { val w = l.trim().split(' ').filter { it.isNotEmpty() }; if (w.size < 3) continue; val g = out[w[1]] ?: continue; val n = w.drop(2).sumOf { it.toLongOrNull() ?: 0L } * 1024
            // (an empty folder of a few kilobytes is nothing left)
            if (w[0] == "u" && n > 0) out[w[1]] = GoneSize(g.system, n, g.data) else if (w[0] == "d" && n > 64 * 1024) out[w[1]] = GoneSize(g.system, g.update, n) } }
    return out
}

/** Removes [pkg] for this user. A system app keeps its data (unless it goes back to the factory version first); a downloaded one leaves with it. Null when it worked. */
private fun removeOne(ctx: Context, pkg: String, system: Boolean, factory: Boolean): String? {
    // the second removal takes the app itself: the first one only takes its updates
    if (factory && system) toFactory(ctx, pkg)
    val out = priv("pm uninstall ${if (system && !factory) "-k " else ""}--user 0 $pkg")
    val there = runCatching { ctx.packageManager.getApplicationInfo(pkg, 0); true }.getOrDefault(false)
    return if (!there || out.contains("Success")) null else out.trim().take(120).ifEmpty { tr("Not removed", "Kaldırılamadı") }
}

private fun restoreOne(ctx: Context, pkg: String): String? {
    val out = priv("cmd package install-existing --user 0 $pkg")
    val there = runCatching { ctx.packageManager.getApplicationInfo(pkg, 0); true }.getOrDefault(false)
    return if (there || out.contains("installed for user")) null else out.trim().take(120).ifEmpty { tr("Not reinstalled", "Geri yüklenemedi") }
}

/** A named list of apps to remove, in Canta's own format (name, description, createdDate, version, apps), so lists go both ways. */
private class DebloatPreset(val name: String, val apps: List<String>, val description: String = "", val date: Long = System.currentTimeMillis()) {
    fun json(): JSONObject = JSONObject().put("name", name).put("description", description).put("createdDate", date).put("version", "1.0").put("apps", org.json.JSONArray(apps.sorted()))
}
private val PKG_NAME = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)*")
/** Reads a preset; a pasted one is not trusted, so only real package names are taken (they end up in a command). Canta's older form (packageName objects) is read too. */
private fun presetOf(text: String): DebloatPreset? = runCatching {
    val o = JSONObject(text); val a = o.getJSONArray("apps")
    val apps = (0 until a.length()).mapNotNull { i -> (a.optJSONObject(i)?.optString("packageName") ?: a.optString(i)).takeIf { PKG_NAME.matches(it) } }.distinct()
    DebloatPreset(o.optString("name").ifBlank { tr("List", "Liste") }.take(60), apps, o.optString("description").take(300), o.optLong("createdDate"))
}.getOrNull()?.takeIf { it.apps.isNotEmpty() }
private fun presets(ctx: Context): List<DebloatPreset> = runCatching {
    val a = org.json.JSONArray(ctx.getSharedPreferences("p", Context.MODE_PRIVATE).getString("debloat_presets", "[]"))
    (0 until a.length()).mapNotNull { presetOf(a.getJSONObject(it).toString()) }
}.getOrDefault(emptyList())
private fun savePresets(ctx: Context, l: List<DebloatPreset>) {
    ctx.getSharedPreferences("p", Context.MODE_PRIVATE).edit().putString("debloat_presets", org.json.JSONArray(l.map { it.json() }).toString()).apply()
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun DebloatScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // the page shows at once: what was read before is there right away, and is read again behind it
    var data by remember { mutableStateOf(debloatData) }
    var list by remember { mutableStateOf(debloatData?.list.orEmpty()) }
    // the names of the apps that are gone are kept too, so the reinstall list still shows them
    val gone = data?.gone.orEmpty()
    val labels = data?.labels.orEmpty()
    var removed by remember { mutableStateOf(removedOf(ctx)) }
    var tab by remember { mutableStateOf("uninstall") }
    var ask by remember { mutableStateOf<String?>(null) }
    var detail by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var installed by remember { mutableStateOf<Set<String>?>(null) }
    // Canta's filters: Any is the default, the others narrow by system/level/unclassified
    var scope0 by remember { mutableStateOf("Any") }
    // empty sets mean "all": the colour code is the removal level, the flag is the list the entry comes from (Aosp, Oem, Google...)
    var levels by remember { mutableStateOf<Set<String>>(emptySet()) }
    var flags by remember { mutableStateOf<Set<String>>(emptySet()) }
    var filterOpen by remember { mutableStateOf(false) }
    // sort order, like Files: by safety (default), name or size, up or down
    var sortBy by remember { mutableStateOf("safety") }
    var sortDown by remember { mutableStateOf(false) }
    val sizes = remember { androidx.compose.runtime.mutableStateMapOf<String, Long>() }
    // the selection survives leaving the page or closing the app until it is removed or cleared
    var picked by remember { mutableStateOf(pickedOf(ctx)) }
    LaunchedEffect(picked) { savePicked(ctx, picked) }
    var askBatch by remember { mutableStateOf(false) }
    // Secure Folder is a user of its own: which ones there are, and what is installed in them
    var secure by remember { mutableStateOf<List<Int>>(emptyList()) }
    var secureApps by remember { mutableStateOf<List<Pair<Int, String>>?>(null) }
    // the ones that are not there but can be put there, the ones Pulse removed first; whether that list shows; the ticked ones; and the user of the app whose window is open (0: out here)
    var secureGone by remember { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }
    var goneOpen by remember { mutableStateOf(false) }
    var pickS by remember { mutableStateOf<Set<Pair<Int, String>>>(emptySet()) }
    var detailUser by remember { mutableStateOf(0) }
    var askSecure by remember { mutableStateOf<List<Pair<Int, String>>?>(null) }
    suspend fun readSecure() { val (a, g) = withContext(Dispatchers.IO) { secureLists(ctx, secure) }; secureApps = a; secureGone = g }
    LaunchedEffect(Unit) { secure = withContext(Dispatchers.IO) { secureUsers() } }
    LaunchedEffect(tab, secure) { if (tab == "secure" && secureApps == null) readSecure() }
    // search: by app name or package, on both the uninstall and the reinstall lists
    var query by remember { mutableStateOf("") }
    var sys by remember { mutableStateOf<Set<String>>(emptySet()) }
    // the reinstall list also holds the system apps of the catalog that are gone from the phone, removed by Canta or another tool (root needed to tell)
    // only the apps this phone has had (seen on it) and that are gone now, plus the ones removed here
    // as Canta tells it: the system's own list of what is on the phone's partition but not installed for this user, the ones removed here last at the end
    val removedShown = remember(removed, data) { gone.keys.filter { it !in removed } + removed.filter { it in gone } }
    val updated = data?.updated.orEmpty(); val off = data?.off.orEmpty()
    // the ticked ones of the reinstall list
    var back by remember { mutableStateOf<Set<String>>(emptySet()) }
    var askBack by remember { mutableStateOf(false) }
    var factory by remember { mutableStateOf(false) }
    val opt = remember { ctx.getSharedPreferences("p", Context.MODE_PRIVATE) }
    var allowUnsafe by remember { mutableStateOf(opt.getBoolean("debloat_unsafe", false)) }
    var confirmLock by remember { mutableStateOf(opt.getBoolean("debloat_lock", false)) }
    var autoList by remember { mutableStateOf(opt.getBoolean("debloat_auto", true)) }
    var setOpen by remember { mutableStateOf(false) }
    var badges by remember { mutableStateOf(false) }
    var presetsOpen by remember { mutableStateOf(false) }
    var presetList by remember { mutableStateOf(presets(ctx)) }
    var presetName by remember { mutableStateOf<String?>(null) }
    // the phone's own lock screen, asked before anything is removed or brought back
    var afterLock by remember { mutableStateOf<(() -> Unit)?>(null) }
    val lock = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == android.app.Activity.RESULT_OK) afterLock?.invoke(); afterLock = null
    }
    fun guarded(go: () -> Unit) {
        @Suppress("DEPRECATION")
        val i = if (confirmLock) (ctx.getSystemService(Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager)?.createConfirmDeviceCredentialIntent(tr("Debloat", "Uygulama kaldırma"), "") else null
        if (i == null) go() else { afterLock = go; runCatching { lock.launch(i) }.onFailure { afterLock = null } }
    }
    fun tick(pkg: String) {
        if (pkg in picked) picked = picked - pkg
        else if (!allowUnsafe && safetyOf(list[pkg]?.removal.orEmpty()) == "Unsafe") note = tr("Unsafe apps are not ticked (Settings)", "Güvensiz uygulamalar işaretlenmez (Ayarlar)")
        else picked = picked + pkg
    }
    LaunchedEffect(Unit) {
        data = withContext(Dispatchers.IO) { warmDebloat(ctx); debloatData }
        list = data?.list.orEmpty()
        // no list yet (first open, or never downloaded): fetch it once, so each app shows why it can go
        if (list.isEmpty()) {
            note = withContext(Dispatchers.IO) { downloadDebloatList(ctx) }
            list = withContext(Dispatchers.IO) { debloatList(ctx) }
        }
        installed = withContext(Dispatchers.IO) { installedPkgs() }
        installed?.let { rememberSeen(ctx, it) }
        // what is back on the phone (Google brought back, a store put it there again) is an app like any other again
        installed?.let { inst -> if (removed.any { it in inst }) { removed = removed - inst; saveRemoved(ctx, removed) } }
        sys = data?.sys.orEmpty()
        // the list is refreshed by itself once a week
        if (autoList && System.currentTimeMillis() - (listFile(ctx).takeIf { it.exists() }?.lastModified() ?: 0L) > 7 * 86_400_000L)
            list = withContext(Dispatchers.IO) { downloadDebloatList(ctx); debloatList(ctx) }
    }

    // one after another; one that fails never stops the rest, and the line at the top says how many went and what the last failure was
    fun operate(pkgs: List<String>, restore: Boolean, reset: Boolean = false) = guarded {
        busy = true
        scope.launch {
            var done = 0; var last = ""
            pkgs.forEachIndexed { i, pkg ->
                note = "${i + 1}/${pkgs.size}  ${labels[pkg] ?: pkg}"
                val err = withContext(Dispatchers.IO) { if (restore) restoreOne(ctx, pkg) else removeOne(ctx, pkg, pkg in sys, reset) }
                if (err == null) {
                    done++
                    removed = if (restore) removed - pkg else if (pkg in sys) (removed - pkg) + pkg else removed
                    saveRemoved(ctx, removed)
                } else last = (labels[pkg] ?: pkg) + ": " + err
            }
            data = withContext(Dispatchers.IO) { warmDebloat(ctx); debloatData }
            installed = withContext(Dispatchers.IO) { installedPkgs() }
            sys = data?.sys.orEmpty()
            note = (if (restore) tr("Reinstalled", "Geri yüklendi") else tr("Removed", "Kaldırıldı")) + " $done/${pkgs.size}" + if (last.isNotEmpty()) " · $last" else ""
            if (restore) back = emptySet() else picked = picked - pkgs.toSet()
            busy = false
        }
    }
    // the same for Secure Folder's own copies. An app's files are one for the whole phone, so the factory version is too
    fun operateSecure(apps: List<Pair<Int, String>>, restore: Boolean, reset: Boolean = false) = guarded {
        busy = true
        scope.launch {
            var done = 0; var last = ""
            apps.forEachIndexed { i, (user, pkg) ->
                note = "${i + 1}/${apps.size}  ${labels[pkg] ?: pkg}"
                val err = withContext(Dispatchers.IO) { if (restore) secureRestore(ctx, user, pkg) else secureRemove(ctx, user, pkg, reset && pkg in updated) }
                if (err == null) done++ else last = (labels[pkg] ?: pkg) + ": " + err
            }
            if (reset && !restore) data = withContext(Dispatchers.IO) { warmDebloat(ctx); debloatData }
            readSecure()
            note = tr("Secure Folder", "Güvenli Klasör") + ": " + (if (restore) tr("Reinstalled", "Geri yüklendi") else tr("Removed", "Kaldırıldı")) + " $done/${apps.size}" + if (last.isNotEmpty()) " · $last" else ""
            pickS = pickS - apps.toSet(); busy = false
        }
    }
    fun act(pkg: String, restore: Boolean) = operate(listOf(pkg), restore)
    // the removed apps: their size, how much of it is an update, and their order (the biggest first)
    val goneSize = remember { androidx.compose.runtime.mutableStateMapOf<String, GoneSize>() }
    var backBy by remember { mutableStateOf(opt.getString("debloat_back_by", "size") ?: "size") }
    var backDown by remember { mutableStateOf(opt.getBoolean("debloat_back_down", true)) }
    LaunchedEffect(tab, removedShown) { if (tab == "reinstall") { val m = withContext(Dispatchers.IO) { goneSizes(ctx, removedShown.filter { it !in goneSize }) }; goneSize.putAll(m) } }
    /** The apps go back to the version the phone came with, one after another; a removed one stays removed. */
    fun factoryAll(asked: List<String>, wipe: Boolean) {
        val pkgs = asked.filter { it in updated || wipe && it in removedShown && (goneSize[it]?.data ?: 0L) > 0 }
        if (pkgs.isEmpty()) { note = tr("Already the factory version", "Zaten fabrika sürümü"); return }
        guarded {
            busy = true
            scope.launch {
                var done = 0; var last = ""; var freed = 0L
                pkgs.forEachIndexed { i, pkg ->
                    note = "${i + 1}/${pkgs.size}  ${labels[pkg] ?: pkg}"; val out = pkg in removedShown
                    val err = withContext(Dispatchers.IO) { val had = goneSizes(ctx, listOf(pkg))[pkg]; val e = factoryOf(ctx, pkg, wipe && out); val now = goneSizes(ctx, listOf(pkg))[pkg]
                        if (had != null && now != null) freed += (had.free - now.free).coerceAtLeast(0L); if (now != null) withContext(Dispatchers.Main) { goneSize[pkg] = now }; e }
                    if (err == null) done++ else last = (labels[pkg] ?: pkg) + ": " + err
                    sizes.remove(pkg)
                }
                data = withContext(Dispatchers.IO) { warmDebloat(ctx); debloatData }
                installed = withContext(Dispatchers.IO) { installedPkgs() }
                note = tr("Factory version", "Fabrika sürümü") + " $done/${pkgs.size}" + (if (freed > 0) " · " + sizeText(freed) + tr(" freed", " boşaldı") else "") + if (last.isNotEmpty()) " · $last" else ""
                back = back - pkgs.toSet(); picked = picked - pkgs.toSet(); busy = false
            }
        }
    }
    // the apps asked about for the factory version, and what each gives back
    var toReset by remember { mutableStateOf<List<String>?>(null) }
    fun askReset(l: List<String>) { val q = l.filter { it in updated || it in removedShown && (goneSize[it]?.data ?: 0L) > 0 }; if (q.isEmpty()) note = tr("Already the factory version", "Zaten fabrika sürümü") else toReset = q }
    toReset?.let { l ->
        var wipe by remember(l) { mutableStateOf(false) }
        LaunchedEffect(l) { val m = withContext(Dispatchers.IO) { goneSizes(ctx, l) }; goneSize.putAll(m) }
        val rows = l.sortedByDescending { goneSize[it]?.update ?: 0L }; val left = l.filter { it in removedShown }.sumOf { goneSize[it]?.data ?: 0L }
        WinAlert(
            onDismissRequest = { toReset = null },
            title = { Text(if (l.size == 1) (labels[l[0]] ?: l[0]) + ": " + tr("factory version?", "fabrika sürümüne dönsün mü?") else tr("${l.size} apps to the factory version?", "${l.size} uygulama fabrika sürümüne dönsün mü?"), color = T.text) },
            text = { Column {
                Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) { rows.forEach { p -> Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(p, 24.dp); Text(labels[p] ?: p, Modifier.weight(1f).padding(horizontal = 10.dp), color = T.text, fontSize = 13.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    val n = (goneSize[p]?.update ?: 0L) + if (wipe && p in removedShown) goneSize[p]?.data ?: 0L else 0L; Text(if (n > 0) sizeText(n) else "-", color = T.sub, fontSize = 12.sp) } } }
                if (left > 0) Row(Modifier.fillMaxWidth().clickable { wipe = !wipe }.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { PCheck(wipe, { wipe = it }); Spacer(Modifier.width(10.dp))
                    Text(tr("Left-over data too", "Kalan veriler de silinsin"), Modifier.weight(1f), color = T.text, fontSize = 13.sp); Text(sizeText(left), color = T.sub, fontSize = 12.sp) }
                Row(Modifier.fillMaxWidth().padding(top = 12.dp)) { Text(tr("Frees", "Boşalacak"), Modifier.weight(1f), color = T.text, fontSize = 14.sp); Text(sizeText(l.sumOf { goneSize[it]?.update ?: 0L } + if (wipe) left else 0L), color = T.accent, fontSize = 14.sp) }
            } },
            confirmButton = { PButton(tr("Factory version", "Fabrika sürümü")) { toReset = null; factoryAll(l, wipe) } },
            dismissButton = { PButton(tr("Cancel", "Vazgeç")) { toReset = null } },
        )
    }

    // every app pm says is installed for this user; the chips pick which ones show
    val candidates = remember(data, list, removed, installed, sys, scope0, levels, flags, query, sortBy, sortDown, if (sortBy == "size") sizes.size else 0) {
        (installed ?: labels.keys).filter { pkg ->
            val level = list[pkg]?.removal?.let { safetyOf(it) }?.takeIf { it != "Unknown" } ?: "Unclassified"
            pkg !in removed && matchesQuery(pkg, labels, query) && when (scope0) {
                "User" -> pkg !in sys
                "System" -> pkg in sys
                else -> true
            } && (levels.isEmpty() || level in levels) && (flags.isEmpty() || list[pkg]?.list.orEmpty() in flags)
        }
            .sortedWith(when (sortBy) {
                "name" -> compareBy<String> { labels[it]?.lowercase() ?: it }
                "size" -> compareBy<String>({ sizes[it] ?: -1L }, { labels[it]?.lowercase() ?: it })
                else -> compareBy<String>({ SAFETY_ORDER.indexOf(safetyOf(list[it]?.removal.orEmpty())) }, { labels[it]?.lowercase() ?: it })
            }.let { if (sortDown) it.reversed() else it })
    }
    // sizes are read once in the background when sorting by size (rows read theirs as they show)
    LaunchedEffect(sortBy, installed) {
        if (sortBy != "size") return@LaunchedEffect
        (installed ?: labels.keys).filter { it !in sizes }.forEach { pkg -> sizes[pkg] = withContext(Dispatchers.IO) { appSizeOf(ctx, pkg) } }
    }

    detail?.let { pkg ->
        val info = list[pkg]
        val level = safetyOf(info?.removal.orEmpty())
        // other packages by their app name when installed, else the bare package
        fun names(pkgs: List<String>) = pkgs.joinToString("\n") { p -> labels[p]?.let { "$it ($p)" } ?: p }
        WinAlert(
            onDismissRequest = { detail = null },
            title = {
                // the icon fits the dialog's title bar (it stood out over its top-left edge at 40 dp); the package name moves to the body
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(pkg, 26.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(labels[pkg] ?: pkg, color = T.text, fontSize = 16.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(pkg, color = T.sub, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        LevelBadge(level)
                        if (!info?.list.isNullOrBlank()) Text(info!!.list, color = T.sub, fontSize = 11.sp)
                    }
                    Text(info?.description?.ifBlank { null } ?: tr("Not in the list.", "Listede yok."), color = T.text, fontSize = 13.sp)
                    if (!info?.dependencies.isNullOrEmpty()) {
                        Text(tr("Needs", "Gerektirdiği"), color = T.sub, fontSize = 11.sp)
                        Text(names(info!!.dependencies), color = T.text, fontSize = 12.sp)
                    }
                    if (!info?.neededBy.isNullOrEmpty()) {
                        Text(tr("Needed by", "Buna ihtiyaç duyan"), color = T.sub, fontSize = 11.sp)
                        Text(names(info!!.neededBy), color = T.text, fontSize = 12.sp)
                    }
                    if (!info?.labels.isNullOrEmpty()) Text(info!!.labels.joinToString(" · "), color = T.sub, fontSize = 11.sp)
                }
            },
            confirmButton = {
                val u = detailUser
                if (u != 0 && secureGone.any { it.first == u && it.second == pkg }) PButton(tr("Reinstall", "Geri yükle")) { detail = null; if (!busy) operateSecure(listOf(u to pkg), true) }
                else PButton(tr("Uninstall", "Kaldır"), danger = true) { detail = null; factory = false; if (u != 0) askSecure = listOf(u to pkg) else ask = pkg }
            },
            dismissButton = { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (pkg in updated && detailUser == 0) PButton(tr("Factory version", "Fabrika sürümü")) { detail = null; askReset(listOf(pkg)) }
                PButton(tr("Close", "Kapat")) { detail = null }
            } },
        )
    }

    @Composable fun FactoryRow(show: Boolean, everywhere: Boolean = false) {
        if (show) Row(Modifier.fillMaxWidth().clickable { factory = !factory }.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            PCheck(factory, { factory = it }); Spacer(Modifier.width(10.dp))
            Text(if (everywhere) tr("Factory version first (outside Secure Folder too)", "Önce fabrika sürümüne dön (Güvenli Klasör dışında da)")
                else tr("Factory version first (frees the updates and data)", "Önce fabrika sürümüne dön (güncellemeler ve veri silinir)"), color = T.text, fontSize = 13.sp)
        }
    }
    if (askBatch) WinAlert(
        onDismissRequest = { askBatch = false },
        title = { Text(tr("Remove ${picked.size} apps?", "${picked.size} uygulama kaldırılsın mı?"), color = T.text) },
        text = { Column { Text(picked.joinToString("\n") { labels[it] ?: it }.take(600), color = T.sub, fontSize = 13.sp); FactoryRow(picked.any { it in updated }) } },
        confirmButton = { PButton(tr("Remove", "Kaldır"), danger = true) { askBatch = false; operate(picked.toList(), false, factory) } },
        dismissButton = { PButton(tr("Cancel", "Vazgeç")) { askBatch = false } },
        warn = true,
    )
    if (askBack) WinAlert(
        onDismissRequest = { askBack = false },
        title = { Text(tr("Reinstall ${back.size} apps?", "${back.size} uygulama geri yüklensin mi?"), color = T.text) },
        text = { Text(back.joinToString("\n") { labels[it] ?: it }.take(600), color = T.sub, fontSize = 13.sp) },
        confirmButton = { PButton(tr("Reinstall", "Geri yükle")) { askBack = false; operate(back.toList(), true) } },
        dismissButton = { PButton(tr("Cancel", "Vazgeç")) { askBack = false } },
    )
    if (setOpen) WinAlert(
        onDismissRequest = { setOpen = false },
        title = { Text(tr("Settings", "Ayarlar"), color = T.text) },
        text = {
            @Composable fun Sw(icon: String, name: String, on: Boolean, set: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().clickable { set(!on) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon(icon, T.text, 22.dp); Text(name, Modifier.weight(1f).padding(horizontal = 12.dp), color = T.text, fontSize = 14.sp); com.umutk.pulse.PSwitch(on, set)
            }
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Sw("lock", tr("Ask for the screen lock", "Ekran kilidini sor"), confirmLock) { confirmLock = it; opt.edit().putBoolean("debloat_lock", it).apply() }
                Sw("warning", tr("Allow unsafe apps", "Güvensiz uygulamalara izin ver"), allowUnsafe) { allowUnsafe = it; opt.edit().putBoolean("debloat_unsafe", it).apply() }
                Sw("refresh", tr("Update the list by itself", "Listeyi kendisi güncellesin"), autoList) { autoList = it; opt.edit().putBoolean("debloat_auto", it).apply() }
                Row(Modifier.fillMaxWidth().clickable(enabled = !busy) {
                    setOpen = false
                    scope.launch {
                        busy = true
                        note = withContext(Dispatchers.IO) { downloadDebloatList(ctx) }
                        list = withContext(Dispatchers.IO) { debloatList(ctx).also { l -> debloatData?.let { d -> debloatData = DebloatData(l, d.gone, d.labels, d.updated, d.off, d.sys) } } }
                        busy = false
                    }
                }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("download", T.text, 22.dp)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(tr("Update the list now", "Listeyi şimdi güncelle"), color = T.text, fontSize = 14.sp)
                        Text("${list.size} " + tr("apps", "uygulama") + (listFile(ctx).takeIf { it.exists() }?.let { " · " + java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(it.lastModified())) } ?: ""), color = T.sub, fontSize = 12.sp)
                    }
                }
                Row(Modifier.fillMaxWidth().clickable { setOpen = false; badges = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("info", T.text, 22.dp); Text(tr("What the labels mean", "Etiketlerin anlamı"), Modifier.padding(start = 12.dp), color = T.text, fontSize = 14.sp)
                }
            }
        },
        confirmButton = { PButton(tr("Close", "Kapat")) { setOpen = false } },
    )
    if (badges) WinAlert(
        onDismissRequest = { badges = false },
        title = { Text(tr("Labels", "Etiketler"), color = T.text) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("Recommended" to tr("Safe to remove for everyone.", "Herkes için kaldırması güvenli."), "Advanced" to tr("Breaks a small feature someone may use.", "Birinin kullanabileceği küçük bir özelliği bozar."),
                "Expert" to tr("Breaks something important; know what it does first.", "Önemli bir şeyi bozar; önce ne işe yaradığını bil."), "Unsafe" to tr("The phone may stop starting.", "Telefon açılmayabilir."),
                "Unknown" to tr("Not in the list.", "Listede yok.")).forEach { (l, d) -> Column { LevelBadge(l); Text(d, color = T.text, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp)) } }
        } },
        confirmButton = { PButton(tr("Close", "Kapat")) { badges = false } },
    )
    presetName?.let { n ->
        WinAlert(
            onDismissRequest = { presetName = null },
            title = { Text(tr("New list", "Yeni liste") + " · ${picked.size}", color = T.text) },
            text = { com.umutk.pulse.PNameField(n, { presetName = it }, "", Modifier.fillMaxWidth()) },
            confirmButton = { PButton(tr("Save", "Kaydet")) { if (n.isNotBlank()) { presetList = presetList + DebloatPreset(n.trim(), picked.toList()); savePresets(ctx, presetList); presetName = null; presetsOpen = true } } },
            dismissButton = { PButton(tr("Cancel", "Vazgeç")) { presetName = null } },
        )
    }
    if (presetsOpen) {
        val clip = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        WinAlert(
            onDismissRequest = { presetsOpen = false },
            title = { Text(tr("Lists", "Listeler"), color = T.text) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                presetList.forEach { p ->
                    // a tap ticks the apps of the list that are on this phone; nothing is removed until the bin is pressed
                    Row(Modifier.fillMaxWidth().clickable { picked = picked + p.apps.filter { it in labels && it !in gone }; tab = "uninstall"; presetsOpen = false }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name, color = T.text, fontSize = 15.sp, maxLines = 1)
                            Text("${p.apps.count { it in labels && it !in gone }}/${p.apps.size} " + tr("apps", "uygulama"), color = T.sub, fontSize = 12.sp)
                        }
                        Box(Modifier.size(40.dp).clickable { clip.setPrimaryClip(android.content.ClipData.newPlainText(p.name, p.json().toString(2))); note = tr("Copied", "Kopyalandı") }, contentAlignment = Alignment.Center) { PIcon("copy", T.text, 20.dp) }
                        Box(Modifier.size(40.dp).clickable { presetList = presetList - p; savePresets(ctx, presetList) }, contentAlignment = Alignment.Center) { PIcon("delete", T.text, 20.dp) }
                    }
                }
                if (picked.isNotEmpty()) Row(Modifier.fillMaxWidth().clickable { presetsOpen = false; presetName = "" }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("add", T.accent, 22.dp); Text(tr("From the ticked apps", "İşaretli uygulamalardan") + " (${picked.size})", Modifier.padding(start = 12.dp), color = T.text, fontSize = 14.sp)
                }
                Row(Modifier.fillMaxWidth().clickable {
                    val p = presetOf(runCatching { clip.primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString() }.getOrNull().orEmpty())
                    if (p == null) { note = tr("No list on the clipboard", "Panoda liste yok"); presetsOpen = false } else { presetList = presetList + p; savePresets(ctx, presetList) }
                }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("clipboard", T.accent, 22.dp); Text(tr("From the clipboard", "Panodan"), Modifier.padding(start = 12.dp), color = T.text, fontSize = 14.sp)
                }
            } },
            confirmButton = { PButton(tr("Close", "Kapat")) { presetsOpen = false } },
        )
    }

    if (filterOpen) WinAlert(
        onDismissRequest = { filterOpen = false },
        title = { Text(tr("Filter", "Süzgeç"), color = T.text) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("User" to tr("User", "Kullanıcı"), "System" to tr("System", "Sistem"), "Any" to tr("Any", "Hepsi")).forEach { (r, n) -> PChip(scope0 == r, n) { scope0 = r } }
                }
                Text(tr("Sort", "Sırala"), color = T.sub, fontSize = 11.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("safety" to tr("Safety", "Güvenlik"), "name" to tr("Name", "Ad"), "size" to tr("Size", "Boyut")).forEach { (k, n) -> PChip(sortBy == k, n) { sortBy = k } }
                    PChip(sortDown, if (sortDown) "↓" else "↑") { sortDown = !sortDown }
                }
                // colour code: the removal level, in Canta's colours
                Text(tr("Colour", "Renk"), color = T.sub, fontSize = 11.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SAFETY_ORDER.map { if (it == "Unknown") "Unclassified" else it }.distinct().forEach { l ->
                        FilterPill(l, badgeColor(l), l in levels) { levels = if (l in levels) levels - l else levels + l }
                    }
                }
                val kinds = list.values.map { it.list }.filter { it.isNotBlank() }.distinct().sorted()
                if (kinds.isNotEmpty()) {
                    Text(tr("Maker", "Üretici"), color = T.sub, fontSize = 11.sp)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        kinds.forEach { k -> FilterPill(k, Look.accent, k in flags) { flags = if (k in flags) flags - k else flags + k } }
                    }
                }
            }
        },
        confirmButton = { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PButton(tr("Tick all", "Hepsini işaretle")) { picked = picked + candidates.filter { allowUnsafe || safetyOf(list[it]?.removal.orEmpty()) != "Unsafe" }; filterOpen = false }
            PButton(tr("OK", "Tamam")) { filterOpen = false }
        } },
        dismissButton = { PButton(tr("Reset", "Sıfırla")) { scope0 = "Any"; levels = emptySet(); flags = emptySet() } },
    )

    askSecure?.let { apps ->
        val one = apps.singleOrNull()?.second
        val name = one?.let { labels[it] ?: it } ?: tr("${apps.size} apps", "${apps.size} uygulama")
        WinAlert(
            onDismissRequest = { askSecure = null },
            title = { Text(tr("Remove $name from Secure Folder?", "$name Güvenli Klasör'den kaldırılsın mı?"), color = T.text) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                if (one != null) { LevelBadge(safetyOf(list[one]?.removal.orEmpty())); Text(list[one]?.description.orEmpty(), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp)) }
                else Text(apps.joinToString("\n") { labels[it.second] ?: it.second }.take(600), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
                Text(tr("Only Secure Folder's copy goes, with its data there.", "Yalnız Güvenli Klasör'deki kopyası, oradaki verisiyle birlikte gider."), color = T.sub, fontSize = 13.sp)
                FactoryRow(apps.any { it.second in updated }, everywhere = true)
            } },
            confirmButton = { PButton(tr("Remove", "Kaldır"), danger = true) { askSecure = null; operateSecure(apps, false, factory) } },
            dismissButton = { PButton(tr("Cancel", "Vazgeç")) { askSecure = null } },
            warn = true,
        )
    }

    ask?.let { pkg ->
        val info = list[pkg]
        WinAlert(
            onDismissRequest = { ask = null },
            title = { Text(tr("Remove ${labels[pkg] ?: pkg}?", "${labels[pkg] ?: pkg} kaldırılsın mı?"), color = T.text) },
            text = { Column { LevelBadge(safetyOf(info?.removal.orEmpty())); Text(info?.description.orEmpty(), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)); FactoryRow(pkg in updated) } },
            confirmButton = { PButton(tr("Remove", "Kaldır"), danger = true) { ask = null; operate(listOf(pkg), false, factory) } },
            dismissButton = { PButton(tr("Cancel", "Vazgeç")) { ask = null } },
            warn = true,
        )
    }

    val filtered = scope0 != "Any" || levels.isNotEmpty() || flags.isNotEmpty()
    val enter = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, androidx.compose.animation.core.tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = enter.value; translationY = (1f - enter.value) * 48.dp.toPx() }) {
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = T.text) }
                Box(Modifier.weight(1f)) { PHead("Debloat", if (data == null) "…" else tr("${candidates.size} installed · ${removedShown.size} removed", "${candidates.size} yüklü · ${removedShown.size} kaldırılmış"), guide = "debloat") }
                // the filter: a long line over a short one
                IconButton(onClick = { presetsOpen = true }) { PIcon("listView", T.text, 22.dp) }
                IconButton(onClick = { setOpen = true }) { PIcon("settings", T.text, 22.dp) }
                if (tab == "uninstall") IconButton(onClick = { filterOpen = true }) { Icon(Icons.Filled.FilterList, "Filter", tint = if (filtered) Look.accent else T.text) }
            }
        }
        // what was done last: it draws in to one thin line after a while, and the line gives it back
        if (note.isNotEmpty()) item(key = "note") {
            var open by remember(note) { mutableStateOf(true) }
            LaunchedEffect(note, busy, open) { if (!busy && open) { kotlinx.coroutines.delay(5_000); open = false } }
            Box(Modifier.fillMaxWidth().clickable { open = !open }.animateContentSize()) {
                if (open) Text(note, color = Look.accent, fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp))
                else Box(Modifier.fillMaxWidth().padding(vertical = 10.dp)) { Box(Modifier.fillMaxWidth().height(2.dp).background(Look.accent.copy(alpha = .55f))) }
            }
        }
        item {
            // left: uninstall, right: reinstall (the removed apps)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PChip(tab == "uninstall", tr("Installed", "Yüklü")) { tab = "uninstall" }
                PChip(tab == "reinstall", tr("Removed", "Kaldırılmış")) { tab = "reinstall" }
                if (secure.isNotEmpty()) PChip(tab == "secure", tr("Secure Folder", "Güvenli Klasör")) { tab = "secure" }
            }
        }
        item {
            // search field: name or package, filters the list below
            Row(Modifier.fillMaxWidth().border(1.dp, T.line, RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("search", T.sub, 18.dp)
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text(tr("Search apps", "Uygulama ara"), color = T.sub, fontSize = 14.sp)
                    BasicTextField(query, { query = it }, singleLine = true, textStyle = TextStyle(color = T.text, fontSize = 14.sp), modifier = Modifier.fillMaxWidth())
                }
            }
        }
        if (data == null) item { Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) { androidx.compose.material3.CircularProgressIndicator(color = Look.accent) } }
        else if (list.isEmpty()) item { Text(tr("No list yet.", "Liste henüz yok."), color = T.sub, fontSize = 13.sp) }

        if (tab == "secure") {
            // the other side of the phone: its own copies of the apps, removed there and put back there without touching the ones out here
            val there = secureApps
            if (there == null) item { Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) { androidx.compose.material3.CircularProgressIndicator(color = Look.accent) } }
            else if (there.isEmpty()) item { Text(tr("Secure Folder did not let its apps be read: it needs root.", "Güvenli Klasör uygulamalarını okutmadı: root gerekiyor."), color = T.sub, fontSize = 13.sp) }
            else {
                item(key = "s_which") { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PChip(!goneOpen, tr("Installed", "Yüklü") + " ${there.size}") { goneOpen = false; pickS = emptySet() }
                    PChip(goneOpen, tr("Removed", "Kaldırılmış") + " ${secureGone.size}") { goneOpen = true; pickS = emptySet() }
                } }
                val shown = if (goneOpen) secureGone else there.sortedBy { (labels[it.second] ?: it.second).lowercase() }
                items(shown.filter { matchesQuery(it.second, labels, query) }, key = { "s_" + it.first + "_" + it.second }) { app ->
                    val (user, pkg) = app
                    val info = list[pkg]
                    PCard(Modifier.fillMaxWidth().clickable { detailUser = user; detail = pkg }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(pkg, 36.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(labels[pkg] ?: pkg, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                LevelBadge(safetyOf(info?.removal.orEmpty()))
                                if (!info?.description.isNullOrBlank()) Text(info!!.description, color = T.sub, fontSize = 12.sp, maxLines = 3,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                            }
                            if (goneOpen) Box(Modifier.size(40.dp).clickable(enabled = !busy) { operateSecure(listOf(app), true) }, contentAlignment = Alignment.Center) { BackGlyph(T.accent, 22.dp) }
                            PCheck(app in pickS, {
                                if (app in pickS) pickS = pickS - app
                                else if (!goneOpen && !allowUnsafe && safetyOf(info?.removal.orEmpty()) == "Unsafe") note = tr("Unsafe apps are not ticked (Settings)", "Güvensiz uygulamalar işaretlenmez (Ayarlar)")
                                else pickS = pickS + app
                            })
                        }
                    }
                }
            }
        } else if (tab == "uninstall") {
            items(candidates.distinct(), key = { it }) { pkg ->
                val info = list[pkg]
                val level = safetyOf(info?.removal.orEmpty())
                val sel = pkg in picked
                PCard(Modifier.fillMaxWidth().clickable { detailUser = 0; detail = pkg }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(pkg, 36.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            // the name on its own line, then the tags under it, then what the app is: a long name never pushes the tags out
                            Text(labels[pkg] ?: pkg, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                LevelBadge(level)
                                if (pkg in off) Text(tr("Off", "Kapalı"), color = T.sub, fontSize = 9.sp, maxLines = 1, softWrap = false, modifier = Modifier.border(1.dp, T.line, RoundedCornerShape(50)).padding(horizontal = 6.dp, vertical = 1.dp))
                                // how much space the app takes (its app files, plus its data when usage access is given)
                                val size by androidx.compose.runtime.produceState(sizes[pkg] ?: -1L, pkg) { if (value < 0) value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { appSizeOf(ctx, pkg) }.also { sizes[pkg] = it } }
                                if (size > 0) Text(sizeText(size), color = T.text, fontSize = 10.sp, maxLines = 1, softWrap = false,
                                    modifier = Modifier.border(1.dp, T.line, RoundedCornerShape(50)).padding(horizontal = 6.dp, vertical = 1.dp))
                                if (!info?.list.isNullOrBlank()) Text(info!!.list, color = T.sub, fontSize = 9.sp, maxLines = 1, softWrap = false,
                                    modifier = Modifier.border(1.dp, T.line, RoundedCornerShape(50)).padding(horizontal = 6.dp, vertical = 1.dp))
                            }
                            // what the app is, from the Universal Debloater list (the text Canta shows)
                            if (!info?.description.isNullOrBlank()) Text(info!!.description, color = T.sub, fontSize = 12.sp, maxLines = 3,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                        }
                        // the box to tick; the delete button for all ticked apps shows at the bottom right
                        PCheck(sel, { tick(pkg) })
                    }
                }
            }
        } else {
            if (removedShown.isEmpty()) item { Text(tr("Nothing removed.", "Kaldırılmış uygulama yok."), color = T.sub, fontSize = 13.sp) }
            if (removedShown.isNotEmpty()) item(key = "r_sort") { Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("sort", T.sub, 18.dp)
                listOf("size" to tr("Size", "Boyut"), "update" to tr("Updates", "Güncelleme"), "name" to tr("Name", "Ad"), "date" to tr("Removed", "Kaldırılma")).forEach { (k, n) -> PChip(backBy == k, n) { backBy = k; backDown = k != "name"; opt.edit().putString("debloat_back_by", k).putBoolean("debloat_back_down", backDown).apply() } }
                PChip(backDown, if (backDown) "↓" else "↑") { backDown = !backDown; opt.edit().putBoolean("debloat_back_down", backDown).apply() }
            } }
            val shown = removedShown.filter { matchesQuery(it, labels, query) }.let { l -> val name = { p: String -> labels[p]?.lowercase() ?: p }
                when (backBy) { "name" -> l.sortedBy(name); "date" -> l; "update" -> l.sortedWith(compareBy<String>({ goneSize[it]?.update ?: 0L }, { goneSize[it]?.system ?: 0L })); else -> l.sortedWith(compareBy<String>({ goneSize[it]?.free ?: 0L }, { goneSize[it]?.system ?: 0L })) } }.let { if (backDown) it.reversed() else it }
            items(shown, key = { "r_$it" }) { pkg ->
                PCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(pkg, 36.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(labels[pkg] ?: pkg, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Text(pkg, color = T.sub, fontSize = 11.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                LevelBadge(safetyOf(list[pkg]?.removal.orEmpty()))
                                // what can be free again: the update still on the phone and the data left behind; the copy in the phone's system only when there is neither
                                @Composable fun Tag(t: String, c: Color, l: Color) = Text(t, color = c, fontSize = 10.sp, maxLines = 1, softWrap = false, modifier = Modifier.border(1.dp, l, RoundedCornerShape(50)).padding(horizontal = 6.dp, vertical = 1.dp))
                                goneSize[pkg]?.let { g -> if (g.update > 0) Tag(tr("Update ", "Güncelleme ") + sizeText(g.update), T.accent, T.accent); if (g.data > 0) Tag(tr("Data ", "Veri ") + sizeText(g.data), T.text, T.line); if (g.free == 0L && g.system > 0) Tag(tr("System ", "Sistem ") + sizeText(g.system), T.sub, T.line) }
                            }
                        }
                        // held: back to the factory version, and it stays removed
                        Box(Modifier.size(40.dp).combinedClickable(enabled = !busy, onLongClick = { askReset(listOf(pkg)) }) { act(pkg, true) }, contentAlignment = Alignment.Center) { BackGlyph(T.accent, 22.dp) }
                        PCheck(pkg in back, { back = if (pkg in back) back - pkg else back + pkg })
                    }
                }
            }
        }
        item { Spacer(Modifier.size(88.dp)) }
    }
    // the fast scroll thumb on the right edge: drag it to run through a long list at once
    FastScroller(listState, Look.accent, Modifier.align(Alignment.CenterEnd))
    if (pickS.isNotEmpty() && tab == "secure") {
        val fab = Look.accent
        Row(Modifier.align(Alignment.BottomEnd).padding(16.dp).background(fab, RoundedCornerShape(50)).clickable(enabled = !busy) { if (goneOpen) operateSecure(pickS.toList(), true) else { factory = false; askSecure = pickS.toList() } }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (goneOpen) BackGlyph(onAccent(fab), 22.dp) else PIcon("delete", onAccent(fab), 22.dp); Spacer(Modifier.width(8.dp)); Text("${pickS.size}", color = onAccent(fab), fontSize = 15.sp)
        }
    }
    if (back.isNotEmpty() && tab == "reinstall") {
        val fab = Look.accent
        Row(Modifier.align(Alignment.BottomEnd).padding(16.dp).background(fab, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).combinedClickable(enabled = !busy, onLongClick = { askReset(back.toList()) }) { askBack = true }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            BackGlyph(onAccent(fab), 22.dp); Spacer(Modifier.width(8.dp)); Text("${back.size}" + back.sumOf { goneSize[it]?.free ?: 0L }.let { if (it > 0) " · " + sizeText(it) else "" }, color = onAccent(fab), fontSize = 15.sp)
        }
    }
    // the ticked removed ones to the factory version, over the button that brings them back
    if (tab == "reinstall" && back.any { it in updated || (goneSize[it]?.data ?: 0L) > 0 }) Box(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 76.dp).size(50.dp).background(Look.accent, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).clickable(enabled = !busy) { askReset(back.toList()) }, contentAlignment = Alignment.Center) {
        PIcon("history", onAccent(Look.accent), 22.dp)
    }
    // the ticked ones to the factory version without removing them, beside the bin
    if (tab == "uninstall" && picked.any { it in updated }) Box(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 76.dp).size(50.dp).background(Look.accent, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).clickable(enabled = !busy) { askReset(picked.toList()) }, contentAlignment = Alignment.Center) {
        BackGlyph(onAccent(Look.accent), 22.dp)
    }
    if (picked.isNotEmpty() && tab == "uninstall") {
        val fab = Look.accent
        Row(Modifier.align(Alignment.BottomEnd).padding(16.dp).background(fab, RoundedCornerShape(50)).clickable(enabled = !busy) { factory = false; askBatch = true }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("delete", onAccent(fab), 22.dp)
            Spacer(Modifier.width(8.dp))
            Text("${picked.size}", color = onAccent(fab), fontSize = 15.sp)
        }
    }
    }
}

/** The numbers of the users that are a Secure Folder (Samsung names them so, and starts them at 150). */
private fun secureUsers(): List<Int> = runCatching {
    Regex("UserInfo\\{(\\d+):([^:}]*):").findAll(Shell.run("pm list users")).mapNotNull { m -> val id = m.groupValues[1].toInt(); val name = m.groupValues[2]
        id.takeIf { it != 0 && (it >= 150 || name.contains("Secure", true) || name.contains("Güvenli", true) || name.contains("Knox", true)) } }.toList()
}.getOrDefault(emptyList())

private const val PREF_SECURE_GONE = "debloat_secure_removed"
private fun secureRemoved(ctx: Context): List<String> = ctx.getSharedPreferences("p", Context.MODE_PRIVATE).getString(PREF_SECURE_GONE, "").orEmpty().split('\n').filter { it.isNotBlank() }
private fun saveSecureRemoved(ctx: Context, l: List<String>) { ctx.getSharedPreferences("p", Context.MODE_PRIVATE).edit().putString(PREF_SECURE_GONE, l.joinToString("\n")).apply() }

private fun pkgsOf(args: String): Set<String> = Regex("(?m)^package:([A-Za-z0-9_.]+)").findAll(Shell.run("pm list packages $args")).map { it.groupValues[1] }.toSet()

/** What is installed in the Secure Folders [users], and what could be put there: the ones Pulse removed (last one first), then the phone's own apps that are not in it. */
private fun secureLists(ctx: Context, users: List<Int>): Pair<List<Pair<Int, String>>, List<Pair<Int, String>>> {
    val here = ArrayList<Pair<Int, String>>(); val gone = ArrayList<Pair<Int, String>>(); val mine = secureRemoved(ctx).reversed()
    val out = if (users.isEmpty()) emptySet() else pkgsOf("--user 0")
    for (u in users) {
        val inside = pkgsOf("--user $u"); if (inside.isEmpty()) continue
        val system = pkgsOf("-s -u --user $u")
        val own = mine.filter { it.startsWith("$u ") }.map { it.substringAfter(' ') }.filter { it !in inside && (it in system || it in out) }
        inside.mapTo(here) { u to it }; (own + (system - inside - own.toSet()).sorted()).mapTo(gone) { u to it }
    }
    return here to gone
}

/** Takes [pkg] out of the Secure Folder [user]; with [reset] the app goes back to the version the phone came with first. Null when it worked. */
private fun secureRemove(ctx: Context, user: Int, pkg: String, reset: Boolean): String? {
    // one that could not be reset stays, and says so: the box asked for both
    if (reset) toFactory(ctx, pkg)?.let { return it }
    val out = Shell.run("pm uninstall --user $user $pkg")
    if (!out.contains("Success")) return out.trim().take(120).ifEmpty { tr("Not removed", "Kaldırılamadı") }
    val k = "$user $pkg"; saveSecureRemoved(ctx, secureRemoved(ctx) - k + k)
    return null
}

private fun secureRestore(ctx: Context, user: Int, pkg: String): String? {
    val out = Shell.run("cmd package install-existing --user $user $pkg")
    if (!out.contains("installed for user")) return out.trim().take(120).ifEmpty { tr("Not reinstalled", "Geri yüklenemedi") }
    saveSecureRemoved(ctx, secureRemoved(ctx) - "$user $pkg")
    return null
}

/** A filter choice with its colour dot; picked ones get an edge in that colour. */
@Composable
private fun FilterPill(label: String, dot: Color, on: Boolean, onClick: () -> Unit) {
    Row(Modifier.border(if (on) 2.dp else 1.dp, if (on) dot else T.line, RoundedCornerShape(50)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(dot, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(label, color = T.text, fontSize = 13.sp, maxLines = 1)
    }
}

/** The search box: an empty query shows everything, otherwise the name or the package must contain it. */
private fun matchesQuery(pkg: String, labels: Map<String, String>, query: String): Boolean =
    query.isBlank() || (labels[pkg] ?: pkg).contains(query, ignoreCase = true) || pkg.contains(query, ignoreCase = true)

/** The space [pkg] takes: app + data + cache from the system's storage stats when usage access is given, else the size of its app files (APK and splits). */
internal fun appSizeOf(ctx: Context, pkg: String): Long {
    if (android.os.Build.VERSION.SDK_INT >= 26) runCatching {
        val ssm = ctx.getSystemService(Context.STORAGE_STATS_SERVICE) as android.app.usage.StorageStatsManager
        val st = ssm.queryStatsForPackage(android.os.storage.StorageManager.UUID_DEFAULT, pkg, android.os.Process.myUserHandle())
        // the data has the cache in it already; an app's copy in the phone's own system is not in the app's part, so it is added
        val ai = ctx.packageManager.getApplicationInfo(pkg, android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES)
        val own = if (ai.sourceDir.orEmpty().startsWith("/data/")) 0L else (listOfNotNull(ai.sourceDir) + ai.splitSourceDirs.orEmpty()).sumOf { File(it).length() }
        val n = st.appBytes + st.dataBytes + own
        if (n > 0) return n
    }
    return runCatching {
        // a hidden app (Game Hub, pm hide) is only found with MATCH_UNINSTALLED_PACKAGES
        val ai = ctx.packageManager.getApplicationInfo(pkg, android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES)
        (listOfNotNull(ai.sourceDir) + ai.splitSourceDirs.orEmpty()).sumOf { File(it).length() }
    }.getOrDefault(0L)
}

private fun sizeText(b: Long): String = when {
    b >= 1L shl 30 -> "%.1f GB".format(b / 1073741824.0)
    b >= 1L shl 20 -> "%.0f MB".format(b / 1048576.0)
    else -> "%d KB".format((b / 1024).coerceAtLeast(1))
}


/** What the list says about one app, for its App info page: how safe it is to remove, and the text about it. Blocking. */
internal fun debloatInfo(ctx: Context, pkg: String): Pair<String, String> = debloatList(ctx)[pkg].let { safetyOf(it?.removal.orEmpty()) to it?.description.orEmpty() }

/** Removes a system app for this user, remembered so the Debloat page can bring it back. Null when it worked, else what to tell. Blocking. */
internal fun debloatRemove(ctx: Context, pkg: String): String? {
    val p = com.umutk.pulse.extras.blackout.Privilege
    if (p.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) runCatching { p.detect() }
    if (p.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) return tr("Needs root or Shizuku", "Root ya da Shizuku gerekir")
    removeOne(ctx, pkg, system = true, factory = false)?.let { return it }
    saveRemoved(ctx, (removedOf(ctx) - pkg) + pkg)
    return null
}
