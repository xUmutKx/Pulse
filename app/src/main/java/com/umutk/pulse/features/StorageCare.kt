package com.umutk.pulse.features

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.core.app.NotificationCompat
import com.umutk.pulse.tr
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * The storage housekeeping of Files: the automatic sweep of Pulse's own temporary files, the list of places the cleaners never
 * touch, the low-space notification, and the switches of the storage tools. All settings are in the Files preferences
 * (care_* keys), so it never depends on Pulse's own settings and both processes see the same.
 */
object StorageCare {
    private const val DAY = 24L * 3600_000L

    private fun sp(c: Context) = com.umutk.pulse.filesPrefs(c)

    /** A switch of the storage tools; every one is on until it is turned off. */
    fun on(c: Context, key: String): Boolean = sp(c).getBoolean("care_$key", true)
    fun setOn(c: Context, key: String, v: Boolean) {
        sp(c).edit().putBoolean("care_$key", v).apply()
        if (key == LOW_SPACE) LowSpaceWorker.schedule(c)
        if (key == GROWTH) runCatching {
            // off: nothing more is recorded and what was recorded goes
            val mark = File(c.filesDir, "growth.off")
            if (v) mark.delete() else { mark.writeText("1"); File(c.filesDir, "growth_now.tsv").delete(); File(c.filesDir, "growth_prev.tsv").delete() }
        }
    }

    const val SWEEP = "sweep"
    const val LOW_SPACE = "lowspace"
    const val GROWTH = "growth"
    const val PHOTOS = "photos"
    const val TABS = "tabs"
    const val DUAL = "dual"
    const val VERIFY = "verify"
    const val CHMOD = "chmod"
    const val LEFTOVERS = "leftovers"

    /** Free space under this share of the storage (percent) counts as "getting full". */
    fun lowPercent(c: Context): Int = sp(c).getInt("care_low_pct", 10)
    fun setLowPercent(c: Context, v: Int) { sp(c).edit().putInt("care_low_pct", v).apply() }

    // ------------------------------------------------------------------ never touch

    /** Folders, files and apps ("pkg:com.x") the cleaners leave alone. */
    fun never(c: Context): Set<String> = sp(c).getStringSet("care_never", null)?.toSet().orEmpty()
    private fun setNever(c: Context, s: Set<String>) { sp(c).edit().putStringSet("care_never", s).commit() }
    fun addNever(c: Context, entry: String) {
        val e = entry.trim().let { if (it.startsWith("pkg:")) it else it.trimEnd('/') }
        if (e.isNotEmpty() && e != "pkg:") setNever(c, never(c) + e)
    }
    fun removeNever(c: Context, entry: String) = setNever(c, never(c) - entry)

    /** [path] is on the list (itself, inside a listed folder, or a folder of a listed app). */
    fun skipped(list: Set<String>, path: String): Boolean = list.any { e ->
        if (e.startsWith("pkg:")) { val p = e.removePrefix("pkg:"); path.endsWith("/$p") || path.contains("/$p/") }
        else path == e || path.startsWith("$e/")
    }

    /** Deleting [path] would touch something on the list: it is on it, or it is a folder that holds a listed item. */
    fun protects(list: Set<String>, path: String): Boolean = list.isNotEmpty() && (skipped(list, path) || list.any { it.startsWith("$path/") })

    // ------------------------------------------------------------------ free space

    /** Total and free bytes of the phone's storage; zeros when the system will not say. */
    fun space(c: Context): Pair<Long, Long> {
        for (p in listOf(Environment.getExternalStorageDirectory().path, Environment.getDataDirectory().path, c.filesDir.path)) {
            val s = runCatching { StatFs(p).let { it.totalBytes to it.availableBytes } }.getOrNull() ?: continue
            if (s.first > 0L) return s
        }
        return 0L to 0L
    }

    // ------------------------------------------------------------------ start

    @Volatile private var started = false

