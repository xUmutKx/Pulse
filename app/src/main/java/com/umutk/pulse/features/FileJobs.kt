package com.umutk.pulse.features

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
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.umutk.pulse.MainActivity
import com.umutk.pulse.tr
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val FJ_CH_RUN = "fileops_run"
private const val FJ_CH_END = "fileops_end"
private const val FJ_ID_RUN = 7611
private const val FJ_ID_END = 7700
private const val FJ_ACT_CANCEL = "com.umutk.pulse.FILEOPS_CANCEL"
private const val FJ_ACT_PAUSE = "com.umutk.pulse.FILEOPS_PAUSE"

/** One running copy or delete. [total] and [done] count bytes (copy) or items (delete). */
class FileJob(val id: Int, val title: String, val total: Long) {
    val done = AtomicLong(0)
    @Volatile var cancelled = false
    /** What a tap on the notification opens (null: nothing while it runs, Pulse when it is done). */
    @Volatile var open: Intent? = null
    /** A conversion cannot wait in the middle: it has no pause button. */
    @Volatile var canPause = true
    @Volatile var finalizing = false
    /** Held while the copy waits between two blocks; the notification button (or the file manager) switches it. */
    @Volatile var paused = false
    private val started = android.os.SystemClock.elapsedRealtime()
    /** About how long is left, from the speed so far ("2 min left"); empty at the start or when unknown. */
    fun left(): String {
        val d = done.get(); if (total <= 0 || d <= 0 || paused) return ""
        val ms = android.os.SystemClock.elapsedRealtime() - started; if (ms < 1500) return ""
        val rest = ((total - d).coerceAtLeast(0) * ms / d) / 1000
        return if (rest >= 3600) tr("${rest / 3600} h ${rest % 3600 / 60} min left", "${rest / 3600} sa ${rest % 3600 / 60} dk kaldı")
        else if (rest >= 60) tr("${rest / 60} min ${rest % 60} s left", "${rest / 60} dk ${rest % 60} sn kaldı") else tr("$rest s left", "$rest sn kaldı")
    }
}

/**
 * Long file operations (a big copy, a delete of many files) report their progress in a notification and keep the process alive in the
 * background, like the compressor does. Short ones never start a job.
 */
object FileJobs {
    private val list = CopyOnWriteArrayList<FileJob>()
    private var seq = 0

    fun running(): List<FileJob> = list.toList()

