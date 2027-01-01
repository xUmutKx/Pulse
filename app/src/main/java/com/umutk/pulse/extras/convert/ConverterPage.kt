package com.umutk.pulse.extras.convert

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.PLoader
import com.umutk.pulse.PSwitch
import com.umutk.pulse.PulsePick
import com.umutk.pulse.T
import com.umutk.pulse.ThemedMenu
import com.umutk.pulse.ThemedMenuItem
import com.umutk.pulse.features.exShareMany
import com.umutk.pulse.features.exSize
import com.umutk.pulse.tr
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A file waiting in the converter: one of the phone's own ([file]) or one that another app handed over ([uri]). */
class ConvItem(val name: String, val size: Long, val file: File?, val uri: Uri?) {
    val type = Converter.typeOf(name)
    /** "" not asked for, "wait" in the queue, "busy", "ok" or "bad" */
    var state by mutableStateOf("")
    var made by mutableStateOf<List<File>>(emptyList())
    /** How far it is (0..1), why it failed, and whether the film had to go without its sound. */
    var part by mutableStateOf(0f)
    var why by mutableStateOf("")
    var mute by mutableStateOf(false)
    /** The copy of a file another app handed over. */
    @Volatile var copy: File? = null
}

/** The picture of a PNG, a video, a page …, else null (the row shows the sign of its kind then). */
private suspend fun thumbOf(c: Context, it: ConvItem): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
        it.file?.let { f -> return@runCatching com.umutk.pulse.features.Thumbs.load(c, f) }
        val u = it.uri ?: return@runCatching null
        when {
            Converter.isPicture(it.type) -> {
                val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                c.contentResolver.openInputStream(u)?.use { s -> android.graphics.BitmapFactory.decodeStream(s, null, o) }
                var step = 1
                while (minOf(o.outWidth, o.outHeight) / (step * 2) >= 160) step *= 2
                c.contentResolver.openInputStream(u)?.use { s -> android.graphics.BitmapFactory.decodeStream(s, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = step }) }?.asImageBitmap()
            }
            Converter.isVideo(it.type) -> android.media.MediaMetadataRetriever().let { r -> try { r.setDataSource(c, u); r.getFrameAtTime(1_000_000)?.asImageBitmap() } finally { r.release() } }
            else -> null
        }
    }.getOrNull()
}

private fun signOf(type: String): String = when {
    Converter.isPicture(type) -> "image"
    Converter.isVideo(type) -> "video"
    Converter.isSound(type) -> "music"
    Converter.isArchive(type) -> "zip"
    type in setOf("apk", "apks", "xapk", "apkm") -> "apps"
    else -> "document"
}

private fun wordOf(type: String) = when (type) { "tgz" -> "TAR.GZ"; "tbz2" -> "TAR.BZ2"; "txz" -> "TAR.XZ"; "" -> tr("FILE", "DOSYA"); else -> type.uppercase(java.util.Locale.ROOT) }

/**
 * The converter: the files stand in groups by kind, each under a box that says what the group becomes ("PNG → JPG"); the box opens the other choices.
 * Files of every kind can be here together. A result is written beside its file, or into Download/Pulse when the file came from another app.
 */
@Composable
fun ConverterPage(run: ConvRun, onBack: () -> Unit) {
    // on a dark page the signs are the plain white Fluent lines, not the coloured pictures
    if (T.dark && T.id == "win11") androidx.compose.runtime.CompositionLocalProvider(com.umutk.pulse.LocalIconStyleOverride provides "line", com.umutk.pulse.LocalFluentIcons provides false) { ConverterBody(run, onBack) } else ConverterBody(run, onBack)
}

