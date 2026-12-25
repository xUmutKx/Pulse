package com.umutk.pulse.features

import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.flow.update
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.umutk.pulse.MainActivity
import com.umutk.pulse.PButton
import com.umutk.pulse.PChip
import com.umutk.pulse.PField
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

// Compress in the background: a zip job runs in ZipService (its own notification with progress and Cancel),
// so closing the Files screen or turning the screen off does not stop it. The Files screen only shows the progress.

private const val ZC_CH_RUN = "compress"
private const val ZC_CH_END = "compress_done"
private const val ZC_ID_RUN = 6201
private const val ZC_ID_END = 6300
private const val ZC_ACT_CANCEL = "com.umutk.pulse.ZIP_CANCEL"

enum class ZipState { RUNNING, DONE, FAILED, CANCELLED }

/** One compression: [done] counts the bytes read so far out of [total]; [cancelled] stops it between reads. */
class ZipJob(val id: Int, val name: String, val files: List<File>, val target: File, @Volatile var total: Long, val kind: String = "zip", val password: String = "") {
    val done = MutableStateFlow(0L)
    val state = MutableStateFlow(ZipState.RUNNING)
    @Volatile var cancelled = false
    /** why it failed (the exception), shown with the result so a failure can be told apart */
    @Volatile var error = ""
}

/** Thrown inside the writer when the job is cancelled. */
private class ZipCancelled : IOException("cancelled")

object ZipJobs {
    private val list = MutableStateFlow<List<ZipJob>>(emptyList())
    /** the jobs still running, oldest first */
    val jobs: StateFlow<List<ZipJob>> = list.asStateFlow()
    private val lastNote = MutableStateFlow("")
    /** the result of the job that just ended; the Files screen shows it once and clears it */
    val last: StateFlow<String> = lastNote.asStateFlow()
    private var seq = 0
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun clearLast() { lastNote.value = "" }

    fun cancel(id: Int) { list.value.firstOrNull { it.id == id }?.let { it.cancelled = true } }

    /** Starts compressing [files] into [dir] as "[name].[kind]" (zip or 7z; a number is added when the name is taken). */
    fun start(ctx: Context, files: List<File>, name: String, dir: File, kind: String = "zip", splitBytes: Long = 0, password: String = ""): ZipJob {
        val c = ctx.applicationContext
        // the size is measured in the background: walking a big folder on the main thread froze the app (ANR) before the zip began
        val job = ZipJob(++seq, name, files, zipTarget(dir, name, kind), 0L, kind, password)
        list.value = list.value + job
        runCatching { ContextCompat.startForegroundService(c, Intent(c, ZipService::class.java)) }
        scope.launch {
            job.total = runCatching { files.sumOf { sizeOf(it) } }.getOrDefault(0L)
            val failed = runCatching { zipWrite(job); if (splitBytes > 0) splitVolumes(job.target, splitBytes) { job.cancelled } }.exceptionOrNull()
            if (failed != null && failed !is ZipCancelled) {
                job.error = "${failed.javaClass.simpleName}: ${failed.message ?: "-"}"
                android.util.Log.e("PulseZip", "compress ${job.name} (${job.kind}, split $splitBytes) failed", failed)
            }
            val st = when {
                failed == null -> ZipState.DONE
                failed is ZipCancelled -> ZipState.CANCELLED
                else -> ZipState.FAILED
            }
            if (st != ZipState.DONE) { job.target.delete(); File(job.target.path + ".001").parentFile?.listFiles { f -> f.name.startsWith(job.target.name + ".") && f.name.takeLast(3).all { it.isDigit() } }?.forEach { it.delete() } }
            job.state.value = st
            list.value = list.value - job
            lastNote.value = endText(job, st)
            notifyEnd(c, job, st)
        }
        return job
    }
}

/**
 * Cuts a finished archive into volumes of [size] bytes named "<archive>.001", ".002", ... (the original is removed). Joined in order they are the archive again;
 * 7-Zip opens the first volume directly, and so does this app.
 */
