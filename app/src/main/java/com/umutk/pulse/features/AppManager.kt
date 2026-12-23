package com.umutk.pulse.features

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.collectIsPressedAsState
import com.umutk.pulse.WinAlert
import androidx.compose.material3.TextButton
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.AppIcon
import com.umutk.pulse.Extra
import com.umutk.pulse.Look
import com.umutk.pulse.PCard
import com.umutk.pulse.PButton
import com.umutk.pulse.PChip
import com.umutk.pulse.PField
import com.umutk.pulse.PHead
import com.umutk.pulse.PRadio
import com.umutk.pulse.PSwitch
import com.umutk.pulse.tr
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.onAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class AmShow(val en: String, val tur: String, val icon: String) {
    ALL("All apps", "Tüm uygulamalar", "folder"), USER("User apps", "Kullanıcı uygulamaları", "filetypes"),
    SYSTEM("System apps", "Sistem uygulamaları", "disk"), DISABLED("Disabled", "Devre dışı", "delete"),
    FROZEN("Frozen / suspended", "Dondurulmuş", "pause"), RUNNING("Running", "Çalışan", "run"),
    UPDATED_SYS("Updated system apps", "Güncellenmiş sistem uygulamaları", "download"),
    RECENT_INSTALL("Recently installed", "Yeni yüklenen", "newfolder"), RECENT_UPDATE("Recently updated", "Yeni güncellenen", "refresh"),
    RESTRICTED("Battery limit", "Pil kısıtlı", "performance"), MODULES("Xposed modules", "Xposed modülleri", "table"),
}

private enum class AmSource(val en: String, val tur: String) {
    ANY("Any source", "Her kaynak"), PLAY("Play Store", "Play Store"), SIDELOAD("Sideloaded", "Harici yükleme"), PULSE("Installed by Pulse", "Pulse ile yüklenen"),
}

private enum class AmSort(val en: String, val tur: String, val icon: String) {
    NAME("Name", "Ad", "rename"), SIZE("Size", "Boyut", "disk"), INSTALLED("Install date", "Yükleme tarihi", "download"),
    UPDATED("Update date", "Güncelleme tarihi", "refresh"), LAST_USED("Last used", "Son kullanım", "info"), PKG("Package name", "Paket adı", "table"),
}

private const val RECENT_MS = 7L * 24 * 60 * 60 * 1000

private class AmRow(
    val pkg: String,
    val label: String,
    val version: String,
    val sizeBytes: Long,
    val installed: Long,
    val updated: Long,
    val frozen: Boolean,
    val running: Boolean,
    val updatedSystem: Boolean,
    val installer: String?,
    val lastUsed: Long?,
    val system: Boolean,
    val disabled: Boolean,
    val restricted: Boolean,
    val module: Boolean,
    /** Hidden by Game Hub (pm hide): the phone's list leaves it out, so it is shown from Game Hub's own record. */
    val hidden: Boolean = false,
)

// Background-run app op: anything other than ALLOWED means the system restricts it.
private const val RUN_ANY_IN_BACKGROUND = "android:run_any_in_background"
private const val ONE_YEAR_MS = 365L * 24 * 60 * 60 * 1000

/**
 * The size of an app hidden with pm hide (Game Hub), which the normal list cannot see: its APK files (base and splits) found through the "uninstalled" flag, as the Files
 * app reads them; when they cannot be read, the system's storage figure for the app's uid. 0 only when neither is there.
 */
