package com.umutk.pulse.files.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PCheck
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** One group of the cleanup: what it is, and the files (or empty folders) found for it. */
private class CleanGroup(val key: String, val icon: String, val title: String, val note: String, val files: List<File>) {
    val bytes: Long = files.sumOf { if (it.isFile) it.length() else 0L }
}

private const val DAY = 24L * 60 * 60 * 1000

/**
 * The storage walked once, sorted into the cleanup's groups: temporary files, thumbnail and cache folders anyone can read,
 * large files, files not touched for a year, old downloads, installer files (APK), empty files and empty folders.
 * Android/data and Android/obb are left out (other apps' own folders; the app cache cleaner covers them).
 */
private fun scanCleanup(root: File, never: Set<String>, progress: (Int) -> Unit): List<CleanGroup> {
    val now = System.currentTimeMillis()
    val temp = ArrayList<File>(); val cache = ArrayList<File>(); val large = ArrayList<File>(); val old = ArrayList<File>()
    val downloads = ArrayList<File>(); val apks = ArrayList<File>(); val empty = ArrayList<File>(); val emptyDirs = ArrayList<File>()
    val tempExt = setOf("tmp", "temp", "bak", "old", "part", "crdownload", "download", "partial", "log", "dmp", "chk")
    val cacheNames = setOf(".thumbnails", "cache", ".cache", "thumbnails", ".thumbcache", "temp", ".temp", "tmp", ".tmp")
    val dl = File(root, "Download").canonicalPath
    var seen = 0
    fun walk(d: File, inCache: Boolean, depth: Int): Boolean {
        if (depth > 24) return false
        val kids = d.listFiles() ?: return false
        var hasAny = false
        for (f in kids) {
            // on the "never touch" list: not offered, and its folder does not count as empty
            if (com.umutk.pulse.features.StorageCare.skipped(never, f.path)) { hasAny = true; continue }
            if (f.isDirectory) {
                if (depth == 0 && f.name == "Android") {
                    // Android/media is the apps' shared media; data and obb are the apps' own
                    File(f, "media").takeIf { it.isDirectory }?.let { walk(it, false, depth + 2) }
                    hasAny = true; continue
                }
                val c = inCache || f.name.lowercase() in cacheNames
                val had = walk(f, c, depth + 1)
                if (!had && !c) emptyDirs.add(f)
                hasAny = true
                continue
            }
            hasAny = true
            if (++seen % 400 == 0) progress(seen)
            val len = f.length(); val ext = f.extension.lowercase(); val age = now - f.lastModified()
            when {
                inCache -> cache.add(f)
                len == 0L -> empty.add(f)
                ext in tempExt || f.name.startsWith("~") || f.name.startsWith(".~") -> temp.add(f)
                ext == "apk" || ext == "xapk" || ext == "apks" -> apks.add(f)
                else -> {
                    if (len >= 100L * 1024 * 1024) large.add(f)
                    if (f.parentFile?.canonicalPath == dl && age > 90 * DAY) downloads.add(f)
                    else if (age > 365 * DAY && len >= 1024 * 1024) old.add(f)
                }
            }
        }
        return hasAny
    }
    walk(root, false, 0)
    progress(seen)
    return listOf(
        CleanGroup("temp", "clean", tr("Temporary files", "Geçici dosyalar"), tr("Leftovers of downloads, logs and backups", "İndirme artıkları, günlükler ve yedekler"), temp),
        CleanGroup("cache", "history", tr("Thumbnails and cache", "Küçük resimler ve önbellek"), tr("Made again when needed", "Gerektiğinde yeniden oluşturulur"), cache),
        CleanGroup("large", "disk", tr("Large files", "Büyük dosyalar"), tr("100 MB or more", "100 MB ve üstü"), large.sortedByDescending { it.length() }),
        CleanGroup("old", "clock", tr("Unused files", "Kullanılmayan dosyalar"), tr("Not changed for over a year", "Bir yıldan uzun süredir değişmemiş"), old.sortedByDescending { it.length() }),
        CleanGroup("downloads", "download", tr("Old downloads", "Eski indirilenler"), tr("In Download for over 3 months", "3 aydan uzun süredir İndirilenler'de"), downloads.sortedByDescending { it.length() }),
        CleanGroup("apk", "filetypes", tr("Installer files", "Kurulum dosyaları"), tr("APKs that are not needed once installed", "Kurulduktan sonra gerekmeyen APK'lar"), apks.sortedByDescending { it.length() }),
        CleanGroup("empty", "document", tr("Empty files", "Boş dosyalar"), tr("Files of 0 bytes", "0 baytlık dosyalar"), empty),
        CleanGroup("emptyDirs", "folder", tr("Empty folders", "Boş klasörler"), tr("Folders with nothing inside", "İçi boş klasörler"), emptyDirs),
    )
}