    /** Once per process start: the slow work waits a while, runs on a low-priority thread and at most once a day. */
    fun startup(c: Context) {
        val app = c.applicationContext ?: c
        StorageGrowth.dir = runCatching { app.filesDir }.getOrNull()
        if (started) return
        started = true
        if (Build.VERSION.SDK_INT >= 28) {
            val proc = android.app.Application.getProcessName()
            if (proc != app.packageName && !proc.endsWith(":files")) return
        }
        Thread {
            runCatching {
                android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND)
                Thread.sleep(20_000)
                LowSpaceWorker.schedule(app)
                val stamp = File(app.filesDir, "care.sweep")
                if (System.currentTimeMillis() - stamp.lastModified() < DAY) return@runCatching
                stamp.writeText("1")
                if (on(app, SWEEP)) { sweep(app); trim(app, false) }
                TempCopies.sweep(app)
                // the bin's 30 days: purged even when the bin page is never opened (asking for its items does it)
                if (com.umutk.pulse.Compat.isStorageManager()) RecycleBin.items()
            }
        }.start()
    }

    /** A cache folder Pulse fills with copies it can make again: files older than [days] go, and the oldest ones over [maxMb]. */
    private class Sweep(val dir: String, val days: Int, val maxMb: Int)

    private val SWEEPS = listOf(
        Sweep("mediatools", 2, 500), Sweep("opened", 3, 500), Sweep("remote", 3, 500), Sweep("arc", 2, 500),
        Sweep("open", 3, 300), Sweep("office", 7, 200), Sweep("share", 2, 300), Sweep("notes_export", 7, 100),
        Sweep("restore", 1, 100), Sweep("undo", 2, 500),
        Sweep("arcthumb", 30, 100), Sweep("thumbs", 60, 200), Sweep("remote_thumbs", 30, 100), Sweep("prev", 30, 100), Sweep("prev_apk", 30, 100),
    )

    /** Files some process of Pulse has open right now. */
    private fun openFiles(): Set<String> {
        val out = HashSet<String>()
        File("/proc").listFiles()?.filter { it.name.all(Char::isDigit) }?.forEach { p ->
            File(p, "fd").listFiles()?.forEach { fd -> runCatching { out += File(android.system.Os.readlink(fd.path)).name } }
        }
        return out
    }

    /** When the file last changed here: a copy keeps the date of its original, so the change time of the inode counts too. */
    private fun touched(f: File): Long = maxOf(f.lastModified(), runCatching { android.system.Os.lstat(f.path).st_ctime * 1000L }.getOrDefault(0L))

    /** Sweeps Pulse's own temporary files. Only the listed cache folders and the studio's export copies; never files in use. */
    fun sweep(c: Context): Long {
        val cache = c.cacheDir ?: return 0L
        val now = System.currentTimeMillis()
        val busy = openFiles()
        var freed = 0L
        fun drop(f: File) { val n = f.length(); if (f.name !in busy && f.delete()) freed += n }
        for (s in SWEEPS) {
            val root = File(cache, s.dir)
            if (!root.isDirectory) continue
            val left = ArrayList<Pair<File, Long>>()
            root.walkBottomUp().onEnter { !com.umutk.pulse.Compat.isLink(it) }.forEach { f ->
                if (f.isFile) {
                    val t = touched(f)
                    if (now - t > s.days * DAY) drop(f) else left += f to t
                } else if (f != root && f.list()?.isEmpty() == true && now - touched(f) > DAY) f.delete()
            }
            var total = left.sumOf { it.first.length() }
            val cap = s.maxMb * 1024L * 1024L
            for ((f, t) in left.sortedBy { it.second }) {
                if (total <= cap) break
                // something just written may still be on its way out to another app
                if (now - t < 3600_000L) break
                total -= f.length(); drop(f)
            }
        }
        cache.listFiles()?.filter { it.isFile && it.name.startsWith("studio_") && now - touched(it) > 3 * DAY }?.forEach { drop(it) }
        return freed
    }

    /** What the app keeps only to be quicker and makes again by itself: the cache folders, the web pages' own caches and the packages the terminal's Linux has already installed. Never a file in use. */
    private fun spare(c: Context): List<File> {
        val out = ArrayList<File>()
        listOfNotNull(c.cacheDir, c.externalCacheDir).forEach { r -> r.listFiles()?.let { out += it } }
        c.dataDir().listFiles()?.filter { it.name.startsWith("app_webview") || it.name.startsWith("app_ytx") }?.forEach { w ->
            w.walkTopDown().maxDepth(4).filter { it.isDirectory && it.name in setOf("Cache", "HTTP Cache", "Code Cache", "GPUCache", "GrShaderCache", "ShaderCache", "CacheStorage", "ScriptCache") }.forEach { out += it }
        }
        out += File(LinuxEnv.prefix(c), "var/cache/apt/archives")
        return out
    }
    private fun Context.dataDir() = File(applicationInfo.dataDir)
    private fun files(f: File) = f.walkTopDown().onEnter { !com.umutk.pulse.Compat.isLink(it) }.filter { it.isFile && !com.umutk.pulse.Compat.isLink(it) }
    fun spareBytes(c: Context): Long = runCatching { spare(c).sumOf { r -> files(r).sumOf { it.length() } } }.getOrDefault(0L)
    /** [all]: everything of it, now (the button). Otherwise, once a day, what nobody touched for ten days and the installed packages. */
    fun trim(c: Context, all: Boolean): Long {
        val busy = openFiles(); val now = System.currentTimeMillis(); var freed = 0L
        for (r in spare(c)) files(r).toList().forEach { f -> val age = now - touched(f)
            if (f.name in busy || age < (if (all) 60_000L else if (r.name == "archives") DAY else 10 * DAY)) return@forEach
            val n = f.length(); if (f.delete()) freed += n }
        return freed
    }
}