@Composable
private fun ConverterBody(run: ConvRun, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val all = run.items
    val target = run.target
    val busy = run.busy
    val add = rememberLauncherForActivityResult(PulsePick.OpenMultipleDocuments()) { l -> scope.launch { all.addAll(withContext(Dispatchers.IO) { l.map { convItem(ctx, it) } }) } }
    // what a kind was last turned into is offered first the next time
    val kept = remember { ctx.getSharedPreferences("converter", android.content.Context.MODE_PRIVATE) }
    fun goalOf(type: String): String { val can = Converter.targetsOf(type); return target[type] ?: kept.getString("to_$type", null)?.takeIf { it in can } ?: can.first() }
    fun merges(type: String, n: Int) = run.onePdf && n > 1 && Converter.isPicture(type) && goalOf(type) == "pdf"
    val groups = all.groupBy { it.type }
    var good by remember { mutableStateOf(kept.getInt("quality", 92)) }; var side by remember { mutableStateOf(kept.getInt("longest", 0)) }
    Converter.quality = good; Converter.longest = side
    fun again(type: String) = all.filter { it.type == type }.forEach { it.state = ""; it.made = emptyList() }
    val left = all.any { it.state == "" || it.state == "bad" }

    // without the permission the work still goes on with the page closed, only its percent is not seen
    val ask = rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    fun start() {
        if (android.os.Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) runCatching { ask.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
        run.start(ctx, ::goalOf, ::merges)
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clickable { onBack() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
            Text(tr("Converter", "Dönüştürücü"), color = T.text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f).padding(start = 4.dp))
            Box(Modifier.size(48.dp).clickable(enabled = !busy) { add.launch(arrayOf("*/*")) }, contentAlignment = Alignment.Center) { PIcon("add", T.text, 22.dp) }
        }
        if (all.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { PIcon("convert", T.sub, 64.dp) }
        else LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items(groups.keys.toList(), key = { it }) { type ->
                val list = groups[type].orEmpty()
                Column(Modifier.fillMaxWidth()) {
                    GroupHead(type, goalOf(type), !busy) { t -> target[type] = t; kept.edit().putString("to_$type", t).apply(); list.forEach { it.state = ""; it.made = emptyList() } }
                    if (Converter.isPicture(type) && goalOf(type) == "pdf" && list.size > 1)
                        Row(Modifier.fillMaxWidth().clickable(enabled = !busy) { run.onePdf = !run.onePdf; list.forEach { it.state = "" } }.padding(start = 14.dp, end = 6.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon("document", T.sub, 20.dp)
                            Text(tr("One PDF", "Tek PDF"), color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
                            PSwitch(run.onePdf, { run.onePdf = it; list.forEach { i -> i.state = "" } }, enabled = !busy)
                        }
                    if (Converter.isPicture(type)) { val to = goalOf(type)
                        if (to == "jpg" || to == "webp") PickRow("tune", tr("Quality", "Kalite"), listOf(100 to tr("Highest", "En yüksek"), 92 to tr("High", "Yüksek"), 80 to tr("Medium", "Orta"), 60 to tr("Small file", "Küçük dosya")), good, !busy) { good = it; kept.edit().putInt("quality", it).apply(); again(type) }
                        if (to in setOf("jpg", "webp", "png", "bmp")) PickRow("resize", tr("Size", "Boyut"), listOf(0 to tr("Original", "Özgün"), 3840 to "4K", 1920 to "1920", 1280 to "1280", 720 to "720"), side, !busy) { side = it; kept.edit().putInt("longest", it).apply(); again(type) } }
                    // one file alone is shown large, there is room for it
                    if (all.size == 1) BigPicture(list.first())
                    list.forEach { ItemRow(it, busy, all.size > 1) { all.remove(it) } }
                }
            }
        }
        val made = all.flatMap { it.made }
        if (all.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (made.isNotEmpty() && !busy) Box(Modifier.size(48.dp).clip(RoundedCornerShape(headRadius())).background(T.panel).border(1.dp, T.line, RoundedCornerShape(headRadius())).clickable { exShareMany(ctx, made) },
                contentAlignment = Alignment.Center) { PIcon("share", T.text, 22.dp) }
            when {
                busy -> {
                    Column(Modifier.weight(1f).height(48.dp), verticalArrangement = Arrangement.Center) {
                        Text("${(run.part * 100).toInt()}%", color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Spacer(Modifier.height(6.dp))
                        com.umutk.pulse.PProgress(run.part)
                    }
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(headRadius())).background(T.panel).border(1.dp, T.line, RoundedCornerShape(headRadius())).clickable { run.cancel() }, contentAlignment = Alignment.Center) { PIcon("close", T.text, 20.dp) }
                }
                left -> PButton(tr("Convert", "Dönüştür"), Modifier.weight(1f)) { start() }
                else -> PButton(tr("Done", "Tamam"), Modifier.weight(1f)) { onBack() }
            }
        }
    }
}

@Composable
private fun headRadius() = if (T.material) 16.dp else T.radius

/** The box over a group: its kind, an arrow and the kind it becomes. */
@Composable
private fun GroupHead(type: String, goal: String, enabled: Boolean, onGoal: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(headRadius())
    Box {
        Row(Modifier.fillMaxWidth().clip(shape).background(T.panel).border(1.dp, T.line, shape).clickable(enabled = enabled) { open = true }.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon(signOf(type), T.text, 22.dp)
            Text(wordOf(type), color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 12.dp))
            PIcon("convert", T.text, 20.dp, Modifier.padding(horizontal = 10.dp))
            Text(wordOf(goal), color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
            PIcon("chevron", T.text, 18.dp)
        }
        ThemedMenu(open, { open = false }) {
            Converter.targetsOf(type).forEach { t -> ThemedMenuItem(wordOf(t), { open = false; if (t != goal) onGoal(t) }, iconKey = signOf(t), checked = t == goal) }
        }
    }
}

/** A line with a choice behind it: its sign, its name and what is chosen. */
@Composable
private fun PickRow(icon: String, name: String, list: List<Pair<Int, String>>, now: Int, enabled: Boolean, pick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(Modifier.fillMaxWidth().clickable(enabled = enabled) { open = true }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon(icon, T.text, 20.dp)
            Text(name, color = T.text, fontSize = 15.sp, maxLines = 1, modifier = Modifier.weight(1f).padding(start = 14.dp))
            Text(list.firstOrNull { it.first == now }?.second ?: "$now", color = T.sub, fontSize = 14.sp, maxLines = 1, modifier = Modifier.padding(end = 8.dp))
            PIcon("chevron", T.text, 16.dp)
        }
        ThemedMenu(open, { open = false }) { list.forEach { (v, n) -> ThemedMenuItem(n, { open = false; if (v != now) pick(v) }, checked = v == now) } }
    }
}