private fun human(b: Long): String = when {
    b >= 1L shl 30 -> "%.1f GB".format(b / (1L shl 30).toDouble())
    b >= 1L shl 20 -> "%.1f MB".format(b / (1L shl 20).toDouble())
    b >= 1L shl 10 -> "%.0f KB".format(b / 1024.0)
    else -> "$b B"
}

/** Files > More > Cleanup: suggestions first, then each group (collapsed, with its size), its files picked and deleted together. */
@Composable
fun FilesCleanupScreen(root: File, onBack: () -> Unit, onTool: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var groups by remember { mutableStateOf<List<CleanGroup>?>(null) }
    var seen by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf(setOf<String>()) }
    var picked by remember { mutableStateOf(setOf<String>()) }
    var rev by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var never by remember { mutableStateOf(false) }
    // the list was changed: what is on it leaves this page
    if (never) com.umutk.pulse.features.NeverTouchDialog { never = false; rev++ }
    BackHandler { onBack() }
    LaunchedEffect(root, rev) {
        groups = null; picked = emptySet()
        groups = withContext(Dispatchers.IO) { runCatching { scanCleanup(root, com.umutk.pulse.features.StorageCare.never(ctx)) { n -> seen = n } }.getOrDefault(emptyList()) }
        // the safe groups are picked from the start; large, unused and downloads are the user's to choose
        picked = groups.orEmpty().filter { it.key in setOf("temp", "cache", "empty", "emptyDirs") }.flatMap { g -> g.files.map { it.path } }.toSet()
    }
    val all = groups
    val anim = remember { com.umutk.pulse.features.FilesAnim.on(ctx) }
    val pickedBytes = all?.flatMap { it.files }?.filter { it.path in picked && it.isFile }?.sumOf { it.length() } ?: 0L

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).clickable { onBack() }, contentAlignment = Alignment.Center) { com.umutk.pulse.features.FilesIc("back", T.text, 22.dp) }
            Text(tr("Cleanup", "Temizlik"), color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 4.dp))
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).clickable(enabled = all != null) { rev++ }, contentAlignment = Alignment.Center) { com.umutk.pulse.features.FilesIc("refresh", T.text, 22.dp) }
        }
        if (all == null) {
            // a sweeping ring while the storage is searched (a still spinner when Files' animations are off)
            Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (anim) {
                    val spin = androidx.compose.animation.core.rememberInfiniteTransition(label = "scan")
                    val a by spin.animateFloat(0f, 360f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1100, easing = androidx.compose.animation.core.LinearEasing)), label = "a")
                    val sw by spin.animateFloat(40f, 220f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(900), androidx.compose.animation.core.RepeatMode.Reverse), label = "s")
                    val ink = T.accent; val track = T.line
                    androidx.compose.foundation.Canvas(Modifier.size(96.dp)) {
                        val st = androidx.compose.ui.graphics.drawscope.Stroke(8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawArc(track, 0f, 360f, false, style = st)
                        drawArc(ink, a, sw, false, style = st)
                    }
                } else com.umutk.pulse.Busy()
                Text(tr("Looking… $seen files", "Aranıyor… $seen dosya"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
            }
            return@Column
        }
        val total = all.sumOf { it.bytes }
        // the total counts up from zero when the search ends (and down after a delete)
        val shownTotal by androidx.compose.animation.core.animateFloatAsState(total.toFloat(), if (anim) androidx.compose.animation.core.tween(700, easing = androidx.compose.animation.core.FastOutSlowInEasing) else androidx.compose.animation.core.snap(), label = "total")
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp)) {
            // suggestions: the total that can go, and the shortcuts to the other cleaners
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(T.radius)).background(T.panel).padding(16.dp)) {
                    Text(tr("Suggestions", "Öneriler"), color = T.sub, fontSize = 12.sp)
                    Text(human(shownTotal.toLong()), color = T.text, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                    Text(tr("can be freed", "boşaltılabilir"), color = T.sub, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SuggestChip("history", tr("App cache", "Uygulama önbelleği")) { onTool("cache") }
                        SuggestChip("copy", tr("Duplicates", "Yinelenenler")) { onTool("duplicates") }
                        if (com.umutk.pulse.features.StorageCare.on(ctx, com.umutk.pulse.features.StorageCare.PHOTOS)) SuggestChip("image", tr("Similar photos", "Benzer fotoğraflar")) { onTool("photos") }
                        if (com.umutk.pulse.features.StorageCare.on(ctx, com.umutk.pulse.features.StorageCare.LEFTOVERS)) SuggestChip("trash", tr("Leftovers", "Artıklar")) { onTool("leftovers") }
                        SuggestChip("shield", tr("Never touch", "Asla dokunma")) { never = true }
                    }
                }
            }
            items(all.filter { it.files.isNotEmpty() }, key = { it.key }) { g ->
                val isOpen = g.key in open
                val inG = g.files.count { it.path in picked }
                val turn by androidx.compose.animation.core.animateFloatAsState(if (isOpen) 180f else 0f, if (anim) androidx.compose.animation.core.tween(200) else androidx.compose.animation.core.snap(), label = "chev")
                Column((if (anim) Modifier.animateItem() else Modifier).fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(T.radius)).background(T.panel).animateContentSize()) {
                    Row(Modifier.fillMaxWidth().clickable { open = if (isOpen) open - g.key else open + g.key }.padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        PCheck(inG == g.files.size, { on -> picked = if (on) picked + g.files.map { it.path } else picked - g.files.map { it.path }.toSet() })
                        com.umutk.pulse.features.FilesIc(g.icon, T.accent, 24.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(g.title, color = T.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text(g.note + "  ·  " + (if (g.key == "emptyDirs") "${g.files.size}" else "${g.files.size} · ${human(g.bytes)}"), color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(Modifier.rotate(turn)) { com.umutk.pulse.features.FilesIc("chevron", T.sub, 20.dp) }
                    }
                    if (isOpen) g.files.take(300).forEach { f ->
                        Row(Modifier.fillMaxWidth().clickable { picked = if (f.path in picked) picked - f.path else picked + f.path }.padding(start = 12.dp, end = 12.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            PCheck(f.path in picked, { on -> picked = if (on) picked + f.path else picked - f.path })
                            Column(Modifier.weight(1f).padding(start = 6.dp)) {
                                Text(f.name, color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(f.parentFile?.path?.removePrefix(root.path)?.ifEmpty { "/" } ?: "", color = T.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (f.isFile) Text(human(f.length()), color = T.sub, fontSize = 12.sp)
                            // never touch this one again
                            Box(Modifier.size(34.dp).clickable {
                                com.umutk.pulse.features.StorageCare.addNever(ctx, f.path)
                                groups = groups.orEmpty().map { x -> CleanGroup(x.key, x.icon, x.title, x.note, x.files.filter { it.path != f.path }) }
                                picked = picked - f.path
                            }, contentAlignment = Alignment.Center) { com.umutk.pulse.features.FilesIc("shield", T.sub, 18.dp) }
                        }
                    }
                }
            }
            if (all.all { it.files.isEmpty() }) item { Text(tr("Nothing to clean", "Temizlenecek bir şey yok"), color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(16.dp)) }
        }
        // one button deletes everything picked
        val n = picked.size
        Box(Modifier.fillMaxWidth().padding(14.dp).clip(RoundedCornerShape(if (T.radius > 0.dp) 24.dp else 0.dp))
            .background(if (n > 0 && !busy) Color(0xFFE5484D) else T.panel)
            .clickable(enabled = n > 0 && !busy) {
                busy = true
                scope.launch {
                    val gone = withContext(Dispatchers.IO) {
                        // files first, then folders (deepest first) so a folder emptied by this delete can go too
                        // locked items stay
                        val list = com.umutk.pulse.features.StorageCare.never(ctx)
                        val (dirs, files) = picked.map { File(it) }.let { all -> val kept = com.umutk.pulse.features.FilesKeep.blocked(all); all.filter { it !in kept && !com.umutk.pulse.features.StorageCare.protects(list, it.path) } }.partition { it.isDirectory }
                        files.count { runCatching { it.delete() }.getOrDefault(false) } + dirs.sortedByDescending { it.path.length }.count { runCatching { it.delete() }.getOrDefault(false) }
                    }
                    runCatching { android.media.MediaScannerConnection.scanFile(ctx, picked.toTypedArray(), null, null) }
                    android.widget.Toast.makeText(ctx, tr("$gone deleted", "$gone silindi"), android.widget.Toast.LENGTH_SHORT).show()
                    // what is gone leaves the list in place (the groups slide up, the total counts down) instead of a new search
                    val left = withContext(Dispatchers.IO) { groups.orEmpty().map { g -> CleanGroup(g.key, g.icon, g.title, g.note, g.files.filter { it.exists() }) } }
                    groups = left; picked = picked.filter { File(it).exists() }.toSet(); busy = false
                }
            }.padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.umutk.pulse.features.FilesIc("delete", if (n > 0) Color.White else T.sub, 20.dp)
                Text(if (busy) tr("Deleting…", "Siliniyor…") else tr("Delete", "Sil") + (if (n > 0) "  ·  $n  ·  ${human(pickedBytes)}" else ""),
                    color = if (n > 0) Color.White else T.sub, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun SuggestChip(icon: String, label: String, go: () -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(T.radius)).background(T.bg).clickable { go() }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        com.umutk.pulse.features.FilesIc(icon, T.accent, 18.dp)
        Text(label, color = T.text, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
    }
}