/**
 * One notification when the storage gets full. It looks every twelve hours (cheap: one StatFs), says it once, and only says
 * it again after the space went back up and fell again, never more than once a week.
 */
class LowSpaceWorker(c: Context, p: androidx.work.WorkerParameters) : androidx.work.CoroutineWorker(c, p) {
    override suspend fun doWork(): Result {
        runCatching { check(applicationContext) }
        return Result.success()
    }

    private fun check(c: Context) {
        if (!StorageCare.on(c, StorageCare.LOW_SPACE)) return
        val (total, free) = StorageCare.space(c)
        if (total <= 0L) return
        val line = total / 100 * StorageCare.lowPercent(c)
        val sp = com.umutk.pulse.filesPrefs(c)
        if (free >= line) {
            // well clear of the line again: the next time it fills up is news
            if (free >= line + total / 50 && sp.getBoolean("care_low_told", false)) sp.edit().putBoolean("care_low_told", false).apply()
            return
        }
        if (sp.getBoolean("care_low_told", false) || System.currentTimeMillis() - sp.getLong("care_low_at", 0L) < 7L * 24 * 3600_000L) return
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 24 && !nm.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel("storage_care", tr("Storage", "Depolama"), NotificationManager.IMPORTANCE_DEFAULT))
        val open = Intent(c, com.umutk.pulse.FilesActivity::class.java).putExtra("pulse_care", "cleanup").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val n = NotificationCompat.Builder(c, "storage_care")
            .setSmallIcon(com.umutk.pulse.R.drawable.ic_notif_pulse)
            .setContentTitle(tr("Storage is almost full", "Depolama dolmak üzere"))
            .setContentText(tr("${exSize(free)} free of ${exSize(total)}", "${exSize(total)} içinde ${exSize(free)} boş"))
            .setContentIntent(PendingIntent.getActivity(c, 7301, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .setAutoCancel(true)
            .build()
        nm.notify(7301, n)
        sp.edit().putBoolean("care_low_told", true).putLong("care_low_at", System.currentTimeMillis()).apply()
    }

    companion object {
        fun schedule(c: Context) {
            // of the apps built on their own only Files tells about the storage (not each one of them)
            if (com.umutk.pulse.BuildConfig.SOLO && com.umutk.pulse.BuildConfig.STANDALONE != "files") return
            runCatching {
                val wm = androidx.work.WorkManager.getInstance(c)
                if (!StorageCare.on(c, StorageCare.LOW_SPACE)) { wm.cancelUniqueWork("low_space"); return }
                val req = androidx.work.PeriodicWorkRequestBuilder<LowSpaceWorker>(12, TimeUnit.HOURS)
                    .setConstraints(androidx.work.Constraints.Builder().setRequiresBatteryNotLow(true).build()).build()
                wm.enqueueUniquePeriodicWork("low_space", androidx.work.ExistingPeriodicWorkPolicy.KEEP, req)
            }
        }
    }
}

/**
 * What grew: each measurement of the storage leaves the folder sizes (down to four levels, 1 MB and up) on disk, and the one
 * before it is kept beside it. A measurement within an hour of the last one replaces it instead of becoming the new baseline.
 */
object StorageGrowth {
    @Volatile var dir: File? = null

