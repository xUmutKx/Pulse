package com.umutk.pulse

import android.content.Context
import java.io.File

/**
 * The big things Pulse downloads or makes for music and Game Hub (Canvas clips, artist pictures, picked covers, cover backups, Game Hub's
 * covers, boxes, screenshots and web games) are kept outside the app's data by default: in Download/Pulse/Data, so Android's "App data"
 * stays small. With no "All files" access, or when the person picks "Inside app data", they stay in the app's private files as before.
 * What is already there is moved once (at start and on every change of place).
 */
object BigFiles {
    /** The folders (by their old name under filesDir) that are kept outside app data. */
    val NAMES = listOf("canvas_clips", "artist_art", "music_covers", "cover_backup", "gamehub", "htmlgames",
        // downloaded assets: Linux wallpapers, offline maps and their styles, city transit networks, the Turkish word library, subtitles
        "linuxwalls3", "maps", "transit", "trlib", "subs")

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("big_files", Context.MODE_PRIVATE)

    /** 0 outside app data (Download/Pulse/Data, the default), 1 inside app data. */
    fun place(c: Context): Int = prefs(c).getInt("place", 0)

    /** True when the files go to Download/Pulse/Data now: the place says so and Pulse may write there. */
    fun outside(c: Context): Boolean = place(c) == 0 && runCatching { if (android.os.Build.VERSION.SDK_INT >= 30) android.os.Environment.isExternalStorageManager() else Compat.legacyStorage(c.applicationContext) }.getOrDefault(false)

    fun root(): File = PulseDirs.sub("Data")

    @Volatile private var marked = false
    private fun markRoot() {
        if (marked) return
        runCatching { val r = root(); r.mkdirs(); File(r, ".nomedia").let { if (!it.exists()) it.createNewFile() }; marked = true }
    }

    /** The answer of [dir] for a few seconds: the song and game lists ask for every row, and the access check is a call to the system. */
    private val memo = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, File>>()

    /** Where the folder [name] lives now. A folder whose move is not done yet (it still has files inside app data) is used where it is. */
    fun dir(c: Context, name: String): File {
        val now = android.os.SystemClock.elapsedRealtime()
        memo[name]?.let { (t, f) -> if (now - t < 5_000) return f }
        return find(c, name).also { memo[name] = now to it }
    }

    private fun find(c: Context, name: String): File {
        val inside = File(c.filesDir, name)
        if (!outside(c)) return inside
        if (!prefs(c).getBoolean("moved_$name", false) && inside.isDirectory && !inside.list().isNullOrEmpty()) return inside
        markRoot()
        return File(root(), name)
    }

    /** Bytes of these folders, wherever they are. */
    fun bytes(c: Context): Long = NAMES.sumOf { n ->
        listOf(File(c.filesDir, n), File(root(), n)).filter { it.isDirectory }.sumOf { d -> d.walkTopDown().filter { it.isFile }.sumOf { it.length() } }
    }

    /** Sets the place and moves every folder there (call off the main thread). */
    fun setPlace(c: Context, p: Int) {
        prefs(c).edit().putInt("place", p).apply()
        memo.clear()
        moveAll(c)
    }

    /** Moves every folder to where it belongs now; cheap when there is nothing to move. Called once per start, off the main thread. */
    @Synchronized
    fun moveAll(c: Context) {
        val out = outside(c)
        if (!out && place(c) == 0) return   // no access to shared storage: nothing can be moved either way
        if (out) markRoot()
        for (n in NAMES) {
            val inside = File(c.filesDir, n)
            val shared = File(root(), n)
            var ok = if (out) merge(inside, shared) else merge(shared, inside)
            if (!ok) ok = if (out) merge(inside, shared) else merge(shared, inside)   // a file busy a moment ago goes on a second try
            // a folder is used from its new place only when every file in it went over
            if (ok) prefs(c).edit().putBoolean("moved_$n", out).apply()
            // a move that stopped half way (part outside, part inside) is undone, so every file is in the one folder that is read
            // (Game Hub's covers went missing: the moved ones sat outside while the folder was still read inside)
            else if (out) merge(shared, inside)
        }
        memo.clear()
    }

    /** Moves the files of [from] into [to] (a file [to] already has stays and the old copy goes), then removes [from]. True when nothing was left behind. */
    private fun merge(from: File, to: File): Boolean = runCatching {
        if (!from.isDirectory) return@runCatching true
        var left = false
        from.walkTopDown().filter { it.isFile }.toList().forEach { f ->
            val d = File(to, f.relativeTo(from).path)
            if (d.exists()) { f.delete(); return@forEach }
            d.parentFile?.mkdirs()
            if (!f.renameTo(d)) {
                val tmp = File(d.path + ".part")
                val copied = runCatching { f.inputStream().use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }; tmp.length() == f.length() && tmp.renameTo(d) }.getOrDefault(false)
                if (copied) { d.setLastModified(f.lastModified()); f.delete() } else { tmp.delete(); left = true }
            }
        }
        from.walkBottomUp().filter { it.isDirectory }.forEach { if (it.list().isNullOrEmpty()) it.delete() }
        !left
    }.getOrDefault(false)
}