private fun splitVolumes(archive: File, size: Long, cancelled: () -> Boolean) {
    if (archive.length() <= size) return
    val buf = ByteArray(256 * 1024)
    var n = 0
    archive.inputStream().buffered(256 * 1024).use { ins ->
        while (true) {
            if (cancelled()) throw ZipCancelled()
            val part = File(archive.path + "." + (++n).toString().padStart(3, '0'))
            var written = 0L
            part.outputStream().buffered(256 * 1024).use { out ->
                while (written < size) {
                    val k = ins.read(buf, 0, minOf(buf.size.toLong(), size - written).toInt())
                    if (k < 0) break
                    out.write(buf, 0, k); written += k
                }
            }
            if (written == 0L) { part.delete(); break }
            if (written < size) break
        }
    }
    archive.delete()
}

/**
 * Writes the zip with all the cores: every file is compressed in a thread of its own (commons-compress "scatter" streams) and the pieces are put together at the end,
 * so a folder of many files takes about a quarter of the time on four cores. Packed kinds (pictures, video, music, archives) are only stored.
 */
private fun zipWrite(job: ZipJob) {
    if (job.kind == "7z") return sevenZWrite(job)
    if (job.password.isNotEmpty()) return zip4jWrite(job)
    // the zip is written with the phone's own zip classes (java.util.zip): the commons-compress parallel writer threw
    // ExceptionInInitializerError on some phones. One file after the other; the progress is counted as the bytes are read.
    ZipOutputStream(java.io.BufferedOutputStream(job.target.outputStream(), 256 * 1024)).use { zos ->
        for (f in job.files) {
            val root = f.parentFile ?: job.target.absoluteFile.parentFile
            com.umutk.pulse.files.root.RootDo.walk(f).forEach { e ->
                if (job.cancelled) throw ZipCancelled()
                val rel = e.relativeTo(root).path.replace(File.separatorChar, '/')
                val ze = ZipEntry(if (e.isDirectory) "$rel/" else rel)
                ze.time = e.lastModified()
                if (e.isDirectory) {
                    zos.putNextEntry(ze); zos.closeEntry()
                } else {
                    if (e.extension.lowercase() in ZIP_PACKED) {
                        // a stored entry must say its size and checksum before its data
                        val crc = java.util.zip.CRC32()
                        com.umutk.pulse.files.root.RootDo.read(e).buffered().use { ins -> val buf = ByteArray(64 * 1024); while (true) { val n = ins.read(buf); if (n < 0) break; crc.update(buf, 0, n) } }
                        ze.method = ZipEntry.STORED; ze.size = e.length(); ze.compressedSize = e.length(); ze.crc = crc.value
                    } else ze.method = ZipEntry.DEFLATED
                    zos.putNextEntry(ze)
                    CountingIn(e, job).use { ins -> ins.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }
    }
}

/** A zip with a password: AES-256 encrypted entries, written by zip4j one item after the other; the progress is read from its monitor by a helper thread. */
private fun zip4jWrite(job: ZipJob) {
    val zf = net.lingala.zip4j.ZipFile(job.target, job.password.toCharArray())
    val pm = zf.progressMonitor
    val params = net.lingala.zip4j.model.ZipParameters().apply {
        isEncryptFiles = true
        encryptionMethod = net.lingala.zip4j.model.enums.EncryptionMethod.AES
        aesKeyStrength = net.lingala.zip4j.model.enums.AesKeyStrength.KEY_STRENGTH_256
        compressionLevel = net.lingala.zip4j.model.enums.CompressionLevel.FAST
    }
    val base = java.util.concurrent.atomic.AtomicLong(0L)
    val cur = java.util.concurrent.atomic.AtomicLong(0L)
    val mon = Thread {
        while (!Thread.currentThread().isInterrupted) {
            if (job.cancelled) pm.isCancelAllTasks = true
            job.done.value = base.get() + cur.get() * pm.percentDone / 100L
            try { Thread.sleep(150) } catch (_: InterruptedException) { break }
        }
    }.apply { start() }
    try {
        for (f in job.files) {
            if (job.cancelled) throw ZipCancelled()
            cur.set(sizeOf(f))
            // what Android does not let one read goes in as a stream read through root
            val all = com.umutk.pulse.files.root.RootDo.walk(f)
            if (all.all { File(it.path).canRead() }) { if (f.isDirectory) zf.addFolder(f, params) else zf.addFile(f, params) }
            else { val root = f.parentFile ?: job.target.absoluteFile.parentFile; for (e in all) { if (job.cancelled) throw ZipCancelled(); if (e.isFile) com.umutk.pulse.files.root.RootDo.read(e).use { i -> zf.addStream(i, net.lingala.zip4j.model.ZipParameters(params).apply { fileNameInZip = e.relativeTo(root).path }) } } }
            base.addAndGet(cur.get()); cur.set(0)
            job.done.value = base.get()
        }
    } catch (x: Exception) {
        if (job.cancelled) throw ZipCancelled() else throw x
    } finally { mon.interrupt() }
}

/** A file read for the zip: the bytes counted into the job's progress, and a cancel stops the read. */
private class CountingIn(f: File, private val job: ZipJob) : java.io.FilterInputStream(com.umutk.pulse.files.root.RootDo.read(f).buffered(256 * 1024)) {
    override fun read(): Int { if (job.cancelled) throw ZipCancelled(); val b = super.read(); if (b >= 0) job.done.update { it + 1L }; return b }
    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (job.cancelled) throw ZipCancelled()
        val n = super.read(b, off, len)
        if (n > 0) job.done.update { it + n.toLong() }
        return n
    }
}

/** The 7z twin of [zipWrite]: same entries and names, written through commons-compress (rar cannot be written). */
private fun sevenZWrite(job: ZipJob) {
    val buf = ByteArray(256 * 1024)
    org.apache.commons.compress.archivers.sevenz.SevenZOutputFile(job.target).use { z ->
        // LZMA2 at a quick preset: far faster than the default, a little bigger
        // the fastest LZMA2 setting on a phone: quicker than preset 3, the archive a little bigger
        z.setContentMethods(listOf(org.apache.commons.compress.archivers.sevenz.SevenZMethodConfiguration(org.apache.commons.compress.archivers.sevenz.SevenZMethod.LZMA2, org.tukaani.xz.LZMA2Options().apply { setPreset(0); mode = org.tukaani.xz.LZMA2Options.MODE_FAST })))
        for (f in job.files) {
            val root = f.parentFile ?: job.target.absoluteFile.parentFile
            com.umutk.pulse.files.root.RootDo.walk(f).forEach { e ->
                if (job.cancelled) throw ZipCancelled()
                val rel = e.relativeTo(root).path.replace(File.separatorChar, '/')
                z.putArchiveEntry(z.createArchiveEntry(e, rel))
                if (e.isFile) com.umutk.pulse.files.root.RootDo.read(e).use { ins ->
                    while (true) {
                        if (job.cancelled) throw ZipCancelled()
                        val n = ins.read(buf)
                        if (n < 0) break
                        z.write(buf, 0, n)
                        job.done.value += n.toLong()
                    }
                }
                z.closeArchiveEntry()
            }
        }
    }
}

/** Extensions of files that are already compressed: the zip stores them as they are. */
private val ZIP_PACKED = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "mp4", "mkv", "webm", "mov", "avi", "m4v", "3gp", "mp3", "m4a", "aac", "ogg", "opus", "flac", "zip", "rar", "7z", "gz", "bz2", "xz", "apk", "aab", "jar", "docx", "xlsx", "pptx", "odt", "ods", "odp", "pdf")

private fun zipTarget(dir: File, name: String, ext: String): File {
    var target = File(dir, "$name.$ext")
    var n = 1
    while (target.exists()) target = File(dir, "$name ($n).$ext").also { n++ }
    return target
}

private fun sizeOf(f: File): Long = if (f.isFile) f.length() else com.umutk.pulse.files.root.RootDo.walk(f).filter { it.isFile }.sumOf { it.length() }

private fun endText(job: ZipJob, st: ZipState): String = when (st) {
    ZipState.DONE -> tr("Compressed ${job.target.name} · ${exSize(job.target.length())}", "${job.target.name} sıkıştırıldı · ${exSize(job.target.length())}")
    ZipState.CANCELLED -> tr("Compression cancelled", "Sıkıştırma iptal edildi")
    else -> tr("Could not compress ${job.name}", "${job.name} sıkıştırılamadı") + if (job.error.isNotEmpty()) "\n" + job.error.take(160) else ""
}

private fun notifyEnd(c: Context, job: ZipJob, st: ZipState) {
    val nm = c.getSystemService(NotificationManager::class.java)
    if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel(ZC_CH_END, tr("Finished compressing", "Sıkıştırma bitti"), NotificationManager.IMPORTANCE_DEFAULT)) else Unit
    val open = PendingIntent.getActivity(c, job.id, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    val icon = if (st == ZipState.DONE) android.R.drawable.stat_sys_download_done else android.R.drawable.stat_notify_error
    nm.notify(ZC_ID_END + job.id, NotificationCompat.Builder(c, ZC_CH_END).setSmallIcon(icon)
        .setContentTitle(job.name).setContentText(endText(job, st)).setAutoCancel(true).setSilent(true).setTimeoutAfter(4000L).setContentIntent(open).build())
}

/** Keeps the process alive while a compression runs, and shows its progress in one notification. */
class ZipService : Service() {
    private var watching = false
    private var lastId = 0
    private var lock: PowerManager.WakeLock? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastId = startId
        val nm = getSystemService(NotificationManager::class.java)
        if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel(ZC_CH_RUN, tr("Compressing", "Sıkıştırma"), NotificationManager.IMPORTANCE_LOW)) else Unit
        if (intent?.action == ZC_ACT_CANCEL) ZipJobs.cancel(intent.getIntExtra("id", 0))
        val fg = runCatching {
            if (Build.VERSION.SDK_INT >= 34) startForeground(ZC_ID_RUN, note(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(ZC_ID_RUN, note())
        }
        if (fg.isFailure) { stopSelf(startId); return START_NOT_STICKY }
        // the CPU stays awake, so the screen going off does not stop the zip
        if (lock == null) lock = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pulse:zip").apply { setReferenceCounted(false) }
        if (lock?.isHeld == false) lock?.acquire(6 * 60 * 60 * 1000L)
        if (!watching) {
            watching = true
            CoroutineScope(Dispatchers.Main).launch {
                while (ZipJobs.jobs.value.isNotEmpty()) { nm.notify(ZC_ID_RUN, note()); delay(700) }
                // nothing runs any more: this check and the flag reset happen on the main thread without a gap, so a new start cannot be lost
                watching = false
                if (lock?.isHeld == true) lock?.release()
                stopSelfResult(lastId)
            }
        }
        return START_NOT_STICKY
    }

    private fun note(): Notification {
        val b = NotificationCompat.Builder(this, ZC_CH_RUN).setSmallIcon(android.R.drawable.stat_notify_sync)
            .setOngoing(true).setOnlyAlertOnce(true).setSilent(true).setPriority(NotificationCompat.PRIORITY_LOW)
        val job = ZipJobs.jobs.value.firstOrNull() ?: return b.setContentTitle("Pulse").setContentText(tr("Compression done", "Sıkıştırma bitti")).build()
        val pct = if (job.total > 0) (job.done.value * 100 / job.total).toInt().coerceIn(0, 100) else 0
        val more = ZipJobs.jobs.value.size - 1
        val cancel = PendingIntent.getService(this, job.id, Intent(this, ZipService::class.java).setAction(ZC_ACT_CANCEL).putExtra("id", job.id), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return b.setContentTitle(tr("Compressing ${job.name}", "${job.name} sıkıştırılıyor"))
            .setContentText("$pct%" + (if (more > 0) " · +$more" else ""))
            .setProgress(100, pct, false).setOngoing(true)
            // Android 16 Live Updates: the job asks to be promoted (the status bar chip shows the percent)
            .addExtras(android.os.Bundle().apply { putBoolean("android.requestPromotedOngoing", true); putCharSequence("android.shortCriticalText", "$pct%") })
            .addAction(0, tr("Cancel", "İptal"), cancel).build()
    }
}

/** The compress box: the output name, what goes in, and the size the zip should come to. Confirm starts the job in the background. */
@Composable
fun ZipAskDialog(files: List<File>, onDismiss: () -> Unit, onStart: (String, String, Long, String) -> Unit) {
    val est by produceState<ZipEstimate?>(null, files) { value = withContext(Dispatchers.IO) { zipEstimate(files) } }
    var name by remember(files) { mutableStateOf(if (files.size == 1) files[0].name else "Archive") }
    var kind by remember(files) { mutableStateOf("zip") }
    var split by remember(files) { mutableStateOf(false) }
    var amount by remember(files) { mutableStateOf("") }
    val amountFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(split) { if (split) runCatching { kotlinx.coroutines.delay(120); amountFocus.requestFocus() } }
    var unit by remember(files) { mutableStateOf("MB") }
    var password by remember(files) { mutableStateOf("") }
    WinAlert(onDismissRequest = onDismiss,
        title = { Text(tr("Compress", "Sıkıştır")) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PField(name, { name = it }, tr("Name", "Ad"), Modifier.fillMaxWidth())
            // the archive format; rar is read-only in this app, so it is not offered
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("zip", "7z").forEach { k -> PChip(kind == k, k.uppercase()) { kind = k } }
            }
            // a password: the zip is encrypted (AES-256); not for 7z
            if (kind == "zip") PField(password, { password = it }, tr("Password (optional)", "Parola (isteğe bağlı)"), Modifier.fillMaxWidth())
            // volumes: the archive is cut into parts of this size (name.zip.001, .002, ...)
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PChip(split, tr("Split into parts", "Parçalara böl")) { split = !split }
            }
            if (split) Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' }.take(7) }, tr("Size of a part (100)", "Parça boyutu (100)"), Modifier.weight(1f).focusRequester(amountFocus))
                listOf("MB", "GB").forEach { u -> PChip(unit == u, u) { unit = u } }
            }
            ZipInfo(tr("Content", "İçerik"), zipKind(files))
            ZipInfo(tr("Items", "Öğe"), est?.items?.toString() ?: "…")
            ZipInfo(tr("Size", "Boyut"), est?.let { exSize(it.bytes) } ?: "…")
            ZipInfo(tr("Estimated archive", "Tahmini arşiv"), est?.let { "≈ " + exSize(it.packed) } ?: "…")
        } },
        confirmButton = { TextButton({ val n = name.trim().removeSuffix(".zip").removeSuffix(".7z"); val bytes = if (split) ((amount.toDoubleOrNull() ?: 100.0) * (if (unit == "GB") 1024.0 * 1024 * 1024 else 1024.0 * 1024)).toLong() else 0L; if (n.isNotBlank() && (!split || bytes >= 1024 * 1024)) onStart(n, kind, bytes, if (kind == "zip") password else "") }) { Text(tr("Compress", "Sıkıştır")) } },
        dismissButton = { TextButton(onDismiss) { Text(tr("Cancel", "İptal")) } })
}