private fun hiddenSize(ctx: Context, pkg: String): Long {
    val pm = ctx.packageManager
    @Suppress("DEPRECATION")
    val ai = runCatching { pm.getApplicationInfo(pkg, PackageManager.MATCH_UNINSTALLED_PACKAGES or PackageManager.MATCH_DISABLED_COMPONENTS) }.getOrNull() ?: return 0L
    val apk = (listOfNotNull(ai.sourceDir) + ai.splitSourceDirs.orEmpty()).sumOf { runCatching { File(it).length() }.getOrDefault(0L) }
    if (apk > 0L || android.os.Build.VERSION.SDK_INT < 26) return apk
    return runCatching {
        val ssm = ctx.getSystemService(android.app.usage.StorageStatsManager::class.java)
        ssm.queryStatsForUid(ai.storageUuid, ai.uid).appBytes
    }.getOrElse {
        runCatching {
            ctx.getSystemService(android.app.usage.StorageStatsManager::class.java)
                .queryStatsForPackage(ai.storageUuid, pkg, android.os.Process.myUserHandle()).appBytes
        }.getOrDefault(0L)
    }
}

/** Loads every installed app with the fields the list needs. Runs on IO. */
private fun loadAmRows(ctx: Context): List<AmRow> {
    val pm = ctx.packageManager
    val lastUsed = if (Extra.usageGranted(ctx)) lastUsedByPackage(ctx) else emptyMap()
    val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val listed = pm.getInstalledPackages(PackageManager.GET_META_DATA)
    val names = listed.map { it.packageName }.toHashSet()
    // the apps Game Hub hid with pm hide are missing from the list above: they are added from Game Hub's record, so they stay visible here
    val gameHub = ctx.getSharedPreferences("gamehub", Context.MODE_PRIVATE)
    // Termux and the like are never hidden: one that got hidden is shown again instead of being listed as hidden
    com.umutk.pulse.extras.gamehub.unhideTools(ctx)
    val hiddenRows = (gameHub.getStringSet("hidden", emptySet()) ?: emptySet()).filter { it !in names && it !in com.umutk.pulse.extras.gamehub.NEVER_HIDE }.map { pkg ->
        AmRow(pkg = pkg, label = gameHub.getString("name_$pkg", null) ?: pkg, version = "", sizeBytes = hiddenSize(ctx, pkg), installed = 0L, updated = 0L,
            frozen = false, running = false, updatedSystem = false, installer = null, lastUsed = lastUsed[pkg], system = false, disabled = false,
            restricted = false, module = false, hidden = true)
    }
    // apps hidden outside Pulse (pm hide from a shell or another tool): the system lists them with the "uninstalled" flag; user apps only (a system app removed for this user is not one)
    val known = hiddenRows.map { it.pkg }.toSet()
    val outside = runCatching {
        @Suppress("DEPRECATION")
        pm.getInstalledApplications(PackageManager.MATCH_UNINSTALLED_PACKAGES)
            .filter { ai -> ai.packageName != ctx.packageName && ai.packageName !in names && ai.packageName !in known && (ai.flags and 0x00800000) != 0 && (ai.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .map { ai -> AmRow(pkg = ai.packageName, label = runCatching { pm.getApplicationLabel(ai).toString() }.getOrDefault(ai.packageName), version = "", sizeBytes = hiddenSize(ctx, ai.packageName),
                installed = 0L, updated = 0L, frozen = false, running = false, updatedSystem = false, installer = null, lastUsed = lastUsed[ai.packageName], system = false, disabled = false,
                restricted = false, module = false, hidden = true) }
    }.getOrDefault(emptyList())
    return listed.mapNotNull { p ->
        // extra modules from the Extra Apps store stay out of the app list
        if (com.umutk.pulse.extras.store.StoreInstaller.isStoreInstalled(ctx, p.packageName)) return@mapNotNull null
        val ai = p.applicationInfo ?: return@mapNotNull null
        AmRow(
            pkg = p.packageName,
            label = ai.loadLabel(pm).toString(),
            version = p.versionName.orEmpty(),
            // APK size, same measure the existing Apps page uses.
            sizeBytes = File(ai.sourceDir).length(),
            installed = p.firstInstallTime,
            updated = p.lastUpdateTime,
            frozen = ai.flags and ApplicationInfo.FLAG_SUSPENDED != 0,
            running = ai.flags and ApplicationInfo.FLAG_STOPPED == 0,
            updatedSystem = ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0,
            installer = runCatching { if (android.os.Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(p.packageName).installingPackageName else @Suppress("DEPRECATION") pm.getInstallerPackageName(p.packageName) }.getOrNull(),
            lastUsed = lastUsed[p.packageName],
            system = ai.flags and ApplicationInfo.FLAG_SYSTEM != 0,
            disabled = !ai.enabled,
            restricted = isRestrictedInBackground(ops, ai),
            module = isXposedModule(ai),
        )
    }.plus(hiddenRows).plus(outside)
}

/** Reads the app list in the background a little after Pulse starts, so the App manager opens with the list already there and the saved filter and sort apply to it at once (no empty page while it loads). */
fun prewarmAppManager(ctx: Context) {
    if (AmKept.rows != null) return
    val rows = runCatching { loadAmRows(ctx.applicationContext) }.getOrNull() ?: return
    if (AmKept.rows == null) AmKept.rows = rows
}

private fun lastUsedByPackage(ctx: Context): Map<String, Long> {
    val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    val now = System.currentTimeMillis()
    return usm.queryUsageStats(UsageStatsManager.INTERVAL_BEST, now - ONE_YEAR_MS, now)
        .filter { it.lastTimeUsed > 0 }
        .groupBy { it.packageName }
        .mapValues { (_, stats) -> stats.maxOf { it.lastTimeUsed } }
}

private fun isRestrictedInBackground(ops: AppOpsManager, ai: ApplicationInfo): Boolean {
    val mode = runCatching {
        @Suppress("DEPRECATION")
        ops.checkOpNoThrow(RUN_ANY_IN_BACKGROUND, ai.uid, ai.packageName)
    }.getOrDefault(AppOpsManager.MODE_ALLOWED)
    return mode != AppOpsManager.MODE_ALLOWED
}

private fun AmRow.matches(show: AmShow, now: Long): Boolean = when (show) {
    AmShow.ALL -> true
    AmShow.USER -> !system
    AmShow.SYSTEM -> system
    AmShow.DISABLED -> disabled
    AmShow.FROZEN -> frozen
    AmShow.RUNNING -> running
    AmShow.UPDATED_SYS -> updatedSystem
    AmShow.RECENT_INSTALL -> now - installed < RECENT_MS
    AmShow.RECENT_UPDATE -> now - updated < RECENT_MS && updated > installed
    AmShow.RESTRICTED -> restricted
    AmShow.MODULES -> module
}

private fun AmRow.fromSource(src: AmSource): Boolean = when (src) {
    AmSource.ANY -> true
    AmSource.PLAY -> installer == "com.android.vending"
    AmSource.SIDELOAD -> installer != "com.android.vending" && !system
    AmSource.PULSE -> installer == "com.umutk.pulse"
}

private fun comparatorFor(sort: AmSort): Comparator<AmRow> = when (sort) {
    AmSort.NAME -> compareBy<AmRow> { it.label.lowercase() }
    AmSort.SIZE -> compareBy { it.sizeBytes }
    AmSort.INSTALLED -> compareBy { it.installed }
    AmSort.UPDATED -> compareBy { it.updated }
    AmSort.LAST_USED -> compareBy<AmRow> { it.lastUsed ?: -1L }
    AmSort.PKG -> compareBy<AmRow> { it.pkg }
}

// survives leaving for the detail page; filter and sort also persist in prefs "p" (query never does)
/** The Apps page's search, filters and place: they stay while an app is opened or removed, and are emptied when another page of Pulse is opened or Pulse starts anew. */
object AppsSearch { fun clear() { AmKept.leave() } }

private object AmKept {
    var rows: List<AmRow>? = null
    var query = ""
    var show = AmShow.ALL
    var source = AmSource.ANY
    var sort = AmSort.NAME
    var asc = true
    var showSystem = true
    var showDisabled = true
    var hidePulse = false
    private var loaded = false
    var index = 0
    var offset = 0

    fun load(ctx: Context) {
        if (loaded) return
        loaded = true
        val sp = ctx.getSharedPreferences("p", Context.MODE_PRIVATE)
        pin = sp.getBoolean("am_pin", false)
        if (!pin) return
        show = runCatching { AmShow.valueOf(sp.getString("am_show", "")!!) }.getOrDefault(AmShow.ALL)
        source = runCatching { AmSource.valueOf(sp.getString("am_source", "")!!) }.getOrDefault(AmSource.ANY)
        sort = runCatching { AmSort.valueOf(sp.getString("am_sort", "")!!) }.getOrDefault(AmSort.NAME)
        asc = sp.getBoolean("am_asc", true)
        showSystem = sp.getBoolean("am_sys", true)
        showDisabled = sp.getBoolean("am_dis", true)
        hidePulse = sp.getBoolean("am_hide", false)
    }

    /** The filters outlive leaving the page only while "Keep filter" is on. */
    var pin = false
    fun leave() {
        query = ""; index = 0; offset = 0
        if (!pin) { show = AmShow.ALL; source = AmSource.ANY; sort = AmSort.NAME; asc = true; showSystem = true; showDisabled = true; hidePulse = false }
    }
    fun setPin(ctx: Context, on: Boolean) { pin = on; ctx.getSharedPreferences("p", Context.MODE_PRIVATE).edit().putBoolean("am_pin", on).apply() }

    fun save(ctx: Context) {
        ctx.getSharedPreferences("p", Context.MODE_PRIVATE).edit()
            .putString("am_show", show.name).putString("am_source", source.name).putString("am_sort", sort.name)
            .putBoolean("am_asc", asc).putBoolean("am_sys", showSystem).putBoolean("am_dis", showDisabled).putBoolean("am_hide", hidePulse).apply()
    }
}

/** One big comfortable row of the filter panel. */
@Composable
private fun AmRowItem(icon: String, label: String, onClick: () -> Unit, trailing: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        AmIc(icon, T.sub, 20.dp)
        Spacer(Modifier.width(12.dp))
        Text(label, color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** A group of the filter: its name and what is chosen; its choices open under it. */
@Composable
private fun AmSection(title: String, chosen: String, content: @Composable () -> Unit) {
    var open by rememberSaveable(title) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Look.accent, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(chosen, color = T.sub, fontSize = 12.sp, maxLines = 1)
        Spacer(Modifier.width(8.dp))
        AmIc(if (open) "up" else "down", T.sub, 16.dp)
    }
    if (open) content()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppManagerScreen(onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    remember { AmKept.load(ctx); 0 }
    // back from an app's page (or from removing it) the list is where it was
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(AmKept.index, AmKept.offset)
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { AmKept.index = listState.firstVisibleItemIndex; AmKept.offset = listState.firstVisibleItemScrollOffset } }
    var pinFilter by remember { mutableStateOf(AmKept.pin) }
    var rows by remember { mutableStateOf(AmKept.rows) }
    // the search stays while an app's page is opened and closed; another page, or a fresh start of Pulse, clears it (AppsSearch.clear)
    var query by remember { mutableStateOf(AmKept.query) }
    var show by remember { mutableStateOf(AmKept.show) }
    var source by remember { mutableStateOf(AmKept.source) }
    var sort by remember { mutableStateOf(AmKept.sort) }
    var asc by remember { mutableStateOf(AmKept.asc) }
    var showSystem by remember { mutableStateOf(AmKept.showSystem) }
    var showDisabled by remember { mutableStateOf(AmKept.showDisabled) }
    var hidePulse by remember { mutableStateOf(AmKept.hidePulse) }
    SideEffect {
        AmKept.rows = rows; AmKept.query = query; AmKept.show = show; AmKept.source = source; AmKept.sort = sort
        AmKept.asc = asc; AmKept.showSystem = showSystem; AmKept.showDisabled = showDisabled; AmKept.hidePulse = hidePulse
    }
    LaunchedEffect(show, source, sort, asc, showSystem, showDisabled, hidePulse) { AmKept.save(ctx) }
    val active = show != AmShow.ALL || source != AmSource.ANY || sort != AmSort.NAME || !asc || !showSystem || !showDisabled || hidePulse
    fun reset() { show = AmShow.ALL; source = AmSource.ANY; sort = AmSort.NAME; asc = true; showSystem = true; showDisabled = true; hidePulse = false }
    var filterOpen by remember { mutableStateOf(false) }
    var debloat by remember { mutableStateOf(false) }
    var sleepPage by remember { mutableStateOf(false) }
    var defaults by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // a long press picks apps; once something is picked a tap picks too
    var picked by remember { mutableStateOf(setOf<String>()) }
    var note by remember { mutableStateOf("") }
    var extracting by remember { mutableStateOf(false) }

    // the descriptions of what each app is live in Debloat, not here
    LaunchedEffect(Unit) { rows = withContext(Dispatchers.IO) { loadAmRows(ctx) } }

    val all = rows.orEmpty()
    val shown = remember(rows, query, show, source, sort, asc, showSystem, showDisabled, hidePulse) {
        val now = System.currentTimeMillis()
        all.filter { a ->
            a.matches(show, now) && a.fromSource(source) &&
                (show == AmShow.SYSTEM || show == AmShow.UPDATED_SYS || showSystem || !a.system) &&
                (show == AmShow.DISABLED || showDisabled || !a.disabled) &&
                !(hidePulse && a.pkg == "com.umutk.pulse") &&
                (query.isBlank() || a.label.contains(query, true) || a.pkg.contains(query, true))
        }.let { list ->
            // Recent (installed / updated): the newest first, whatever the sort says, unless a sort other than the default name order was chosen
            val byName = sort == AmSort.NAME && asc
            when {
                show == AmShow.RECENT_INSTALL && byName -> list.sortedByDescending { it.installed }
                show == AmShow.RECENT_UPDATE && byName -> list.sortedByDescending { it.updated }
                else -> list.sortedWith(comparatorFor(sort).let { if (asc) it else it.reversed() })
            }
        }
    }

    // the debloater opens over this list (its own screen, with Back)
    // the debloater's list and names are read ahead, so its button opens the page at once
    androidx.compose.runtime.LaunchedEffect(Unit) { kotlinx.coroutines.delay(400); kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { warmDebloat(ctx) } } }
    if (debloat) {
        DebloatScreen { debloat = false }
        return
    }
    if (sleepPage) {
        DeepSleepScreen { sleepPage = false }
        return
    }
    // the default apps (roles and "always open with") open over this list too
    if (defaults) {
        DefaultAppsScreen { defaults = false }
        return
    }

    if (filterOpen) WinAlert(
        onDismissRequest = { filterOpen = false },
        title = { Text(tr("Filter", "Filtre"), color = T.text) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                AmSection(tr("Show", "Göster"), tr(show.en, show.tur)) {
                    AmShow.entries.forEach { m -> AmRowItem(m.icon, tr(m.en, m.tur), { show = m }) { PRadio(show == m) { show = m } } }
                }
                AmSection(tr("Source", "Kaynak"), tr(source.en, source.tur)) {
                    AmSource.entries.forEach { m -> AmRowItem("download", tr(m.en, m.tur), { source = m }) { PRadio(source == m) { source = m } } }
                }
                AmSection(tr("Sort by", "Sırala"), tr(sort.en, sort.tur)) {
                    AmSort.entries.forEach { m -> AmRowItem(m.icon, tr(m.en, m.tur), { sort = m }) { PRadio(sort == m) { sort = m } } }
                    AmRowItem(if (asc) "up" else "down", if (asc) tr("Ascending", "Artan") else tr("Descending", "Azalan"), { asc = !asc }) { PSwitch(asc, { asc = it }) }
                }
                AmSection(tr("Options", "Seçenekler"), "") {
                    AmRowItem("disk", tr("Show system apps", "Sistem uygulamalarını göster"), { showSystem = !showSystem }) { PSwitch(showSystem, { showSystem = it }) }
                    AmRowItem("delete", tr("Show disabled", "Devre dışıları göster"), { showDisabled = !showDisabled }) { PSwitch(showDisabled, { showDisabled = it }) }
                    AmRowItem("view", tr("Hide Pulse", "Pulse'u gizle"), { hidePulse = !hidePulse }) { PSwitch(hidePulse, { hidePulse = it }) }
                    AmRowItem("pin", tr("Keep filter", "Filtreyi koru"), { pinFilter = !pinFilter; AmKept.setPin(ctx, pinFilter) }) { PSwitch(pinFilter, { pinFilter = it; AmKept.setPin(ctx, it) }) }
                    // Play Store links: Pulse takes them (root or Shizuku sets the system's "open supported links" for it)
                    var playLinks by remember { mutableStateOf(ctx.getSharedPreferences("am", android.content.Context.MODE_PRIVATE).getBoolean("playLinks", false)) }
                    val setPlay = { on: Boolean ->
                        Thread {
                            val ok = com.umutk.pulse.features.PlayLinks.take(ctx.packageName, on)
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                if (ok) { playLinks = on; ctx.getSharedPreferences("am", android.content.Context.MODE_PRIVATE).edit().putBoolean("playLinks", on).apply() }
                                android.widget.Toast.makeText(ctx, if (ok) tr(if (on) "Pulse takes Play Store links" else "Play Store takes its links again", if (on) "Play Store linklerini Pulse alıyor" else "Play Store linkleri geri aldı") else tr("Needs root or Shizuku (Android 12 or newer)", "Root veya Shizuku gerekir (Android 12 ve üstü)"), android.widget.Toast.LENGTH_LONG).show()
                            }
                        }.start()
                    }
                    AmRowItem("download", tr("Play Store links open in Pulse", "Play Store linkleri Pulse'ta açılsın"), { setPlay(!playLinks) }) { PSwitch(playLinks, { setPlay(it) }) }
                }
            }
        },
        confirmButton = { PButton(tr("Apply", "Uygula")) { filterOpen = false } },
        dismissButton = { PButton(tr("Reset", "Sıfırla")) { reset() } },
        // a solid window: the see-through glass let the list behind read through the choices
        containerColor = if (T.id == "amoled") androidx.compose.ui.graphics.Color.Black else T.panel.copy(alpha = 1f),
    )

    Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            PHead("App manager", if (rows == null) "Loading" else "${shown.size} / ${all.size}")
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                // one filter button: filter, sort and the order, all with icons, in a dialog
                Box(Modifier.size(40.dp).clickable { filterOpen = true }, contentAlignment = Alignment.Center) {
                    AmIc("filter", if (active) Look.accent else T.text, 22.dp)
                    if (active) Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(8.dp).clip(RoundedCornerShape(50)).background(Look.accent))
                }
                if (active) {
                    val sum = listOfNotNull(
                        tr(show.en, show.tur).takeIf { show != AmShow.ALL },
                        tr(source.en, source.tur).takeIf { source != AmSource.ANY },
                        "${tr(sort.en, sort.tur)} ${if (asc) "As" else "Ds"}".takeIf { sort != AmSort.NAME || !asc },
                    ).joinToString(" · ").ifBlank { tr("Options", "Seçenekler") }
                    Row(Modifier.weight(1f, fill = false).clickable { reset() }.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(sum, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(4.dp))
                        AmIc("close", T.sub, 14.dp)
                    }
                }
                Spacer(Modifier.weight(1f))
                // default apps: every role and "always open with" choice, changed here
                Row(Modifier.padding(end = 6.dp).border(1.dp, T.line, RoundedCornerShape(50)).clickable { defaults = true }.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    AmIc("apps", T.text, 16.dp)
                }
                // deep sleep for the system apps that cannot go (Samsung's and Google's extras)
                Row(Modifier.padding(end = 6.dp).border(1.dp, T.line, RoundedCornerShape(50)).clickable { sleepPage = true }.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    AmIc("sleep", T.text, 16.dp)
                }
                // the one button on the right opens the debloater (Recommended and Advanced system apps)
                val press = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val down by press.collectIsPressedAsState()
                val pop by androidx.compose.animation.core.animateFloatAsState(if (down) .82f else 1f, androidx.compose.animation.core.spring(dampingRatio = .45f, stiffness = 500f), label = "debloat")
                Row(Modifier.graphicsLayer { scaleX = pop; scaleY = pop }.border(1.dp, T.line, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).clickable(press, androidx.compose.foundation.LocalIndication.current) { debloat = true }.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    AmIc("delete", T.text, 16.dp)
                }
            }
            // Recent / All / User / System are in the filter ("Show"), not a row of their own
            if (picked.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(36.dp).clickable { picked = emptySet() }, contentAlignment = Alignment.Center) { AmIc("close", T.sub, 20.dp) }
                Text("${picked.size}", color = T.text, fontSize = 14.sp)
                Spacer(Modifier.weight(1f))
                PButton(tr("Select all", "Hepsini seç"), compact = true) { picked = shown.map { it.pkg }.toSet() }
                PButton(if (extracting) tr("Extracting...", "Çıkarılıyor...") else tr("Extract APKs", "APK'ları çıkar"), compact = true) {
                    if (extracting) return@PButton
                    val list = picked.toList(); extracting = true; note = ""
                    scope.launch {
                        var ok = 0
                        withContext(Dispatchers.IO) { list.forEach { pkg -> if (extractApp(ctx, pkg).startsWith("Saved")) ok++ } }
                        extracting = false
                        note = tr("$ok of ${list.size} apps extracted to ${ApkExtract.path(ctx)}", "${list.size} uygulamanın $ok tanesi çıkarıldı: ${ApkExtract.path(ctx)}")
                        picked = emptySet()
                    }
                }
            }
            if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PField(query, { query = it }, tr("Search", "Ara"), Modifier.weight(1f)) // the field has its own ×
            }
        }
        items(shown, key = { it.pkg }) { a ->
            // a tap opens the app's details (or picks it once something is picked); a long press picks
            val on = a.pkg in picked
            PCard(Modifier.combinedClickable(onClick = {
                    if (picked.isNotEmpty()) picked = if (on) picked - a.pkg else picked + a.pkg
                    // a hidden app has no page of its own on the phone: a tap shows it again (through Game Hub's own way: root or Shizuku)
                    // a hidden app opens its page too (activities, uninstall); uninstalling shows it again first
                    else onOpen(a.pkg)
                },
                onLongClick = { picked = if (on) picked - a.pkg else picked + a.pkg }).then(if (on) Modifier.border(2.dp, Look.accent, RoundedCornerShape(10.dp)) else Modifier)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(a.pkg, 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(a.label, color = T.text, fontSize = 14.sp, maxLines = 1)
                            if (a.module) { Spacer(Modifier.width(6.dp)); ModuleBadge() }
                        }
                        val tags = listOfNotNull(
                            a.version.ifBlank { null },
                            "%.1f MB".format(a.sizeBytes / 1048576f),
                            "Disabled".takeIf { a.disabled },
                            "Restricted".takeIf { a.restricted },
                            tr("Hidden by Game Hub", "Game Hub'da gizli").takeIf { a.hidden },
                        )
                        Text(tags.joinToString(" · "), color = T.sub, fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }
    }
    FastScroller(listState, Look.accent, Modifier.align(Alignment.CenterEnd))
    }
}

/** The App manager's icons: Fluent glyphs (the per-look icon only where Fluent has none). */
@Composable
private fun AmIc(k: String, tint: androidx.compose.ui.graphics.Color, size: androidx.compose.ui.unit.Dp) {
    if (com.umutk.pulse.FluentPaths.map.containsKey(k)) com.umutk.pulse.extras.gamehub.FluentIcon(k, tint, size) else com.umutk.pulse.PIcon(k, tint, size)
}
