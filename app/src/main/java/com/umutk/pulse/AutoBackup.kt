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
 * A copy of the data every week without asking (on by default): two zips in Download/Pulse backup, one of the app (DataBackup) and one of the keyboard (KeyboardBackup),
 * the last [KEEP] of each (about a month). They live outside the app's own folders, so they stay when the app is removed and installed again.
 * On/off and the time of the last run are plain marker files in filesDir, so every process (Pulse, the keyboard, the extra apps) sees the same.
 */
object AutoBackup {
    /** The newest ones always stay (in case they are needed); the rest go once they are two weeks old. */
    private const val KEEP = 2
    private const val MAX_AGE = 14L * 24 * 60 * 60 * 1000
    private const val FOLDER = "Pulse/Backup"
    // once a week, on by default
    private const val WEEK = 6L * 24 * 3600_000L

    private fun off(c: Context) = File(c.filesDir, "autobackup.off")
    private fun stamp(c: Context) = File(c.filesDir, "autobackup.last")

    fun enabled(c: Context) = !off(c).exists()
    fun setEnabled(c: Context, on: Boolean) { if (on) off(c).delete() else off(c).writeText("1") }
    fun lastRun(c: Context): Long = stamp(c).takeIf { it.exists() }?.lastModified() ?: 0L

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
            // not on a nearly full phone
            if (c.filesDir.usableSpace < 2L shl 30) return
            runCatching { tried.writeText("1") }
            run(c)
        } finally { busy.set(false) }
    }

    /** Writes both zips now; returns true when at least the app zip was saved. */
    fun run(c: Context): Boolean {
        val day = SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.US).format(Date())
        val app = runCatching { save(c, "pulse-$day.zip", "pulse-") { DataBackup.export(c, it) } }.getOrDefault(false)
        runCatching { save(c, "pulse-keyboard-$day.zip", "pulse-keyboard-") { com.umutk.pulse.extras.keyboard.KeyboardBackup.write(c, it) } }
        if (app) runCatching { stamp(c).apply { writeText(day) }.setLastModified(System.currentTimeMillis()) }
        return app
    }

    private fun save(c: Context, name: String, prefix: String, write: (OutputStream) -> Unit): Boolean {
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
            runCatching {
                val old = ArrayList<Pair<String, android.net.Uri>>()
                val ages = HashMap<String, Long>()
                c.contentResolver.query(MediaStore.Downloads.EXTERNAL_CONTENT_URI, arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.DATE_ADDED),
                    "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?", arrayOf("$rel%", "$prefix%"), null)?.use { q ->
                    while (q.moveToNext()) {
                        val n = q.getString(1)
                        // "pulse-" must not pick up the keyboard zips
                        if (prefix == "pulse-" && n.startsWith("pulse-keyboard-")) continue
                        old += n to android.content.ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, q.getLong(0))
                        ages[n] = q.getLong(2) * 1000L
                    }
                }
                val now = System.currentTimeMillis()
                old.sortedByDescending { it.first }.drop(KEEP).filter { now - (ages[it.first] ?: now) > MAX_AGE }.forEach { runCatching { c.contentResolver.delete(it.second, null, null) } }
            }
            return true
        }
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), FOLDER).apply { mkdirs() }
        if (!dir.isDirectory) return false
        ok = File(dir, name).outputStream().use { write(it); true }
        dir.listFiles { f -> f.name.startsWith(prefix) && (prefix != "pulse-" || !f.name.startsWith("pulse-keyboard-")) }
            ?.sortedByDescending { it.name }?.drop(KEEP)?.filter { System.currentTimeMillis() - it.lastModified() > MAX_AGE }?.forEach { it.delete() }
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