/** The file large: a picture as it is, a film's own frame. Nothing for a kind that has no picture. */
@Composable
private fun BigPicture(item: ConvItem) {
    val ctx = LocalContext.current
    val pic by produceState<ImageBitmap?>(null, item) { value = largeOf(ctx, item) }
    pic?.let { Image(it, null, Modifier.padding(top = 10.dp).fillMaxWidth().heightIn(max = 420.dp).clip(RoundedCornerShape(headRadius())), contentScale = ContentScale.Fit) }
}

private suspend fun largeOf(c: Context, item: ConvItem): ImageBitmap? = withContext(Dispatchers.IO) {
    if (!Converter.isPicture(item.type)) return@withContext if (Converter.isVideo(item.type)) thumbOf(c, item) else null
    runCatching {
        fun open() = item.file?.inputStream() ?: c.contentResolver.openInputStream(item.uri!!)
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { android.graphics.BitmapFactory.decodeStream(it, null, o) }
        var step = 1; while (maxOf(o.outWidth, o.outHeight) / (step * 2) >= 1000) step *= 2
        open()?.use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = step }) }?.asImageBitmap()
    }.getOrNull()
}

@Composable
private fun ItemRow(item: ConvItem, busy: Boolean, small: Boolean, onRemove: () -> Unit) {
    val ctx = LocalContext.current
    val pic by produceState<ImageBitmap?>(null, item) { value = thumbOf(ctx, item) }
    val one = item.made.firstOrNull()
    Row(Modifier.fillMaxWidth().clickable(enabled = one != null) { one?.let { com.umutk.pulse.features.exHandOver(ctx, it, false) } }.padding(start = 10.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (small || !Converter.isPicture(item.type) && !Converter.isVideo(item.type)) Box(Modifier.size(44.dp).clip(RoundedCornerShape(if (T.material) 10.dp else T.radius)).background(T.panel), contentAlignment = Alignment.Center) {
            val p = pic
            if (p != null) Image(p, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else PIcon(signOf(item.type), T.sub, 22.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(if (one != null) one.name else item.name, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = when {
                item.state == "bad" -> tr("Could not be converted", "Dönüştürülemedi") + if (item.why.isNotEmpty()) " · ${item.why}" else ""
                one != null -> (if (item.made.size > 1) tr("${item.made.size} files", "${item.made.size} dosya") + " · " else "") + exSize(item.made.sumOf { it.length() }) + if (item.mute) " · " + tr("no sound", "ses yok") else ""
                item.size > 0 -> exSize(item.size)
                else -> ""
            }
            if (sub.isNotEmpty()) Text(sub, color = T.sub, fontSize = 12.sp, maxLines = if (item.state == "bad") 2 else 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.size(44.dp).then(if (busy || item.state == "ok") Modifier else Modifier.clickable { onRemove() }), contentAlignment = Alignment.Center) {
            when (item.state) {
                "busy" -> if (item.part >= .01f) Text("${(item.part * 100).toInt()}%", color = T.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) else PLoader(Modifier.size(20.dp))
                "wait" -> PIcon("clock", T.sub, 18.dp)
                "ok" -> PIcon("check", T.text, 20.dp)
                else -> if (!busy) PIcon("close", T.text, 18.dp)
            }
        }
    }
}

/** Reads the name and the size of a file another app handed over. */
internal fun convItem(c: Context, u: Uri): ConvItem {
    val own = if (u.scheme == "file") u.path?.let(::File) else null
    var name = own?.name ?: com.umutk.pulse.extras.mediatools.nameOf(c, u)
    // some apps hand over a file without its ending ("image:1234"): the kind it says it is gives the ending
    if ('.' !in name) runCatching { c.contentResolver.getType(u) }.getOrNull()?.let { android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }?.let { name = "$name.$it" }
    return ConvItem(name, own?.length() ?: com.umutk.pulse.extras.mediatools.sizeOf(c, u), own, if (own == null) u else null)
}

/** Copies a file another app handed over into the cache. Its name is another app's word: only the last part is used, never a path. */
internal fun fetch(c: Context, item: ConvItem) {
    val n = item.name.substringAfterLast('/').replace(Regex("[\\\\:*?\"<>|\\p{Cntrl}]"), "_").takeIf { it.isNotBlank() && it != "." && it != ".." } ?: "file"
    val box = boxIn(c)
    try {
        val f = File(box, n)
        (c.contentResolver.openInputStream(item.uri!!) ?: throw java.io.IOException("unreadable")).use { i -> f.outputStream().use { i.copyTo(it) } }
        item.copy = f
    } catch (e: Throwable) { box.deleteRecursively(); throw e }
}

/** The file itself, or the copy of one that came from another app. */
private fun local(c: Context, item: ConvItem): File {
    item.file?.let { return it }
    if (item.copy?.isFile != true) fetch(c, item)
    return item.copy!!
}

/** Where the results of a file go: beside it when the folder can be written to; null: Download/Pulse. */
private fun besideOf(item: ConvItem): File? = item.file?.parentFile?.takeIf { it.canWrite() }

/** Files made in the cache are put into Download/Pulse; the copies stay in the cache so they can be shared and opened from the page. */
private suspend fun publish(c: Context, made: List<File>) = made.forEach { f ->
    val mime = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.extension.lowercase(java.util.Locale.ROOT)) ?: "application/octet-stream"
    com.umutk.pulse.docScanSave(c, f.name, mime) { o -> f.inputStream().use { it.copyTo(o) } }
}

private fun boxIn(c: Context) = File(c.cacheDir, "convert/${System.nanoTime()}").apply { mkdirs() }

internal suspend fun convertItem(c: Context, item: ConvItem, to: String, w: Work): List<File> {
    val src = withContext(Dispatchers.IO) { local(c, item) }
    val beside = besideOf(item)
    val made = Converter.run(c, src, to, beside ?: withContext(Dispatchers.IO) { boxIn(c) }, w)
    if (beside == null) publish(c, made) else android.media.MediaScannerConnection.scanFile(c, made.map { it.path }.toTypedArray(), null, null)
    return made
}

/** All the pictures of a group as the pages of one PDF. */
internal suspend fun convertMerged(c: Context, list: List<ConvItem>, w: Work): List<File> = withContext(Dispatchers.IO) {
    val files = list.map { local(c, it) }
    val beside = besideOf(list.first())
    val out = Converter.free(beside ?: boxIn(c), files.first().nameWithoutExtension, "pdf")
    try { Converter.picturesToPdf(files, out, w) } catch (e: Throwable) { out.delete(); throw e }
    if (beside == null) publish(c, listOf(out)) else android.media.MediaScannerConnection.scanFile(c, arrayOf(out.path), null, null)
    listOf(out)
}