@Composable
private fun ZipInfo(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = T.sub, fontSize = 13.sp)
        Text(value, color = T.text, fontSize = 13.sp)
    }
}

/** A bar with a percentage and a cross at the end; the bar eases to each new value. */
@Composable
private fun JobLine(title: String, frac: Float, left: String = "", onCancel: () -> Unit) {
    val shown by androidx.compose.animation.core.animateFloatAsState(frac.coerceIn(0f, 1f), androidx.compose.animation.core.tween(300), label = "job")
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row {
                Text(title, Modifier.weight(1f), color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                // the time left and the percent stay at the right end whatever the length of the name (a long name hid them)
                if (left.isNotEmpty()) Text("  $left", color = T.text, fontSize = 12.sp, maxLines = 1)
                Text("  ${(shown * 100).toInt()}%", color = T.text, fontSize = 12.sp, maxLines = 1)
            }
            androidx.compose.material3.LinearProgressIndicator(progress = { shown }, modifier = Modifier.fillMaxWidth().padding(top = 3.dp), color = com.umutk.pulse.Look.accent, trackColor = T.line)
        }
        Box(Modifier.size(36.dp).clickable(onClick = onCancel), contentAlignment = androidx.compose.ui.Alignment.Center) { com.umutk.pulse.PIcon("close", T.text, 20.dp) }
    }
}

