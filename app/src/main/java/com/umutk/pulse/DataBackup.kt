package com.umutk.pulse

import android.content.Context
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Settings and files in one zip: every shared-preferences file (Pulse, looks, extra apps) and the user data under files/.
 * Everything under files/ goes in except what Pulse rebuilds by itself (see DROP), and secrets are left out (the Authenticator accounts only travel when the user asks, sealed with a password of theirs). The zip layout (shared_prefs/ and files/
 * entries) is the same as before, so older backups still import. Import first unpacks into a staging folder, so a
 * broken zip changes nothing.
 */
object DataBackup {
    private const val PREFS = "shared_prefs/"
    private const val FILES = "files/"

    /** shared_prefs files that never leave the phone: Spotify login tokens and the app-lock PIN hash. */
    private val SKIP_PREFS = setOf("spotify.xml", "applock.xml")

    /** What the backup leaves out of files/: things Pulse downloads or builds again by itself (covers, search indexes, word lists, the store, caches), temp and broken files, and anything over [MAX_FILE]. Everything else the user made is in. */
    // the bundled packs (ambient sounds, Winamp skins) ship with the app, so the backup leaves them out
    private val DROP = setOf("covers", "artist_art", "lyrics-cache", "lyrics-hits", "lyrics_index.gz", "music_library.tsv", "widget_blur_bg.jpg", "store", "kbd", "restore", "extras/ambient", "extras/skins",
        // the Linux and terminal programs (gigabytes, installed again from the Store) and downloaded models
        "linux", "usr", "pkg", "erase", "photoai", "hwocr", "maplib", "torrent-work", "toolkit_cache", "linuxwalls2", "cache",
        "mbgl-offline.db", "mbgl-offline.db-journal", "photo_scan.tsv", "growth_now.tsv", "growth_prev.tsv", "care.sweep")
    /** Punk Store keeps its library, wishlist, Steam games and price history in punk.xml and steam_games.tsv, which go in. Its catalogues are
     *  downloaded again, and its Google Play sign-in stays on this phone like the other logins. */
    private fun punkDrop(rel: String) = rel == "play-auth.json" || rel == "play-google.txt" || rel == "extra-cache.json" || rel == "widget_icon.png" ||
        (rel.startsWith("fdroid-slim2") && rel.endsWith(".json")) || (rel.startsWith("awesome-") && rel.endsWith(".json")) || rel.startsWith("avatar-")
    private const val MAX_FILE = 100L * 1024 * 1024
    private const val MAX_TOTAL = 500L * 1024 * 1024
    /** The pictures that can be left out on request: the song covers Pulse wrote back, canvases, app icons, game covers, download snapshots. */
    private val PICTURES = setOf("cover_backup", "canvas_clips", "appicons", "dl_snapshot", "gamehub", "boxshelf")
    private fun opts(c: Context) = c.getSharedPreferences("backup_opts", Context.MODE_PRIVATE)
    /** Leave the covers and other pictures out of the backup (on by default: they are big and found again). */
    fun noPictures(c: Context) = opts(c).getBoolean("no_pictures", true)
    fun setNoPictures(c: Context, v: Boolean) = opts(c).edit().putBoolean("no_pictures", v).apply()
    private fun isPicture(rel: String) = PICTURES.any { rel == it || rel.startsWith("$it/") } ||
        (rel.substringAfterLast('/').lowercase().let { n -> (n.contains("cover") || n.contains("art")) && (n.endsWith(".jpg") || n.endsWith(".png") || n.endsWith(".webp")) })
    private var skipPictures = true
    /** Left out of the weekly automatic copy only (Export takes them): each is a second copy of something that lives elsewhere, or is downloaded again.
     *  Voice recordings (recordings/), office documents the person made and map review photos stay in: they cannot be made again. */
    private val AUTO_DROP = setOf("arcclip", "pa_backups", "office_recent", "maps", "apk", "apks", "storage_scan.bin")
    private val APP_FILES = setOf("apk", "apks", "xapk", "apkm")
    private var auto = false
    private fun leftOut(rel: String) = auto && (AUTO_DROP.any { rel == it || rel.startsWith("$it/") } || rel.substringAfterLast('.').lowercase() in APP_FILES)
    private fun keepFile(rel: String, size: Long) =
        size <= MAX_FILE && !leftOut(rel) && !(skipPictures && isPicture(rel)) && DROP.none { rel == it || rel.startsWith("$it/") } && !rel.endsWith(".tmp") && !rel.endsWith(".bad") && !rel.startsWith("autobackup.") && !rel.startsWith("gamehub/icon_") && !punkDrop(rel)

