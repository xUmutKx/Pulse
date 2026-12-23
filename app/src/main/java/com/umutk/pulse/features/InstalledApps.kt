package com.umutk.pulse.features

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.drawable.toBitmap
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import com.umutk.pulse.pageGutter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class AppEntry(val pkg: String, val name: String, val bytes: Long, val hidden: Boolean, val system: Boolean = false)

/** The last measured list, in memory and on the phone: the page opens with it at once and the fresh one takes its place when it is ready. */
internal object AppsKept {
    @Volatile private var mem: List<AppEntry>? = null
    private fun file(c: Context) = File(c.cacheDir, "apps_sizes.tsv")
    fun get(c: Context): List<AppEntry>? = mem ?: runCatching {
        file(c).takeIf { it.isFile }?.readLines()?.mapNotNull { l -> val p = l.split('\t'); if (p.size != 4) null else AppEntry(p[0], p[1], p[2].toLong(), 'h' in p[3], 's' in p[3]) }?.takeIf { it.isNotEmpty() }
    }.getOrNull().also { if (it != null) mem = it }
    fun put(c: Context, l: List<AppEntry>) {
        if (l.isEmpty()) return
        mem = l.sortedByDescending { it.bytes }
        runCatching { file(c).writeText(mem!!.joinToString("\n") { "${it.pkg}\t${it.name.replace('\t', ' ').replace('\n', ' ')}\t${it.bytes}\t${if (it.hidden) "h" else ""}${if (it.system) "s" else ""}" }) }
    }
}

/** Root has been looked for once in this run (a phone without it is not asked again on every measure). */
@Volatile private var rootLooked = false

/**
 * Every app's size on the disk, by package, measured with root in one `du` run (empty without root). Shizuku's shell cannot read the apps' private folders, so it is not used here.
 * New layout /data/app/~~x==/pkg-y==, old layout /data/app/pkg-1; then /data/data, /data/user_de/0 and the app's folders in Android/data and Android/obb.
 */
internal fun rootAppSizes(): Map<String, Long> {
    if (!com.umutk.pulse.BuildConfig.ROOT_ALLOWED) return emptyMap()
    val S = com.umutk.pulse.Shell
    if (S.root != true) {
        if (rootLooked) return emptyMap()
        rootLooked = true
        if (!runCatching { S.detectRoot() }.getOrDefault(false)) return emptyMap()
    }
    val text = runCatching {
        S.runRoot("renice -n 19 -p \$\$ >/dev/null 2>&1; du -sk /data/app/*/* /data/app/*-* /data/data/* /data/user_de/0/* /data/media/0/Android/data/* /data/media/0/Android/obb/* 2>/dev/null", S.rootMode)
    }.getOrDefault("")
    val out = HashMap<String, Long>()
    val seen = HashSet<String>()
    for (line in text.lineSequence()) {
        val t = line.indexOfFirst { it == '\t' || it == ' ' }
        if (t <= 0) continue
        val kb = line.substring(0, t).trim().toLongOrNull() ?: continue
        val path = line.substring(t + 1).trim().trimEnd('/')
        if (!seen.add(path)) continue
        val segs = path.split('/').filter { it.isNotEmpty() }
        val pkg = when {
            segs.size >= 2 && segs[0] == "data" && segs[1] == "app" -> segs.last().substringBefore('-')
            else -> segs.lastOrNull() ?: continue
        }
        if (pkg.isEmpty() || '.' !in pkg) continue
        out[pkg] = (out[pkg] ?: 0L) + kb * 1024
    }
    return out
}

/**
 * Every app of the phone with its size. With the usage access the size includes each app's data. Apps hidden with `pm hide`
 * (or removed for this user with their data kept) are not in the normal list, so they are read with the "uninstalled too" flag; their size, which the
 * system will not give, comes from their folders through root or Shizuku (program, data, OBB and media).
 */
fun measureApps(ctx: Context): List<AppEntry> = measureNow(ctx).also { AppsKept.put(ctx, it) }

