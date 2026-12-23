package com.umutk.pulse.features

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** One picture as measured: a perceptual hash (same scene, near hashes) and how sharp it is (low = blurry). */
class PhotoMark(val file: File, val size: Long, val hash: Long, val sharp: Int, val pixels: Long)

/**
 * Looks at the pictures of the storage once and remembers each result (path, date and size tell whether a file changed), so a
 * second search only reads the new ones.
 */
object PhotoScan {
    private val TYPES = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp")
    private const val STORE = "photo_scan.tsv"
    private const val MOST = 20_000

    private fun pictures(root: File, never: Set<String>): List<File> {
        val out = ArrayList<File>()
        val stack = ArrayDeque<File>(); stack.add(root)
        while (stack.isNotEmpty() && out.size < MOST) {
            val d = stack.removeLast()
            if (isSkippedDir(d) || d.name.startsWith(".") || d.path == "${root.path}/Android" || StorageCare.skipped(never, d.path)) continue
            for (k in d.listFiles() ?: continue) {
                if (k.isDirectory) { if (!com.umutk.pulse.Compat.isLink(k)) stack.add(k) }
                // under 20 KB it is an icon or a sticker, not a photo
                else if (k.extension.lowercase() in TYPES && k.length() >= 20 * 1024 && !StorageCare.skipped(never, k.path)) out += k
            }
        }
        return out
    }

    private fun measure(f: File): PhotoMark? = runCatching {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        if (o.outWidth <= 0 || o.outHeight <= 0) return null
        val pixels = o.outWidth.toLong() * o.outHeight
        var sample = 1
        while (maxOf(o.outWidth, o.outHeight) / (sample * 2) >= 384) sample *= 2
        val raw = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        // every picture is judged at the same size, or large ones would always read as sharper
        val k = 384f / maxOf(raw.width, raw.height)
        val bm = if (k < 1f) Bitmap.createScaledBitmap(raw, (raw.width * k).toInt().coerceAtLeast(8), (raw.height * k).toInt().coerceAtLeast(8), true) else raw
        val small = Bitmap.createScaledBitmap(bm, 32, 32, true)
        val hash = phash(grey(small))
        val sharp = sharpness(grey(bm), bm.width, bm.height)
        if (small !== bm) small.recycle()
        if (bm !== raw) bm.recycle()
        raw.recycle()
        PhotoMark(f, f.length(), hash, sharp, pixels)
    }.getOrNull()

    private fun grey(b: Bitmap): IntArray {
        val px = IntArray(b.width * b.height)
        b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
        for (i in px.indices) { val c = px[i]; px[i] = ((c shr 16 and 255) * 299 + (c shr 8 and 255) * 587 + (c and 255) * 114) / 1000 }
        return px
    }

    private val COS: Array<DoubleArray> by lazy { Array(8) { u -> DoubleArray(32) { x -> Math.cos((2 * x + 1) * u * Math.PI / 64.0) } } }

    /** pHash: the lowest 8x8 frequencies of a 32x32 grey picture, one bit each for "above the middle value". */
    private fun phash(g: IntArray): Long {
        val rows = Array(32) { y -> DoubleArray(8) { u -> var s = 0.0; for (x in 0 until 32) s += g[y * 32 + x] * COS[u][x]; s } }
        val f = DoubleArray(64)
        for (v in 0 until 8) for (u in 0 until 8) { var s = 0.0; for (y in 0 until 32) s += rows[y][u] * COS[v][y]; f[v * 8 + u] = s }
        val middle = f.copyOfRange(1, 64).also { it.sort() }[31]
        var h = 0L
        for (i in 1 until 64) if (f[i] > middle) h = h or (1L shl i)
        return h
    }

    /** The variance of the Laplacian: edges make it large, a shaken or unfocused picture keeps it small. */
    private fun sharpness(g: IntArray, w: Int, h: Int): Int {
        if (w < 3 || h < 3) return 0
        var sum = 0L; var sq = 0L; var n = 0
        for (y in 1 until h - 1) for (x in 1 until w - 1) {
            val i = y * w + x
            val l = (g[i - 1] + g[i + 1] + g[i - w] + g[i + w] - 4 * g[i]).toLong()
            sum += l; sq += l * l; n++
        }
        val mean = sum.toDouble() / n
        return (sq.toDouble() / n - mean * mean).toInt()
    }