    class Grown(val path: String, val now: Long, val grew: Long)
    class Report(val since: Long, val until: Long, val rows: List<Grown>)

    private fun now() = dir?.let { File(it, "growth_now.tsv") }
    private fun prev() = dir?.let { File(it, "growth_prev.tsv") }

    internal fun record(snap: StorageScan.Snapshot) {
        if (dir?.let { File(it, "growth.off").exists() } == true) return
        val cur = now() ?: return
        val old = prev() ?: return
        runCatching {
            if (cur.isFile && (!old.isFile || System.currentTimeMillis() - cur.lastModified() > 3600_000L)) { old.delete(); cur.renameTo(old) }
            val depth = snap.root.count { it == '/' } + 4
            val text = StringBuilder()
            text.append(snap.root).append('\n')
            snap.parts().first.forEach { (p, v) -> if (v >= 1024 * 1024 && p.count { it == '/' } <= depth && '\n' !in p) text.append(v).append('\t').append(p).append('\n') }
            val tmp = File(cur.path + ".tmp")
            tmp.writeText(text.toString())
            tmp.renameTo(cur)
        }
    }

    private fun read(f: File): Pair<String, Map<String, Long>> {
        val lines = f.readLines()
        val m = HashMap<String, Long>()
        lines.drop(1).forEach { l -> val t = l.indexOf('\t'); if (t > 0) l.substring(0, t).toLongOrNull()?.let { m[l.substring(t + 1)] = it } }
        return lines.firstOrNull().orEmpty() to m
    }

    /** The folders that grew between the last two measurements, biggest growth first; null until there are two. */
    fun report(): Report? = runCatching {
        val cur = now()?.takeIf { it.isFile } ?: return null
        val old = prev()?.takeIf { it.isFile } ?: return null
        val (root, a) = read(cur)
        val (root0, b) = read(old)
        if (root != root0) return null
        val grew = a.mapValues { (p, v) -> v - (b[p] ?: 0L) }.filter { it.key != root && it.value >= 1024 * 1024 }
        // a folder whose growth is nearly all one sub-folder says nothing more than that sub-folder does
        val biggestChild = HashMap<String, Long>()
        grew.forEach { (p, g) -> val up = p.substringBeforeLast('/'); if (g > (biggestChild[up] ?: 0L)) biggestChild[up] = g }
        val rows = grew.filter { (p, g) -> (biggestChild[p] ?: 0L) < g * 9 / 10 }
            .map { (p, g) -> Grown(p, a.getValue(p), g) }.sortedByDescending { it.grew }.take(100)
        Report(old.lastModified(), cur.lastModified(), rows)
    }.getOrNull()
}