private fun measureNow(ctx: Context): List<AppEntry> {
    val pm = ctx.packageManager
    @Suppress("DEPRECATION")
    val all = runCatching { pm.getInstalledApplications(android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES) }.getOrDefault(emptyList())
    val apps = all.ifEmpty { runCatching { pm.getInstalledApplications(0) }.getOrDefault(emptyList()) }
    val visible = runCatching { pm.getInstalledApplications(0).map { it.packageName }.toSet() }.getOrDefault(emptySet())
    val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as? android.app.AppOpsManager
    @Suppress("DEPRECATION")
    val usage = ops?.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), ctx.packageName) == android.app.AppOpsManager.MODE_ALLOWED
    val ssm = if (android.os.Build.VERSION.SDK_INT >= 26) ctx.getSystemService(Context.STORAGE_STATS_SERVICE) as? android.app.usage.StorageStatsManager else null
    fun apkBytes(a: android.content.pm.ApplicationInfo): Long {
        var n = a.sourceDir?.let { File(it).length() } ?: 0L
        a.splitSourceDirs?.forEach { n += File(it).length() }
        return n
    }
    // with root every app is measured on the disk itself, like a disk-usage app: program, data, device data, its folders in Android/data and Android/obb.
    // One du for all of them; it does not need the usage access and it sees the hidden apps too
    val byRoot = rootAppSizes()
    val out = ArrayList<AppEntry>()
    fun label(a: android.content.pm.ApplicationInfo) = runCatching { pm.getApplicationLabel(a).toString() }.getOrDefault(a.packageName)
    val hidden = ArrayList<android.content.pm.ApplicationInfo>()
    for (a in apps) {
        val st = if (usage && ssm != null && a.packageName in visible) runCatching {
            ssm.queryStatsForPackage(android.os.storage.StorageManager.UUID_DEFAULT, a.packageName, android.os.Process.myUserHandle())
        }.getOrNull() else null
        val rb = byRoot[a.packageName]
        if (rb != null && rb > 0L) { out += AppEntry(a.packageName, label(a), maxOf(rb, apkBytes(a)), a.packageName !in visible, (a.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0); continue }
        if (a.packageName !in visible) {
            // only apps of the user count as hidden (a system app removed for this user is not a game hidden by hand), and at most 30 are measured by the shell
            if ((a.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0 && hidden.size < 30) hidden += a
            continue
        }
        out += AppEntry(a.packageName, label(a), maxOf(if (st != null) st.appBytes + st.dataBytes + st.cacheBytes else 0L, apkBytes(a)), false, (a.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0)
    }
    // games hidden in Game Hub that the package list does not return at all: counted too, by their folders
    val known = out.map { it.pkg }.toSet() + hidden.map { it.packageName }
    if (byRoot.isNotEmpty()) {
        // games hidden in Game Hub that the package list does not return: their folders were measured in the same run
        val gh0 = ctx.getSharedPreferences("gamehub", Context.MODE_PRIVATE)
        (gh0.getStringSet("hidden", emptySet()) ?: emptySet()).filter { it !in known && (byRoot[it] ?: 0L) > 0L }
            .forEach { k -> out += AppEntry(k, gh0.getString("name_$k", null) ?: k, byRoot[k] ?: 0L, true) }
        return out
    }
    val gh = ctx.getSharedPreferences("gamehub", Context.MODE_PRIVATE)
    val extra = (gh.getStringSet("hidden", emptySet()) ?: emptySet()).filter { it !in known }
    // the hidden ones: their folders measured with root or Shizuku (one run for all of them), else only their program files
    if (hidden.isNotEmpty() || extra.isNotEmpty()) {
        val P = com.umutk.pulse.extras.blackout.Privilege
        if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) runCatching { P.detect() }
        val sized = if (P.mode != com.umutk.pulse.extras.blackout.Privilege.Mode.None) runCatching {
            val script = (hidden.map { it.packageName } + extra).joinToString("; ") { k ->
                "echo \"$k \$(du -sk /data/app/*/$k-* /data/app/$k-* /data/data/$k /data/user_de/0/$k /storage/emulated/0/Android/data/$k /storage/emulated/0/Android/obb/$k /storage/emulated/0/Android/media/$k 2>/dev/null | awk '{ if (!seen[\$2]++) s += \$1 } END { print s * 1024 }')\""
            }
            P.run("renice -n 19 -p \$\$ >/dev/null 2>&1; " + script).text.lines().mapNotNull { l -> l.trim().split(' ').takeIf { it.size == 2 }?.let { it[0] to (it[1].toDoubleOrNull()?.toLong() ?: 0L) } }.toMap()
        }.getOrDefault(emptyMap()) else emptyMap()
        for (a in hidden) out += AppEntry(a.packageName, label(a), maxOf(sized[a.packageName] ?: 0L, apkBytes(a)), true)
        for (k in extra) out += AppEntry(k, gh.getString("name_$k", null) ?: k, sized[k] ?: 0L, true)
    }
    return out
}


/**
 * The apps of the phone, biggest first: the installed ones and the hidden ones (`pm hide`, or removed with their data kept), each with its size. A tap opens its details;
 * a long press starts a pick, and the bin uninstalls the picked apps (system apps cannot be picked). With root or Shizuku the apps go at once, hidden ones too
 * (they are shown again first, as a hidden app cannot be uninstalled); without them the system asks about each app in turn.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun InstalledAppsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var open by remember { mutableStateOf<String?>(null) }
    var reload by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var picked by remember { mutableStateOf(setOf<String>()) }
    var ask by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    // without root or Shizuku: the apps wait here and the system's own question is asked for each, one after the other
    var queue by remember { mutableStateOf(listOf<String>()) }
    // back from the system's uninstall screen or the app's settings: the list is measured again, so a removed app leaves it
    val owner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner) {
        var away = false
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_STOP) away = true
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME && away) { away = false; reload++ }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    val apps by produceState<List<AppEntry>?>(AppsKept.get(ctx), reload) { value = withContext(Dispatchers.IO) { measureApps(ctx).sortedByDescending { it.bytes } } }
    val next = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { _ ->
        queue = queue.drop(1)
        if (queue.isEmpty()) reload++
    }
    androidx.compose.runtime.LaunchedEffect(queue) {
        queue.firstOrNull()?.let { pkg -> runCatching { next.launch(AppUninstall.systemIntent(ctx, pkg)) }.onFailure { queue = queue.drop(1) } }
    }
    BackHandler { if (open != null) open = null else if (picked.isNotEmpty()) picked = emptySet() else onBack() }
    open?.let { AppDetailsScreen(it) { open = null; reload++ }; return }
    val selecting = picked.isNotEmpty()
    // root or Shizuku: system apps can be picked and removed too (for this user, or switched off when the system refuses)
    val P = com.umutk.pulse.extras.blackout.Privilege
    var power by remember { mutableStateOf(P.mode != com.umutk.pulse.extras.blackout.Privilege.Mode.None) }
    androidx.compose.runtime.LaunchedEffect(Unit) { power = withContext(Dispatchers.IO) { if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) runCatching { P.detect() }; P.mode != com.umutk.pulse.extras.blackout.Privilege.Mode.None } }
    fun pickable(a: AppEntry) = !a.system || power
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (selecting) {
                Box(Modifier.size(44.dp).clickable { picked = emptySet() }, contentAlignment = Alignment.Center) { PIcon("close", T.text, 22.dp) }
                val total = apps.orEmpty().filter { it.pkg in picked }.sumOf { it.bytes }
                Text("${picked.size} · " + humanSize(total), color = T.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                // the caches of the picked apps (like SD Maid's app cleaner): with root the cache folders are emptied, with Shizuku or root the system trims them; the apps and their data stay
                Box(Modifier.size(44.dp).clickable {
                    val chosen = picked.toList()
                    scope.launch {
                        note = withContext(Dispatchers.IO) { clearAppCaches(chosen) }
                        reload++
                    }
                }, contentAlignment = Alignment.Center) { PIcon("clean", T.text, 24.dp) }
                // a little gap, then the bin alone at the right end (apart from the other actions, so it is not hit by mistake)
                Spacer(Modifier.width(12.dp))
                Box(Modifier.size(44.dp).clickable { ask = true }, contentAlignment = Alignment.Center) { PIcon("delete", Color(0xFFE5484D), 24.dp) }
            } else {
                Box(Modifier.size(44.dp).clickable { onBack() }, contentAlignment = Alignment.Center) { PIcon("chevron", T.text, 22.dp, Modifier.rotate(180f)) }
                Text(tr("Apps", "Uygulamalar") + (apps?.let { " · ${it.size}" } ?: ""), color = T.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                apps?.let { l -> Text(humanSize(l.sumOf { it.bytes }), color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(end = 10.dp)) }
            }
        }
        if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp))
        // search: the name or the package
        com.umutk.pulse.PField(query, { query = it }, tr("Search apps", "Uygulama ara"), Modifier.fillMaxWidth().padding(horizontal = pageGutter, vertical = 4.dp))
        val list = apps?.filter { query.isBlank() || it.name.contains(query.trim(), true) || it.pkg.contains(query.trim(), true) }
        if (list == null) com.umutk.pulse.Center(tr("Measuring…", "Ölçülüyor…"))
        else LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = pageGutter, vertical = 4.dp)) {
            items(list, key = { it.pkg }) { a ->
                val icon by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, a.pkg) {
                    value = withContext(Dispatchers.IO) { runCatching { ctx.packageManager.getApplicationInfo(a.pkg, android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES).loadIcon(ctx.packageManager).toBitmap(96, 96).asImageBitmap() }.getOrNull() }
                }
                val on = a.pkg in picked
                Row(
                    Modifier.fillMaxWidth().background(if (on) T.accent.copy(alpha = .18f) else androidx.compose.ui.graphics.Color.Transparent)
                        .combinedClickable(
                            onClick = { if (selecting) { if (pickable(a)) picked = if (on) picked - a.pkg else picked + a.pkg } else open = a.pkg },
                            onLongClick = { if (pickable(a)) picked = if (on) picked - a.pkg else picked + a.pkg },
                        ).padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    icon?.let { androidx.compose.foundation.Image(it, null, Modifier.size(40.dp)) } ?: Spacer(Modifier.size(40.dp))
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(a.name, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(a.pkg + if (a.system) " · " + tr("system", "sistem") else "", color = T.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (a.hidden) Box(Modifier.padding(end = 8.dp)) { PIcon("lock", T.accent, 16.dp) }
                    Text(humanSize(a.bytes), color = T.text, fontSize = 14.sp)
                    if (selecting && pickable(a)) Box(Modifier.padding(start = 8.dp)) { com.umutk.pulse.PCheck(on, { picked = if (on) picked - a.pkg else picked + a.pkg }) }
                }
            }
        }
    }
    if (ask) {
        val names = apps.orEmpty().filter { it.pkg in picked }
        val anySystem = names.any { it.system }
        // 0 uninstall (a system app: for this user), 1 uninstall for this user only (pm uninstall --user 0), 2 disable (pm disable-user)
        fun go(mode: Int) {
            ask = false
            val pkgs = names.map { it.pkg }
            val hiddenSet = names.filter { it.hidden }.map { it.pkg }.toSet()
            val sysSet = names.filter { it.system }.map { it.pkg }.toSet()
            picked = emptySet()
            scope.launch {
                val power = withContext(Dispatchers.IO) { if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) runCatching { P.detect() }; P.mode != com.umutk.pulse.extras.blackout.Privilege.Mode.None }
                if (!power) { note = ""; queue = pkgs.filter { it !in sysSet }; return@launch }
                note = if (mode == 2) tr("Disabling…", "Devre dışı bırakılıyor…") else tr("Uninstalling…", "Kaldırılıyor…")
                val res = withContext(Dispatchers.IO) {
                    pkgs.map { pkg -> pkg to when (mode) {
                        1 -> AppUninstall.removeForUser(pkg, pkg in hiddenSet)
                        2 -> AppUninstall.disable(pkg)
                        else -> AppUninstall.forceRemove(pkg, pkg in hiddenSet)
                    } }
                }
                val gone = res.count { it.second == AppUninstall.Result.REMOVED }
                val user = res.count { it.second == AppUninstall.Result.REMOVED_FOR_USER }
                val off = res.count { it.second == AppUninstall.Result.DISABLED }
                val failed = res.filter { it.second == AppUninstall.Result.FAILED }.map { (p, _) -> names.firstOrNull { it.pkg == p }?.name ?: p }
                note = listOfNotNull(
                    if (gone > 0) tr("$gone uninstalled", "$gone tanesi kaldırıldı") else null,
                    if (user > 0) tr("$user removed for this user", "$user tanesi bu kullanıcıdan kaldırıldı") else null,
                    if (off > 0) tr("$off disabled", "$off tanesi devre dışı") else null,
                    if (failed.isNotEmpty()) tr("failed: ", "olmadı: ") + failed.joinToString(", ") else null,
                ).joinToString(" · ")
                reload++
            }
        }
        com.umutk.pulse.WinAlert(
            onDismissRequest = { ask = false },
            title = { Text(tr("Uninstall ${names.size} apps?", "${names.size} uygulama kaldırılsın mı?"), fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(names.take(8).joinToString("\n") { it.name + if (it.system) " · " + tr("system", "sistem") else "" } + if (names.size > 8) "\n…" else "", fontSize = 13.sp)
                    // system apps: removing them for this user or switching them off are two separate choices
                    if (anySystem && power) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.umutk.pulse.PButton(tr("Uninstall for this user", "Bu kullanıcı için kaldır"), Modifier.weight(1f), compact = true) { go(1) }
                        com.umutk.pulse.PButton(tr("Disable", "Devre dışı bırak"), Modifier.weight(1f), compact = true) { go(2) }
                    }
                }
            },
            confirmButton = { com.umutk.pulse.PButton(tr("Uninstall", "Kaldır"), danger = true) { go(0) } },
            dismissButton = { com.umutk.pulse.PButton(tr("Cancel", "İptal")) { ask = false } },
        )
    }
}

private fun humanSize(b: Long): String = when {
    b >= 1L shl 30 -> "%.1f GB".format(b / 1073741824.0)
    b >= 1L shl 20 -> "%.0f MB".format(b / 1048576.0)
    else -> "%d KB".format(b / 1024)
}


/** Empties the caches of [pkgs]: with root their cache folders (internal, device-protected, code cache and the one under Android/data) are deleted; else Shizuku's shell trims the caches of the system. Returns what to say. */
internal fun clearAppCaches(pkgs: List<String>): String {
    if (pkgs.isEmpty()) return ""
    if (com.umutk.pulse.Shell.root == true) {
        pkgs.filterNot { com.umutk.pulse.keepCache(it) }.forEach { p ->
            com.umutk.pulse.Shell.runRoot("rm -rf /data/data/$p/cache/* /data/data/$p/code_cache/* /data/user_de/0/$p/cache/* /data/user_de/0/$p/code_cache/* /sdcard/Android/data/$p/cache/* /storage/emulated/0/Android/data/$p/cache/* 2>/dev/null")
        }
        return com.umutk.pulse.tr("Caches emptied for ${pkgs.size} apps", "${pkgs.size} uygulamanın önbelleği boşaltıldı")
    }
    if (com.umutk.pulse.Shell.shizukuOk()) {
        runCatching { com.umutk.pulse.Shell.run("pm trim-caches 9999999999999") }
        return com.umutk.pulse.tr("The system trimmed the app caches", "Sistem uygulama önbelleklerini temizledi")
    }
    return com.umutk.pulse.tr("Needs root or Shizuku", "Root ya da Shizuku gerekli")
}