    suspend fun scan(ctx: Context, root: File, onStep: (Int, Int) -> Unit): List<PhotoMark> {
        val store = File(ctx.filesDir, STORE)
        val known = HashMap<String, List<String>>()
        runCatching { store.forEachLine { l -> val p = l.split('\t'); if (p.size == 6) known[p[0]] = p } }
        val files = pictures(root, StorageCare.never(ctx))
        val out = ArrayList<PhotoMark>(files.size)
        val text = StringBuilder()
        fun save() { runCatching { store.writeText(text.toString()) } }
        files.forEachIndexed { i, f ->
            currentCoroutineContext().ensureActive()
            if (i % 20 == 0) onStep(i, files.size)
            val date = f.lastModified().toString(); val len = f.length()
            val old = known[f.path]?.takeIf { it[1] == date && it[2] == len.toString() }
            val m = if (old != null) runCatching { PhotoMark(f, len, old[3].toLong(), old[4].toInt(), old[5].toLong()) }.getOrNull() else measure(f)
            if (m != null) {
                out += m
                if ('\t' !in f.path && '\n' !in f.path) text.append(f.path).append('\t').append(date).append('\t').append(len).append('\t').append(m.hash).append('\t').append(m.sharp).append('\t').append(m.pixels).append('\n')
            }
        }
        save()
        return out
    }

    /** Groups of pictures within [distance] bits of the group's first one (no chains), each group best first. */
    fun similar(marks: List<PhotoMark>, distance: Int): List<List<PhotoMark>> {
        val used = BooleanArray(marks.size)
        val out = ArrayList<List<PhotoMark>>()
        for (i in marks.indices) {
            if (used[i]) continue
            var group: ArrayList<PhotoMark>? = null
            val h = marks[i].hash
            for (j in i + 1 until marks.size) {
                if (!used[j] && java.lang.Long.bitCount(h xor marks[j].hash) <= distance) {
                    used[j] = true
                    (group ?: arrayListOf(marks[i]).also { group = it }).add(marks[j])
                }
            }
            group?.let { g -> out += g.sortedWith(compareByDescending<PhotoMark> { it.pixels }.thenByDescending { it.sharp }) }
        }
        return out.sortedByDescending { g -> g.drop(1).sumOf { it.size } }
    }
}

/**
 * Similar photos and blurry photos: a search, a review of what was found with a tick on each picture, and a delete that always
 * asks first. Deleted pictures go to the recycle bin when it is on.
 */