/** One running compression in the Files status line; it goes on when this screen is closed, and its notification shows it too. */
@Composable
fun ZipProgressLine(job: ZipJob) {
    val done by job.done.collectAsState()
    JobLine(tr("Compressing ${job.name}", "${job.name} sıkıştırılıyor"), if (job.total > 0) done.toFloat() / job.total else 0f) { job.cancelled = true }
}

/** The running copies, moves, deletes and extractions of [FileJobs], each with a bar and a cross, refreshed a few times a second. */
@Composable
fun FileJobLines() {
    var tick by remember { mutableStateOf(0) }
    // only on screen, and slowly while nothing is being copied
    com.umutk.pulse.LaunchedVisible(Unit) { while (true) { delay(if (FileJobs.running().isEmpty()) 1000L else 250L); tick++ } }
    val jobs = remember(tick) { FileJobs.running() }
    jobs.forEach { j ->
        val progress = if (j.total > 0) j.done.get().toFloat() / j.total else 0f
        JobLine(j.title, if (j.finalizing && progress >= 1f) .99f else progress, j.left()) { j.cancelled = true }
    }
}

/** What the box shows before the zip: items, the size now, and the size the zip should come to (a guess from the file types). */
class ZipEstimate(val items: Int, val bytes: Long, val packed: Long)

