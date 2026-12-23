package com.umutk.pulse.features

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.AppIcon
import com.umutk.pulse.Guard
import com.umutk.pulse.PButton
import com.umutk.pulse.PCheck
import com.umutk.pulse.PChip
import com.umutk.pulse.PIcon
import com.umutk.pulse.PLoader
import com.umutk.pulse.Shell
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.applock.CacheCleanService
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SERVICE = "com.umutk.pulse.applock.CacheCleanService"

private fun usable(): Long = android.os.Environment.getDataDirectory().usableSpace

private fun openAppSettings(ctx: Context, pkg: String) {
    runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private tailrec fun activityName(c: Context?): String? = when (c) { is android.app.Activity -> c.javaClass.name; is android.content.ContextWrapper -> activityName(c.baseContext); else -> null }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CacheCleanerContent(onBack: () -> Unit, startTab: Int) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ink = T.text; val sub = T.sub
    val tabs = listOf(tr("Apps", "Uygulamalar"), tr("Leftovers", "Artıklar"), tr("System", "Sistem"))
    var tab by remember { mutableStateOf(startTab) }
    var never by remember { mutableStateOf(false) }
    var data by remember { mutableStateOf<List<List<CleanRow>?>>(listOf(null, null, null)) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var confirm by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    var privileged by remember { mutableStateOf(Shell.root == true || Shell.shizukuOk()) }
    var usage by remember { mutableStateOf(AppLock.usageGranted(ctx)) }
    // what waits for the person to come back from a page of the phone's settings
    var waiting by remember { mutableStateOf<List<String>?>(null) }
    var before by remember { mutableStateOf<Long?>(null) }

    /** Reads everything again. The last result stays on the screen; with [before] set (something was cleaned) the old and the new size are told. */
    fun scan() {
        scope.launch {
            // the scan reads the data folders of the apps through root (as SD Maid's AppCleaner does): root is asked first and waited for
            withContext(Dispatchers.IO) { if (Shell.root == null) runCatching { Shell.detectRoot() } }
            privileged = Shell.root == true || Shell.shizukuOk()
            usage = AppLock.usageGranted(ctx)
            for (i in 0..2) {
                val r = withContext(Dispatchers.IO) {
                    runCatching { when (i) { 0 -> CleanerRules.appJunk(ctx); 1 -> CleanerRules.corpses(ctx); else -> CleanerRules.system(ctx) } }.getOrDefault(emptyList())
                }
                data = data.toMutableList().also { it[i] = r }
                if (i == 0) before?.let { old ->
                    before = null
                    val now = r.sumOf { it.shownSize }
                    result = if (now < old) tr("Freed ${Guard.gb(old - now)} · ${Guard.gb(old)} → ${Guard.gb(now)}", "${Guard.gb(old - now)} boşaltıldı · ${Guard.gb(old)} → ${Guard.gb(now)}")
                        else tr("Nothing was freed", "Hiçbir şey boşaltılmadı")
                }
            }
            val keys = data.flatMapIndexed { t, rows -> rows.orEmpty().map { "$t/${it.id}" } }.toSet()
            selected = selected intersect keys
        }
    }
    LaunchedEffect(Unit) { scan() }

    // the app-by-app cleaner runs in Pulse's main process: its progress comes as a message when this page is in another one
    var running by remember { mutableStateOf(CacheCleanService.running) }
    var status by remember { mutableStateOf(CacheCleanService.status.takeIf { CacheCleanService.running }.orEmpty()) }
    val rescan by rememberUpdatedState { selected = emptySet(); scan() }
    DisposableEffect(Unit) {
        val rx = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                val on = i.getBooleanExtra("running", false)
                status = i.getStringExtra("status").orEmpty()
                val ended = running && !on
                running = on
                if (ended) rescan()
            }
        }
        androidx.core.content.ContextCompat.registerReceiver(ctx, rx, IntentFilter(CacheCleanService.STATE), androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { runCatching { ctx.unregisterReceiver(rx) } }
    }

    val list = data[tab].orEmpty()
    // Selection keys carry the tab so a row id never clashes between categories.
    fun key(t: Int, r: CleanRow) = "$t/${r.id}"
    val chosen = list.filter { key(tab, it) in selected }
    val chosenBytes = chosen.sumOf { it.shownSize }

    // the phone's own "clear all app caches" (Android 11+, needs all-files access): it asks the person and does it
    val clearAll = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { rescan() }

    /** Without root or Shizuku only the phone itself can empty another app's own cache: its settings page is worked through app by app. */
    fun appByApp(pkgs: List<String>) {
        if (pkgs.isEmpty()) return
        before = before ?: data[0].orEmpty().sumOf { it.shownSize }
        if (CacheCleanService.start(ctx, pkgs, activityName(ctx))) { running = true; status = tr("Cleaning…", "Temizleniyor…"); return }
        if (pkgs.size == 1 || !CacheCleanService.exists(ctx)) { waiting = emptyList(); openAppSettings(ctx, pkgs.first()); return }
        // the service is switched on by Pulse when it can, else on the phone's accessibility page; the cleaning starts by itself once it is on
        waiting = pkgs
        result = tr("Waiting for \"Pulse · Cache cleaner\" in Accessibility", "Erişilebilirlik'te \"Pulse · Cache cleaner\" bekleniyor")
        A11yRepair.enableOrOpen(ctx, SERVICE)
    }
    com.umutk.pulse.LaunchedVisible(waiting) {
        val pkgs = waiting ?: return@LaunchedVisible
        if (pkgs.isEmpty()) {
            // a single app's settings page was opened: read again on the way back
            delay(1500); waiting = null; rescan(); return@LaunchedVisible
        }
        while (true) {
            if (CacheCleanService.isOn(ctx)) { delay(400); waiting = null; result = ""; appByApp(pkgs); break }
            delay(700)
        }
    }
    // usage access just given on the settings page: the sizes can be read now
    com.umutk.pulse.LaunchedVisible(Unit) { if (AppLock.usageGranted(ctx) != usage) rescan() }

    fun deleteChosen() {
        val targets = chosen.flatMap { it.items }
        val outOfReach = if (tab == 0 && !privileged) chosen.filter { it.items.isEmpty() }.mapNotNull { it.pkg } else emptyList()
        val everything = chosen.size == list.size
        val t = tab
        confirm = false
        scope.launch {
            busy = true; result = ""
            val listed = data[0].orEmpty().sumOf { it.shownSize }
            val free0 = withContext(Dispatchers.IO) { usable() }
            targets.forEachIndexed { i, f ->
                progress = i to targets.size
                withContext(Dispatchers.IO) { runCatching { CleanerRules.delete(ctx, f) } }
            }
            // the caches the system keeps for the apps (the part a folder delete cannot reach while an app holds it) are trimmed too
            // trimming empties every app's cache at once, so it is left out while anything is on the "never touch" list
            val listedNever = StorageCare.never(ctx).isNotEmpty()
            if (privileged && t == 0 && !listedNever) withContext(Dispatchers.IO) { runCatching { Shell.run("pm trim-caches 999G") } }
            progress = null; busy = false
            if (t == 0) before = listed
            else result = tr("Freed", "Boşaltılan") + " " + Guard.gb((withContext(Dispatchers.IO) { usable() } - free0).coerceAtLeast(0L))
            if (outOfReach.isNotEmpty()) {
                if (everything && !listedNever && Build.VERSION.SDK_INT >= 30 && android.os.Environment.isExternalStorageManager() &&
                    runCatching { clearAll.launch(Intent(android.os.storage.StorageManager.ACTION_CLEAR_APP_CACHE)) }.isSuccess) return@launch
                appByApp(outOfReach)
                return@launch
            }
            rescan()
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable(onClick = onBack), contentAlignment = Alignment.Center) { PIcon("back", ink, 22.dp) }
            Text(tr("Cache cleaner", "Önbellek temizleyici"), color = ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 8.dp))
            Box(Modifier.size(40.dp).clickable { never = true }, contentAlignment = Alignment.Center) { PIcon("shield", ink, 20.dp) }
            Box(Modifier.size(40.dp).clickable(enabled = !busy) { result = ""; data = listOf(null, null, null); scan() }, contentAlignment = Alignment.Center) { PIcon("refresh", ink, 20.dp) }
        }
        FlowRow(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            tabs.forEachIndexed { i, name ->
                val rows = data[i]
                PChip(tab == i, if (rows == null) name else "$name ${Guard.gb(rows.sumOf { it.shownSize })}") { tab = i }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(Guard.gb(list.sumOf { it.shownSize }), color = ink, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                Text(if (chosen.isEmpty()) "${list.size}" else "${chosen.size} / ${list.size} · ${Guard.gb(chosenBytes)}", color = sub, fontSize = 13.sp)
            }
            if (list.isNotEmpty() && !busy) {
                val all = chosen.size == list.size
                Text(tr("All", "Tümü"), color = ink, fontSize = 14.sp)
                PCheck(all, { on -> val keys = list.map { key(tab, it) }.toSet(); selected = if (on) selected + keys else selected - keys })
            }
        }
        FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (running) PButton(tr("Stop", "Durdur")) { CacheCleanService.stop(ctx) }
            else if (chosen.isNotEmpty() && !busy) PButton(tr("Clean", "Temizle") + " " + Guard.gb(chosenBytes)) { confirm = true }
            // the sizes of the other apps come from the system without root, which needs usage access
            if (tab == 0 && !privileged && !usage) PButton(tr("Allow usage access", "Kullanım erişimine izin ver")) {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
        }
        progress?.let { (done, total) ->
            Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                com.umutk.pulse.Busy(if (total == 0) 0f else done.toFloat() / total)
                Text("${done + 1} / $total", color = sub, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        val say = if (running) status else result
        if (say.isNotEmpty() && progress == null) Text(say, color = ink, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))

        when {
            data[tab] == null -> Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) { PLoader(Modifier.padding(end = 12.dp)); Text(tr("Scanning…", "Taranıyor…"), color = ink) }
            list.isEmpty() -> Text(tr("Nothing to clean", "Temizlenecek bir şey yok"), color = sub, fontSize = 15.sp, modifier = Modifier.padding(top = 16.dp))
            else -> LazyColumn(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                items(list, key = { key(tab, it) }) { row ->
                    val k = key(tab, row)
                    val checked = k in selected
                    fun flip() { selected = if (checked) selected - k else selected + k }
                    Row(Modifier.fillMaxWidth().clickable(enabled = !busy) { flip() }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        PCheck(checked, { flip() }, enabled = !busy)
                        if (row.pkg != null) AppIcon(row.pkg, 36.dp) else Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(row.title, color = ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(row.sub, color = sub, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Text(Guard.gb(row.shownSize), color = ink, fontSize = 13.sp)
                        // never touch this one again (an app's row, or the folders behind a system row)
                        Box(Modifier.padding(start = 4.dp).size(36.dp).clickable(enabled = !busy) {
                            if (row.pkg != null) StorageCare.addNever(ctx, "pkg:${row.pkg}") else row.items.forEach { StorageCare.addNever(ctx, it.path) }
                            selected = selected - k
                            data = data.map { rows -> rows?.filter { it.id != row.id } }
                        }, contentAlignment = Alignment.Center) { PIcon("shield", sub, 18.dp) }
                        if (tab == 0 && row.pkg != null) Box(Modifier.padding(start = 4.dp).size(36.dp).clickable { waiting = emptyList(); openAppSettings(ctx, row.pkg) }, contentAlignment = Alignment.Center) { PIcon("settings", sub, 18.dp) }
                    }
                }
            }
        }
    }

    if (never) NeverTouchDialog { never = false; result = ""; data = listOf(null, null, null); scan() }
    if (confirm) WinAlert(
        onDismissRequest = { confirm = false },
        title = { Text(tr("Clean", "Temizle")) },
        text = { Text("${chosen.size} · ${Guard.gb(chosenBytes)}" + if (tab == 0) "" else "\n" + tr("This cannot be undone.", "Bu geri alınamaz.")) },
        confirmButton = { PButton(tr("Clean", "Temizle")) { deleteChosen() } },
        dismissButton = { PButton(tr("Cancel", "Vazgeç")) { confirm = false } },
    )
}

/** Cache cleaner page: the caches of the apps, the folders left by removed ones, and the system's junk. */
@Composable
fun CacheCleanerScreen(onBack: () -> Unit, startTab: Int = 0) {
    CompositionLocalProvider(LocalContentColor provides T.text) { CacheCleanerContent(onBack, startTab) }
}
