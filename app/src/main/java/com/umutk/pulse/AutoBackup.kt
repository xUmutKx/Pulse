package com.umutk.pulse

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A copy of the data every week without asking (on by default): two zips in Download/Pulse/Backup, one of the app (DataBackup) and one of the keyboard (KeyboardBackup):
 * each new one takes the old one's place (the user may keep more), and all together never pass 500 MB. They live outside the app's own folders, so they stay when the app is removed and installed again.
 * On/off and the time of the last run are plain marker files in filesDir, so every process (Pulse, the keyboard, the extra apps) sees the same.
 */
object AutoBackup {
    private const val FOLDER = "Pulse/Backup"
    // once a week, on by default
    private const val WEEK = 6L * 24 * 3600_000L

    private fun off(c: Context) = File(c.filesDir, "autobackup.off")
    private fun stamp(c: Context) = File(c.filesDir, "autobackup.last")

    fun enabled(c: Context) = !off(c).exists()
    fun setEnabled(c: Context, on: Boolean) { if (on) off(c).delete() else off(c).writeText("1") }
    fun lastRun(c: Context): Long = stamp(c).takeIf { it.exists() }?.lastModified() ?: 0L

    /** How many backups of each kind stay; a marker file like the others, so every process reads the same number. */
    val KEEP_CHOICES = listOf(1, 2, 3, 5, 10)
    private fun keepFile(c: Context) = File(c.filesDir, "autobackup.keep")
    fun keep(c: Context): Int = runCatching { keepFile(c).readText().trim().toInt() }.getOrDefault(1).coerceIn(1, 50)
    fun setKeep(c: Context, n: Int) { runCatching { keepFile(c).writeText(n.toString()) } }

    /** Deletes the older backups now (after the number was lowered). Blocking. */
    fun prune(c: Context) {
        val n = keep(c)
        // newest first; the app's and the keyboard's zips are counted apart
        list(c).sortedByDescending { it.name }.groupBy { it.name.startsWith("pulse-keyboard-") }.values.forEach { l -> l.drop(n).forEach { delete(c, it) } }
        // and all of them together stay under [MOST]: the oldest go first, the newest of each kind always stays
        val left = list(c).sortedByDescending { it.name.substringAfter("pulse-").removePrefix("keyboard-") }
        val newest = left.groupBy { it.name.startsWith("pulse-keyboard-") }.values.mapNotNull { it.firstOrNull() }.map { it.id }.toSet()
        var total = 0L
        for (b in left) { total += b.bytes; if (total > MOST && b.id !in newest) delete(c, b) }
    }
    private const val MOST = 500L * 1024 * 1024

    private val busy = java.util.concurrent.atomic.AtomicBoolean(false)
    private const val RETRY = 24 * 3600_000L

    /**
     * Runs a backup if it is on and the last one is old enough. Blocking: call off the main thread. It is asked at every closing of the keyboard:
     * one that is already running is not waited for (hundreds of threads stood in line behind it), and one that failed is tried again only the next day.
     */
    fun maybeRun(c: Context) {
        if (!busy.compareAndSet(false, true)) return
        try {
            val now = System.currentTimeMillis()
            val tried = File(c.filesDir, "autobackup.try")
            if (!enabled(c) || now - lastRun(c) < WEEK || now - tried.lastModified() < RETRY) return
            // on battery it waits for the charger, but not past two missed weeks
            if (!com.umutk.pulse.features.Lean.mayRunHeavy(c) && now - lastRun(c) < 3 * WEEK) return
            // not on a nearly full phone
            if (c.filesDir.usableSpace < 2L shl 30) return
            // another heavy job runs: asked again at the next closing
            com.umutk.pulse.features.HeavyGate.tryRun(c) {
                runCatching { tried.writeText("1") }
                run(c)
            }
        } finally { busy.set(false) }
    }

    /** Writes both zips now; returns true when at least the app zip was saved. */
    fun run(c: Context): Boolean {
        val day = SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.US).format(Date())
        val app = runCatching { save(c, "pulse-$day.zip") { DataBackup.export(c, it, auto = true) } }.getOrDefault(false)
        runCatching { save(c, "pulse-keyboard-$day.zip") { com.umutk.pulse.extras.keyboard.KeyboardBackup.write(c, it) } }
        if (app) runCatching { stamp(c).apply { writeText(day) }.setLastModified(System.currentTimeMillis()) }
        return app
    }

    private fun save(c: Context, name: String, write: (OutputStream) -> Unit): Boolean {
        val ok: Boolean
        if (Build.VERSION.SDK_INT >= 29) {
            val rel = Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER
            val v = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name); put(MediaStore.MediaColumns.MIME_TYPE, "application/zip")
                put(MediaStore.MediaColumns.RELATIVE_PATH, rel)
            }
            val uri = c.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v) ?: return false
            ok = runCatching { c.contentResolver.openOutputStream(uri)?.use { write(it) } != null }.getOrDefault(false)
            if (!ok) { runCatching { c.contentResolver.delete(uri, null, null) }; return false }
            // only the newest few stay (the ones this install can see)
            runCatching { prune(c) }
            return true
        }
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), FOLDER).apply { mkdirs() }
        if (!dir.isDirectory) return false
        ok = File(dir, name).outputStream().use { write(it); true }
        runCatching { prune(c) }
        return ok
    }

    /** One saved backup the user can see and delete. [id] is the MediaStore uri (Android 10+) or the file path. */
    class Saved(val name: String, val bytes: Long, val time: Long, val id: String)

    /** The backups in Download/Pulse backup that this install can see, newest first. */
    fun list(c: Context): List<Saved> = runCatching {
        if (Build.VERSION.SDK_INT >= 29) {
            val out = ArrayList<Saved>()
            c.contentResolver.query(MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.DATE_MODIFIED),
                "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?", arrayOf(Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER + "%", "pulse-%"), null)?.use { q ->
                while (q.moveToNext()) out += Saved(q.getString(1), q.getLong(2), q.getLong(3) * 1000L, android.content.ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, q.getLong(0)).toString())
            }
            out.sortedByDescending { it.time }
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), FOLDER)
            dir.listFiles { f -> f.name.startsWith("pulse-") }?.map { Saved(it.name, it.length(), it.lastModified(), it.path) }?.sortedByDescending { it.time }.orEmpty()
        }
    }.getOrDefault(emptyList())

    /** Deletes one saved backup; true when it is gone. */
    fun delete(c: Context, s: Saved): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= 29) c.contentResolver.delete(android.net.Uri.parse(s.id), null, null) > 0 else File(s.id).delete()
    }.getOrDefault(false)
}