    /** File work outlives the screen that started it: the screen turning off or the window closing does not stop an extraction or a copy. */
    val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main)
    private var wake: android.os.PowerManager.WakeLock? = null

    fun begin(ctx: Context, title: String, total: Long): FileJob {
        val c = ctx.applicationContext
        val job = FileJob(++seq, title, total)
        list += job
        // the processor keeps running with the screen off while a job is under way (released when the last one ends, at most an hour)
        runCatching { if (wake?.isHeld != true) wake = c.getSystemService(android.os.PowerManager::class.java).newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "pulse:files").apply { setReferenceCounted(false); acquire(60 * 60_000L) } }
        runCatching { ContextCompat.startForegroundService(c, Intent(c, FileOpService::class.java)) }
        return job
    }

    fun cancelAll() { list.forEach { it.cancelled = true } }

    /** Pauses every running job, or lets them go on when they were paused. */
    fun togglePause() { val can = list.filter { it.canPause }; val on = can.none { it.paused }; can.forEach { it.paused = on } }

    /** Ends the job: its progress goes away and a short result is posted. */
    fun end(ctx: Context, job: FileJob, text: String, stay: Boolean = false) {
        list -= job
        if (list.isEmpty()) runCatching { wake?.takeIf { it.isHeld }?.release(); wake = null }
        val c = ctx.applicationContext
        val nm = c.getSystemService(NotificationManager::class.java)
        if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel(FJ_CH_END, tr("Finished file operations", "Biten dosya işlemleri"), NotificationManager.IMPORTANCE_DEFAULT)) else Unit
        val open = PendingIntent.getActivity(c, job.id, job.open ?: Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        nm.notify(FJ_ID_END + job.id, NotificationCompat.Builder(c, FJ_CH_END).setSmallIcon(com.umutk.pulse.R.drawable.ic_notif_download_done)
            .setContentTitle(job.title).setContentText(text).setAutoCancel(true).setSilent(true).apply { if (!stay) setTimeoutAfter(4000L) }.setContentIntent(open).build())
    }

    /** The bytes of a file or of everything under a folder. */
    fun treeSize(f: File): Long = if (f.isFile) f.length() else f.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    /**
     * Copies [src] to [dst] (a file or a whole folder), counting the bytes into [job] as they go. Stops quietly when the job is cancelled.
     * A folder is laid out first, then its files are copied six at a time (shared storage answers each file slowly, so side by side is far
     * faster for many small files); each file goes through the kernel (FileChannel.transferTo) in 8 MB steps instead of a read/write loop.
     */
    fun copyTree(src: File, dst: File, job: FileJob?) {
        if (job?.cancelled == true) return
        if (!src.isDirectory) { copyFile(src, dst, job); return }
        val pairs = ArrayList<Pair<File, File>>()
        // the whole tree is read first and only then laid out, so the new folders are never walked into; a folder that cannot be read is skipped, not the whole copy
        val all = src.walkTopDown().onFail { _, _ -> }.toList()
        all.forEach { f ->
            val t = File(dst, f.relativeTo(src).path)
            if (f.isDirectory) t.mkdirs() else pairs += f to t
        }
        if (pairs.size <= 2) { pairs.forEach { (f, t) -> copyFile(f, t, job) }; return }
        val pool = java.util.concurrent.Executors.newFixedThreadPool(6)
        try {
            // the big ones first, so one large file at the end does not leave the other threads idle
            val err = java.util.concurrent.atomic.AtomicReference<Throwable?>(null)
            pairs.sortedByDescending { it.first.length() }.map { (f, t) -> pool.submit { if (job?.cancelled != true) runCatching { copyFile(f, t, job) }.onFailure { err.compareAndSet(null, it) } } }.forEach { runCatching { it.get() } }
            err.get()?.let { throw it }
        } finally { pool.shutdown() }
    }

    /** FileChannel transfer (a file channel, available on every Android). */
    private fun chunk(i: java.nio.channels.FileChannel, o: java.nio.channels.FileChannel, pos: Long, n: Long): Long = o.transferFrom(i, pos, n)

    private fun copyFile(src: File, dst: File, job: FileJob?) {
        dst.parentFile?.mkdirs()
        java.io.FileInputStream(src).channel.use { i ->
            java.io.FileOutputStream(dst).channel.use { o ->
                val size = i.size()
                var pos = 0L
                while (pos < size && job?.cancelled != true) {
                    while (job?.paused == true && !job.cancelled) Thread.sleep(150)
                    val n = chunk(i, o, pos, minOf(8L shl 20, size - pos))
                    // a channel that moves nothing (some filesystems): the plain loop finishes the rest
                    if (n <= 0L) { streamRest(src, o, pos, job); return }
                    pos += n
                    job?.done?.addAndGet(n)
                }
            }
        }
        runCatching { dst.setLastModified(src.lastModified()) }
    }

    private fun streamRest(src: File, o: java.nio.channels.FileChannel, from: Long, job: FileJob?) {
        src.inputStream().use { i ->
            i.skip(from)
            val buf = ByteArray(1 shl 20)
            while (job?.cancelled != true) {
                val n = i.read(buf); if (n < 0) break
                o.write(java.nio.ByteBuffer.wrap(buf, 0, n)); job?.done?.addAndGet(n.toLong())
            }
        }
    }

    /** Deletes [files] for good. Many items show a progress notification; a handful go quietly. */
    fun deleteTracked(ctx: Context, all: List<File>) {
        // locked against deletion: left out
        FilesKeep.init(ctx)
        val kept = FilesKeep.blocked(all)
        val files = if (kept.isEmpty()) all else all.filter { it !in kept }
        if (files.isEmpty()) return
        // no walk before deleting (counting a big folder took as long as deleting it): progress counts the selected items
        val total = files.size.toLong()
        if (total <= 3 && files.none { it.isDirectory }) { files.forEach { deleteHard(it) }; scanGone(ctx, files); return }
        val job = begin(ctx, tr("Deleting", "Siliniyor"), total)
        // shared storage answers each delete slowly (FUSE): many deletes side by side, and a folder goes to the native rm, which is far faster than walking it here
        val pool = java.util.concurrent.Executors.newFixedThreadPool(12)
        try {
            files.map { f ->
                pool.submit {
                    if (job.cancelled) return@submit
                    deleteHard(f)
                    job.done.incrementAndGet()
                }
            }.forEach { runCatching { it.get() } }
        } finally { pool.shutdown() }
        scanGone(ctx, files)
        end(ctx, job, if (job.cancelled) tr("Delete cancelled", "Silme iptal edildi") else tr("Deleted $total items", "$total öğe silindi"))
    }

    /**
     * Deletes [f] for good. Shared storage (FUSE) can refuse the last step for a moment (the empty folder, or a file the media index still holds),
     * which left an empty 0 B entry behind in the list: what is still there is tried again a few times.
     */
    fun deleteHard(f0: File) {
        // a row listed through root (/data, Android/data) always answers "exists" and Android cannot touch it: only root's rm reaches it (it was tried six times and stayed)
        val f = File(f0.path)
        if (!f.exists() && f0.exists()) { rootRm(f0.path); return }
        repeat(6) { n ->
            if (!f.exists()) return
            if (f.isDirectory) {
                runCatching { ProcessBuilder("rm", "-rf", f.absolutePath).redirectErrorStream(true).start().apply { inputStream.readBytes() }.waitFor() }
                if (f.exists()) f.deleteRecursively()
            } else f.delete()
            if (f.exists() && n < 5) Thread.sleep(120L * (n + 1))
        }
        // what plain deletes cannot remove (another app's folder, a file the system holds) goes through root or Shizuku when either is there
        if (f.exists()) rootRm(f.path)
    }

    private fun rootRm(path: String) {
        val q = "'" + path.replace("'", "'\\''") + "'"
        runCatching { if (com.umutk.pulse.Shell.root == true) com.umutk.pulse.Shell.runRoot("rm -rf $q", com.umutk.pulse.Shell.rootMode) else if (com.umutk.pulse.Shell.shizukuOk()) com.umutk.pulse.Shell.run("rm -rf $q") }
    }

    /** Tells the media index the files are gone, so Recent and the Files home drop them at once (they kept a row for a deleted file). */
    fun scanGone(ctx: Context, files: List<File>) {
        val paths = files.filter { !it.exists() }.map { it.path }
        if (paths.isNotEmpty()) runCatching { android.media.MediaScannerConnection.scanFile(ctx.applicationContext, paths.toTypedArray(), null, null) }
    }
}