/** Types that are already compressed: zipping them saves almost nothing. */
private val ZC_PACKED = setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "mp3", "m4a", "aac", "ogg", "opus", "flac", "mp4", "mkv", "webm", "mov", "avi", "3gp",
    "zip", "7z", "rar", "gz", "xz", "bz2", "zst", "apk", "apks", "apkm", "xapk", "docx", "xlsx", "pptx", "odt", "ods", "odp", "jar", "aab")
/** Text-like types: they shrink to about a quarter. */
private val ZC_TEXT = setOf("txt", "md", "html", "htm", "css", "js", "json", "xml", "csv", "log", "kt", "java", "py", "sql", "svg", "srt", "lrc", "ini", "cfg", "conf", "yml", "yaml")

private fun zipRatio(ext: String): Double = when (ext) {
    in ZC_PACKED -> 1.0
    in ZC_TEXT -> 0.25
    else -> 0.6
}

internal fun zipEstimate(files: List<File>): ZipEstimate {
    var items = 0
    var bytes = 0L
    var packed = 0.0
    for (f in files) f.walkTopDown().forEach { e ->
        items++
        if (e.isFile) {
            val s = e.length()
            bytes += s
            packed += s * zipRatio(e.extension.lowercase())
        }
    }
    return ZipEstimate(items, bytes, packed.toLong())
}

private fun zipKind(files: List<File>): String {
    if (files.size == 1) {
        val f = files[0]
        return when {
            f.isDirectory -> tr("Folder", "Klasör")
            f.extension.isEmpty() -> tr("File", "Dosya")
            else -> "${f.extension.uppercase()} " + tr("file", "dosyası")
        }
    }
    val dirs = files.count { it.isDirectory }
    return tr("${files.size} items: $dirs folders, ${files.size - dirs} files", "${files.size} öğe: $dirs klasör, ${files.size - dirs} dosya")
}