    /** What a restore put back, for the message shown after import. */
    class Restored(val files: Int, val prefs: List<String>, val folders: List<String>)

    private fun prefsDir(ctx: Context) = File(ctx.applicationInfo.dataDir, "shared_prefs")

    /** Every file the export writes, as (zip name, source file). */
    @Synchronized
    private fun entries(ctx: Context, automatic: Boolean = false): List<Pair<String, File>> {
        auto = automatic
        skipPictures = noPictures(ctx)
        val pd = prefsDir(ctx)
        val prefs = pd.walkTopDown().filter { it.isFile && it.name !in SKIP_PREFS }
            .map { PREFS + it.relativeTo(pd).invariantSeparatorsPath to it }
        val fd = ctx.filesDir
        // links are not followed (a Linux folder links back into itself and out to the whole phone), and the whole stays under [MAX_TOTAL]
        var total = 0L
        val files = fd.walkTopDown()
            .onEnter { d -> d == fd || (!Compat.isLink(d) && keepFile(d.relativeTo(fd).invariantSeparatorsPath, 0L)) }
            .filter { !Compat.isLink(it) && it.isFile && keepFile(it.relativeTo(fd).invariantSeparatorsPath, it.length()) }
            .filter { total += it.length(); total <= MAX_TOTAL }
            .map { FILES + it.relativeTo(fd).invariantSeparatorsPath to it }
        return prefs.toList() + files.toList()
    }

    /** File count and total bytes that an export would write, shown before the user saves. */
    fun summary(ctx: Context): Pair<Int, Long> = entries(ctx).let { e -> val a = com.umutk.pulse.features.AuthBackup.seal(ctx); (e.size + (if (a != null) 1 else 0)) to (e.sumOf { it.second.length() } + (a?.size ?: 0)) }

    /** Writes the zip to [out] and returns how many files it holds. */
    fun export(ctx: Context, out: OutputStream, auto: Boolean = false): Int {
        val list = entries(ctx, auto)
        var extra = 0
        ZipOutputStream(out).use { zip ->
            list.forEach { (name, f) ->
                zip.putNextEntry(ZipEntry(name))
                f.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
            // the Authenticator accounts, when the user asked for them: sealed with their own password (see AuthBackup)
            com.umutk.pulse.features.AuthBackup.seal(ctx)?.let { zip.putNextEntry(ZipEntry(FILES + "auth-backup.enc")); zip.write(it); zip.closeEntry(); extra = 1 }
        }
        return list.size + extra
    }

    /** Copies a backup from [input] over the current settings and files. Files = 0 when the zip holds nothing Pulse knows. */
    fun restore(ctx: Context, input: InputStream): Restored {
        val stage = File(ctx.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        var n = 0
        ZipInputStream(input).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                if (e.isDirectory) continue
                val prefix = listOf(PREFS, FILES).firstOrNull { e.name.startsWith(it) } ?: continue
                val rel = e.name.removePrefix(prefix)
                // no absolute paths and no ".." parts: a zip must not write outside its own folders
                if (rel.isEmpty() || rel.startsWith("/") || rel.split('/').any { it == ".." || it.isEmpty() }) continue
                val target = File(stage, prefix + rel)
                target.parentFile?.mkdirs()
                target.outputStream().use { zip.copyTo(it) }
                n++
            }
        }
        if (n == 0) return Restored(0, emptyList(), emptyList())
        val stagedPrefs = File(stage, PREFS.dropLast(1))
        val stagedFiles = File(stage, FILES.dropLast(1))
        val prefs = stagedPrefs.walkTopDown().filter { it.isFile }.map { it.name.removeSuffix(".xml") }.sorted().toList()
        val folders = stagedFiles.listFiles().orEmpty().map { it.name }.sorted()
        copyInto(stagedPrefs, prefsDir(ctx))
        copyInto(stagedFiles, ctx.filesDir)
        stage.deleteRecursively()
        return Restored(n, prefs, folders)
    }

    /** Copies every file under [from] into [to], keeping the folder layout. Existing files with the same name are replaced. */
    private fun copyInto(from: File, to: File) {
        if (!from.isDirectory) return
        from.walkTopDown().filter { it.isFile }.forEach { f ->
            val dest = File(to, f.relativeTo(from).invariantSeparatorsPath)
            dest.parentFile?.mkdirs()
            f.copyTo(dest, overwrite = true)
        }
    }
}
