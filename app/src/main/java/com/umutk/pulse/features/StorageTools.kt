package com.umutk.pulse.features

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date

/** The heading of a storage tool page: back, the name and, at the right, its own buttons. */
@Composable
internal fun ToolHead(title: String, back: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        ToolButton("back", onClick = back)
        Text(title, color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 4.dp))
        trailing()
    }
}

/** A round icon button of the storage tools, in the look's own icons. */
@Composable
internal fun ToolButton(icon: String, enabled: Boolean = true, size: Int = 44, onClick: () -> Unit) {
    Box(Modifier.size(size.dp).clip(RoundedCornerShape((size / 2).dp)).clickable(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) {
        FilesIc(icon, if (enabled) T.text else T.sub.copy(alpha = .4f), (size / 2).dp)
    }
}

/** What grew since the last measurement: the folders, how much more they hold now, and a way into each one. */
@Composable
fun GrowthScreen(root: File, back: () -> Unit, openDir: (File) -> Unit) {
    val ctx = LocalContext.current
    BackHandler { back() }
    LaunchedEffect(Unit) { if (StorageGrowth.dir == null) StorageGrowth.dir = ctx.filesDir }
    val taken by StorageScan.taken.collectAsState()
    val scanned by StorageScan.scanned.collectAsState()
    val snap by StorageScan.snap.collectAsState()
    var asked by remember { mutableIntStateOf(0) }
    val report by produceState<Pair<Boolean, StorageGrowth.Report?>>(false to null, taken, snap, asked) {
        value = withContext(Dispatchers.IO) {
            // the record is written right after the walk hands its result over
            kotlinx.coroutines.delay(600)
            true to StorageGrowth.report()
        }
    }
    val measuring = asked > 0 && snap == null
    Column(Modifier.fillMaxSize()) {
        ToolHead(tr("What grew", "Ne büyüdü"), back) { ToolButton("refresh", !measuring) { asked++; StorageScan.rescan(root) } }
        val r = report.second
        val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
        if (measuring) Column(Modifier.fillMaxWidth().padding(16.dp)) {
            com.umutk.pulse.Busy()
            Text(tr("Measuring… ${scanned.coerceAtLeast(0)} files", "Ölçülüyor… ${scanned.coerceAtLeast(0)} dosya"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
        }
        else if (!report.first) Text("…", color = T.sub, modifier = Modifier.padding(16.dp))
        else if (r == null) Text(tr("Two measurements are needed. Measure now, and again another day.", "İki ölçüm gerekiyor. Şimdi bir kez ölç, başka bir gün bir daha."),
            color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
        else {
            Text(fmt.format(Date(r.since)) + "  →  " + fmt.format(Date(r.until)), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            if (r.rows.isEmpty()) Text(tr("Nothing grew by more than 1 MB.", "1 MB'tan fazla büyüyen bir şey yok."), color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp)) {
                items(r.rows, key = { it.path }) { g ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(T.radius)).background(T.panel).clickable { openDir(File(g.path)) }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilesIc("folder", Look.accent, 22.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(File(g.path).name, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(g.path.removePrefix(root.path + "/"), color = T.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("+" + exSize(g.grew), color = T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(exSize(g.now), color = T.sub, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

/** The list the cleaners never touch: what is on it, taking one off, and adding a folder or an app by typing it. */
@Composable
fun NeverTouchDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var rev by remember { mutableIntStateOf(0) }
    var add by remember { mutableStateOf("") }
    val list = remember(rev) { StorageCare.never(ctx).sorted() }
    val top = remember { android.os.Environment.getExternalStorageDirectory().path }
    fun put() {
        val t = add.trim()
        if (t.isEmpty()) return
        // a full path, a folder of the storage ("DCIM/Trip") or an app's package name
        val entry = when {
            t.startsWith("/") -> t
            t.matches(Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+){2,}")) && !File(top, t).exists() -> "pkg:$t"
            else -> "$top/$t"
        }
        StorageCare.addNever(ctx, entry); add = ""; rev++
    }
    com.umutk.pulse.WinAlert(onDismissRequest = onDismiss, title = { Text(tr("Never touch", "Asla dokunma")) }, text = {
        Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.umutk.pulse.PField(add, { add = it }, tr("Folder or package name", "Klasör veya paket adı"), Modifier.weight(1f), icon = null, onDone = { put() })
                ToolButton("add") { put() }
            }
            list.forEach { e ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilesIc(if (e.startsWith("pkg:")) "apps" else "shield", T.sub, 18.dp)
                    Text(e.removePrefix("pkg:").removePrefix("$top/"), color = T.text, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                    ToolButton("close", size = 36) { StorageCare.removeNever(ctx, e); rev++ }
                }
            }
            if (list.isEmpty()) Text(tr("Nothing is listed.", "Listede bir şey yok."), color = T.sub, fontSize = 13.sp)
        }
    }, confirmButton = { com.umutk.pulse.PButton(tr("Close", "Kapat")) { onDismiss() } })
}

/** The Files settings of the storage tools and the housekeeping: each one has its switch. */
@Composable
fun StorageCareSettings(hit: (String) -> Boolean) {
    val ctx = LocalContext.current
    var rev by remember { mutableIntStateOf(0) }
    @Composable
    fun Sw(title: String, icon: String, key: String, desc: String? = null) {
        if (!hit(title)) return
        val v = remember(rev) { StorageCare.on(ctx, key) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilesIc(icon, T.text, 22.dp)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, color = T.text, fontSize = 15.sp)
                if (desc != null) Text(desc, color = T.sub, fontSize = 12.sp)
            }
            com.umutk.pulse.PSwitch(v, { StorageCare.setOn(ctx, key, it); rev++ })
        }
    }
    Sw(tr("Sweep Pulse's temporary files", "Pulse'un geçici dosyalarını temizle"), "clean", StorageCare.SWEEP, tr("Old working copies and thumbnails, once a day", "Eski çalışma kopyaları ve küçük resimler, günde bir"))
    Sw(tr("Low space notification", "Az yer bildirimi"), "bell", StorageCare.LOW_SPACE)
    val pct = remember(rev) { StorageCare.lowPercent(ctx) }
    var pick by remember { mutableStateOf(false) }
    if (StorageCare.on(ctx, StorageCare.LOW_SPACE).also { rev } && hit(tr("Tell me under", "Şunun altında bildir"))) Row(Modifier.fillMaxWidth().clickable { pick = true }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        FilesIc("disk", T.text, 22.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(tr("Tell me under", "Şunun altında bildir"), color = T.text, fontSize = 15.sp)
            Text(tr("$pct% free", "%$pct boş"), color = T.sub, fontSize = 12.sp)
        }
    }
    if (pick) com.umutk.pulse.WinAlert(onDismissRequest = { pick = false }, title = { Text(tr("Tell me under", "Şunun altında bildir")) }, text = {
        Column {
            listOf(5, 10, 15, 20).forEach { n ->
                Row(Modifier.fillMaxWidth().clickable { StorageCare.setLowPercent(ctx, n); rev++; pick = false }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    com.umutk.pulse.PRadio(pct == n) { StorageCare.setLowPercent(ctx, n); rev++; pick = false }
                    Text(tr("$n% free", "%$n boş"), color = T.text, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }, confirmButton = { com.umutk.pulse.PButton(tr("Close", "Kapat")) { pick = false } })
    var never by remember { mutableStateOf(false) }
    if (hit(tr("Never touch", "Asla dokunma"))) Row(Modifier.fillMaxWidth().clickable { never = true }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        FilesIc("shield", T.text, 22.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(tr("Never touch", "Asla dokunma"), color = T.text, fontSize = 15.sp)
            val n = remember(never) { StorageCare.never(ctx).size }
            Text(tr("$n items left out of cleaning", "$n öğe temizlik dışında"), color = T.sub, fontSize = 12.sp)
        }
    }
    if (never) NeverTouchDialog { never = false }
    Sw(tr("Leftovers of removed apps", "Kaldırılan uygulamaların artıkları"), "trash", StorageCare.LEFTOVERS)
    Sw(tr("What grew", "Ne büyüdü"), "sizes", StorageCare.GROWTH)
    Sw(tr("Similar and blurry photos", "Benzer ve bulanık fotoğraflar"), "image", StorageCare.PHOTOS)
    Sw(tr("Folder tabs", "Klasör sekmeleri"), "folder", StorageCare.TABS)
    Sw(tr("Two folders side by side", "Yan yana iki klasör"), "columns", StorageCare.DUAL)
    Sw(tr("Compare files and checksums", "Dosya karşılaştır ve doğrula"), "compare", StorageCare.VERIFY)
    if (com.umutk.pulse.BuildConfig.ROOT_ALLOWED) Sw(tr("File permissions (root)", "Dosya izinleri (root)"), "lock", StorageCare.CHMOD)
}

/** The folder tabs of Files: the open folders, kept across starts, and the one on screen. */
object FolderTabs {
    private fun sp(c: android.content.Context) = com.umutk.pulse.filesPrefs(c)
    fun read(c: android.content.Context): List<String> = sp(c).getString("ex_tabs", "").orEmpty().lines().filter { it.isNotBlank() && File(it).isDirectory }.take(12)
    fun index(c: android.content.Context): Int = sp(c).getInt("ex_tab_at", 0)
    fun write(c: android.content.Context, tabs: List<String>, at: Int) { sp(c).edit().putString("ex_tabs", tabs.joinToString("\n")).putInt("ex_tab_at", at).apply() }
}

/** The strip of open folders above the list. */
@Composable
internal fun FolderTabStrip(tabs: List<String>, at: Int, top: String, onPick: (Int) -> Unit, onClose: (Int) -> Unit, onNew: () -> Unit) {
    val round = RoundedCornerShape(if (T.material) 16.dp else T.radius)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        tabs.forEachIndexed { i, p ->
            val on = i == at
            Row(Modifier.clip(round).background(if (on) Look.accent.copy(alpha = .2f) else T.panel).clickable { onPick(i) }.padding(start = 10.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (p == top) tr("Storage", "Depolama") else File(p).name.ifEmpty { "/" }, color = T.text, fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 130.dp))
                ToolButton("close", size = 30) { onClose(i) }
            }
        }
        ToolButton("add", size = 32, onClick = onNew)
    }
}