@Composable
fun PhotoFinderScreen(root: File, back: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    BackHandler { back() }
    FilesPrefs.load(ctx); FilesKeep.init(ctx)
    var tab by remember { mutableIntStateOf(0) }
    var marks by remember { mutableStateOf<List<PhotoMark>?>(null) }
    var step by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var picked by remember { mutableStateOf(setOf<String>()) }
    var distance by remember { mutableIntStateOf(8) }
    var limit by remember { mutableIntStateOf(100) }
    var ask by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var view by remember { mutableStateOf<File?>(null) }
    val groups by produceState<List<List<PhotoMark>>>(emptyList(), marks, distance) {
        value = withContext(Dispatchers.Default) { marks?.let { PhotoScan.similar(it, distance) }.orEmpty() }
    }
    val blurry = remember(marks, limit) { marks.orEmpty().filter { it.sharp < limit }.sortedBy { it.sharp } }

    fun start() {
        if (step != null) return
        step = 0 to 0; picked = emptySet(); note = ""; marks = null
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                try { PhotoScan.scan(ctx, root) { a, b -> step = a to b } }
                catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (e: Exception) { emptyList() }
            }
            marks = r; step = null
        }
    }
    fun tick(p: String) { picked = if (p in picked) picked - p else picked + p }

    Column(Modifier.fillMaxSize()) {
        ToolHead(tr("Photos", "Fotoğraflar"), back) { ToolButton(if (marks == null) "search" else "refresh", step == null) { start() } }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            com.umutk.pulse.PChip(tab == 0, tr("Similar", "Benzer")) { tab = 0; picked = emptySet() }
            com.umutk.pulse.PChip(tab == 1, tr("Blurry", "Bulanık")) { tab = 1; picked = emptySet() }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (tab == 0) listOf(4 to tr("Nearly the same", "Neredeyse aynı"), 8 to tr("Similar", "Benzer"), 12 to tr("Loose", "Gevşek")).forEach { (n, name) ->
                com.umutk.pulse.PChip(distance == n, name) { distance = n; picked = emptySet() }
            } else listOf(40 to tr("Very blurry", "Çok bulanık"), 100 to tr("Blurry", "Bulanık"), 220 to tr("Slightly soft", "Az bulanık")).forEach { (n, name) ->
                com.umutk.pulse.PChip(limit == n, name) { limit = n; picked = emptySet() }
            }
        }
        step?.let { (a, b) ->
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                com.umutk.pulse.Busy(if (b == 0) null else a.toFloat() / b)
                Text(if (b == 0) tr("Looking for pictures…", "Resimler aranıyor…") else "$a / $b", color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
        if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        val found = marks
        if (found == null && step == null) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            com.umutk.pulse.PButton(tr("Search", "Ara")) { start() }
        } else if (found != null) {
            val empty = if (tab == 0) groups.isEmpty() else blurry.isEmpty()
            if (empty) Text(tr("Nothing found.", "Bir şey bulunamadı."), color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
            else Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.umutk.pulse.PButton(if (tab == 0) tr("Tick all but the best", "En iyisi dışındakileri işaretle") else tr("Tick all", "Tümünü işaretle"), compact = true) {
                    picked = if (tab == 0) groups.flatMap { g -> g.drop(1).map { it.file.path } }.toSet() else blurry.map { it.file.path }.toSet()
                }
                if (picked.isNotEmpty()) com.umutk.pulse.PButton(tr("None", "Hiçbiri"), compact = true) { picked = emptySet() }
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp)) {
                if (tab == 0) items(groups, key = { it.first().file.path }) { g ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(T.radius)).background(T.panel).padding(8.dp)) {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            g.forEachIndexed { i, m ->
                                Column(Modifier.width(104.dp)) {
                                    PhotoThumb(m.file, 104) { view = m.file }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        com.umutk.pulse.PCheck(m.file.path in picked, { tick(m.file.path) })
                                        Text(if (i == 0) tr("best", "en iyi") else exSize(m.size), color = T.sub, fontSize = 11.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                        Text(g.first().file.parentFile?.path?.removePrefix(root.path + "/").orEmpty(), color = T.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else items(blurry, key = { it.file.path }) { m ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { tick(m.file.path) }, verticalAlignment = Alignment.CenterVertically) {
                        com.umutk.pulse.PCheck(m.file.path in picked, { tick(m.file.path) })
                        PhotoThumb(m.file, 72) { view = m.file }
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(m.file.name, color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(exSize(m.size) + "  ·  " + m.file.parentFile?.path?.removePrefix(root.path + "/").orEmpty(), color = T.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            if (picked.isNotEmpty()) Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                com.umutk.pulse.PButton(if (busy) tr("Deleting…", "Siliniyor…") else tr("Delete", "Sil") + " (${picked.size})", danger = true) { if (!busy) ask = true }
            }
        }
    }
    view?.let { f -> PhotoPreview(f) { view = null } }
    if (ask) {
        val bytes = marks.orEmpty().filter { it.file.path in picked }.sumOf { it.size }
        val bin = FilesPrefs.recycle
        com.umutk.pulse.WinAlert(onDismissRequest = { ask = false }, title = { Text(tr("Delete the ticked photos?", "İşaretli fotoğraflar silinsin mi?")) },
            text = { Text("${picked.size} · ${exSize(bytes)}\n" + if (bin) tr("They go to the recycle bin.", "Geri dönüşüm kutusuna gider.") else tr("This cannot be undone.", "Bu geri alınamaz.")) },
            confirmButton = { com.umutk.pulse.PButton(tr("Delete", "Sil"), danger = true) {
                ask = false; busy = true
                val chosen = picked.map { File(it) }
                scope.launch {
                    val gone = withContext(Dispatchers.IO) {
                        val never = StorageCare.never(ctx)
                        chosen.filter { f ->
                            !StorageCare.protects(never, f.path) && FilesKeep.blocked(listOf(f)).isEmpty() &&
                                runCatching { if (FilesPrefs.recycle) RecycleBin.trash(f) else f.delete() }.getOrDefault(false)
                        }.map { it.path }.toSet()
                    }
                    runCatching { android.media.MediaScannerConnection.scanFile(ctx, gone.toTypedArray(), null, null) }
                    marks = marks?.filter { it.file.path !in gone }
                    picked = emptySet(); busy = false
                    note = tr("${gone.size} deleted", "${gone.size} fotoğraf silindi") +
                        if (gone.size < chosen.size) tr(", ${chosen.size - gone.size} kept", ", ${chosen.size - gone.size} tanesi kaldı") else ""
                }
            } },
            dismissButton = { com.umutk.pulse.PButton(tr("Cancel", "İptal")) { ask = false } })
    }
}

@Composable
private fun PhotoThumb(f: File, size: Int, open: () -> Unit) {
    val ctx = LocalContext.current
    val bm by produceState<ImageBitmap?>(Thumbs.cached(f), f.path) { value = Thumbs.cached(f) ?: Thumbs.load(ctx, f) }
    Box(Modifier.size(size.dp).clip(RoundedCornerShape(if (T.material) 10.dp else T.radius)).background(T.bg).clickable(onClick = open), contentAlignment = Alignment.Center) {
        val b = bm
        if (b != null) Image(b, f.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else FilesIc("image", T.sub, 24.dp)
    }
}

/** The picture large enough to judge its sharpness; a tap closes it. */
@Composable
private fun PhotoPreview(f: File, close: () -> Unit) {
    val bm by produceState<ImageBitmap?>(null, f.path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(f.path, o)
                var s = 1
                while (maxOf(o.outWidth, o.outHeight) / s > 2048) s *= 2
                BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })?.asImageBitmap()
            }.getOrNull()
        }
    }
    Dialog(onDismissRequest = close) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .92f)).clickable(onClick = close), contentAlignment = Alignment.Center) {
            val b = bm
            if (b != null) Image(b, f.name, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) else com.umutk.pulse.Busy()
        }
    }
}