/** Keeps the process alive while a file operation runs, and shows its progress in one notification. */
class FileOpService : Service() {
    private var watching = false
    private var lastId = 0
    private var lock: PowerManager.WakeLock? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastId = startId
        val nm = getSystemService(NotificationManager::class.java)
        if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel(FJ_CH_RUN, tr("File operations", "Dosya işlemleri"), NotificationManager.IMPORTANCE_LOW)) else Unit
        if (intent?.action == FJ_ACT_CANCEL) FileJobs.cancelAll()
        if (intent?.action == FJ_ACT_PAUSE) FileJobs.togglePause()
        val fg = runCatching {
            if (Build.VERSION.SDK_INT >= 34) startForeground(FJ_ID_RUN, note(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(FJ_ID_RUN, note())
        }
        if (fg.isFailure) { stopSelf(startId); return START_NOT_STICKY }
        if (lock == null) lock = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pulse:fileops").apply { setReferenceCounted(false) }
        if (lock?.isHeld == false) lock?.acquire(6 * 60 * 60 * 1000L)
        if (!watching) {
            watching = true
            CoroutineScope(Dispatchers.Main).launch {
                while (FileJobs.running().isNotEmpty()) { nm.notify(FJ_ID_RUN, note()); delay(600) }
                // the progress notification goes with the last job (only the short "done" one stays, for a few seconds)
                runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }; nm.cancel(FJ_ID_RUN)
                watching = false
                if (lock?.isHeld == true) lock?.release()
                stopSelfResult(lastId)
            }
        }
        return START_NOT_STICKY
    }

    private fun note(): Notification {
        val b = NotificationCompat.Builder(this, FJ_CH_RUN).setSmallIcon(android.R.drawable.stat_notify_sync)
            .setOngoing(true).setOnlyAlertOnce(true).setSilent(true).setPriority(NotificationCompat.PRIORITY_LOW)
        val job = FileJobs.running().firstOrNull() ?: return b.setContentTitle("Pulse").setContentText(tr("Done", "Bitti")).build()
        val progress = if (job.total > 0) (job.done.get() * 100 / job.total).toInt().coerceIn(0, 100) else 0
        val pct = if (job.finalizing && progress >= 100) 99 else progress
        val more = FileJobs.running().size - 1
        val cancel = PendingIntent.getService(this, job.id, Intent(this, FileOpService::class.java).setAction(FJ_ACT_CANCEL), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val pause = PendingIntent.getService(this, job.id + 5000, Intent(this, FileOpService::class.java).setAction(FJ_ACT_PAUSE), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        // (the line beside the app's name shows in the folded notification too)
        return b.setSubText("$pct%").setContentTitle(job.title).setContentText((if (job.paused) tr("Paused", "Duraklatıldı") + " · " else "") + "$pct%" + job.left().let { if (it.isEmpty()) "" else " · $it" } + (if (more > 0) " · +$more" else ""))
            .setProgress(100, pct, false).setOngoing(true).addExtras(android.os.Bundle().apply { putBoolean("android.requestPromotedOngoing", true); putCharSequence("android.shortCriticalText", "$pct%") }).apply { if (job.canPause) addAction(0, if (job.paused) tr("Resume", "Devam") else tr("Pause", "Duraklat"), pause); job.open?.let { setContentIntent(PendingIntent.getActivity(this@FileOpService, job.id + 9000, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)) } }.addAction(0, tr("Cancel", "İptal"), cancel).build()
    }
}
