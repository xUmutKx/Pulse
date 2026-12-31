package com.umutk.pulse.extras.music

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/** Device music from MediaStore, cached in filesDir so the page opens instantly and the scan refreshes it. */
object MusicLibrary {

    val permission: String =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE

    private val warmScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks.asStateFlow()

    fun hasPermission(c: Context) = androidx.core.content.ContextCompat.checkSelfPermission(c, permission) == PackageManager.PERMISSION_GRANTED

    private fun cacheFile(c: Context) = File(c.filesDir, "music_library.tsv")

    /** Applies the saved tags (edits and the ones found online) to the loaded list again, so new tags show without a rescan. */
    fun reapplyTags(c: Context) { _tracks.value = MusicTags.apply(c.applicationContext, _tracks.value) }

    /** Songs whose files were just deleted: their media-store rows are removed too (a row left behind lists the song again as an empty "null" entry) and they leave the list at once. */
    fun forget(c: Context, paths: Collection<String>) {
        val app = c.applicationContext
        for (p in paths) if (!p.contains("://")) runCatching {
            app.contentResolver.delete(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, MediaStore.Audio.Media.DATA + "=?", arrayOf(p))
        }
        val gone = paths.toSet()
        _tracks.value = _tracks.value.filter { it.path !in gone }
        runCatching { cacheFile(app).writeText(_tracks.value.joinToString("\n") { t ->
            listOf(t.path, t.title.orEmpty(), t.durationSec, t.artist.orEmpty(), t.album.orEmpty(), t.albumId, t.genre.orEmpty(), t.year, t.composer.orEmpty(), t.dateAdded, t.trackNo, t.discNo, t.albumArtist.orEmpty()).joinToString("\t") { it.toString().replace('\t', ' ').replace('\n', ' ') }
        }) }
    }

    /** Loads the cache (if nothing is loaded yet), then rescans when permitted. */
    suspend fun refresh(c: Context) = withContext(Dispatchers.IO) {
        val app = c.applicationContext
        if (_tracks.value.isEmpty()) _tracks.value = MusicTags.apply(app, readCache(app))
        if (!hasPermission(app)) return@withContext
        // titles with "(Official Video)" and the like are cleaned in the songs' own tags (a setting, on by default)
        val list = TagTidy.run(app, MusicTags.apply(app, scan(app)))
        if (list.isNotEmpty() || _tracks.value.isNotEmpty()) {
            _tracks.value = list
            // the lyrics index is read in the background right after every scan, not only when the music page is open:
            // the first lyrics search then finds the songs at once (songs already read are skipped)
            warmScope.launch { runCatching { com.umutk.pulse.extras.lyrics.Lyrics.warmIndex(app, list) } }
            // artist pictures saved before the size rule are scaled down once (the list shows them small anyway)
            warmScope.launch { runCatching { ArtistArt.shrinkStored(app) } }
            runCatching { cacheFile(app).writeText(list.joinToString("\n") { t ->
                listOf(t.path, t.title.orEmpty(), t.durationSec, t.artist.orEmpty(), t.album.orEmpty(), t.albumId, t.genre.orEmpty(), t.year, t.composer.orEmpty(), t.dateAdded, t.trackNo, t.discNo, t.albumArtist.orEmpty()).joinToString("\t") { it.toString().replace('\t', ' ').replace('\n', ' ') }
            }) }
        }
    }

    private fun readCache(c: Context): List<Track> = runCatching {
        cacheFile(c).readLines().mapNotNull { l ->
            val f = l.split('\t')
            if (f.size < 6) null else Track(f[0], f[1].ifEmpty { null }, f[2].toIntOrNull() ?: -1, f[3].ifEmpty { null }, f[4].ifEmpty { null }, f[5].toLongOrNull() ?: -1,
                f.getOrNull(6)?.ifEmpty { null }, f.getOrNull(7)?.toIntOrNull() ?: 0, f.getOrNull(8)?.ifEmpty { null }, f.getOrNull(9)?.toLongOrNull() ?: 0,
                f.getOrNull(10)?.toIntOrNull() ?: 0, f.getOrNull(11)?.toIntOrNull() ?: 0, f.getOrNull(12)?.ifEmpty { null })
        }
    }.getOrDefault(emptyList())

    @Suppress("DEPRECATION") // DATA gives the real path, which M3U export and folder grouping need
    private fun scan(c: Context): List<Track> {
        val out = ArrayList<Track>()
        val genreCol = if (Build.VERSION.SDK_INT >= 30) MediaStore.Audio.Media.GENRE else MediaStore.Audio.Media.TITLE
        // the tags that keep albums together and in order (the disc, the number on it, the album's own artist) exist as columns from Android 11
        val more = if (Build.VERSION.SDK_INT >= 30) arrayOf("cd_track_number", "disc_number", "album_artist") else emptyArray()
        val cols = arrayOf(
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.DATA, MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.DURATION, MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.ALBUM_ID,
            genreCol, MediaStore.Audio.Media.YEAR, MediaStore.Audio.Media.COMPOSER, MediaStore.Audio.Media.DATE_ADDED, MediaStore.Audio.Media.TRACK, *more,
        )
        val stale = ArrayList<Uri>()
        val minMs = MusicSettings.minSeconds(c) * 1000L
        val excluded = MusicSettings.excluded(c)
        val hidden = MusicSettings.showHidden(c)
        try {
            c.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, cols,
                // (IS_RECORDING exists from Android 12 only: older phones have no such column and the query failed)
                // IS_MUSIC alone drops songs that came from downloads or messengers (they are not flagged): anything over a minute that is not a ringtone, alert or recording counts too
                "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR (${MediaStore.Audio.Media.IS_RINGTONE} = 0 AND ${MediaStore.Audio.Media.IS_NOTIFICATION} = 0 AND ${MediaStore.Audio.Media.IS_ALARM} = 0 AND ${if (android.os.Build.VERSION.SDK_INT >= 31) "${MediaStore.Audio.Media.IS_RECORDING} = 0 AND " else ""} ${MediaStore.Audio.Media.DURATION} > 60000)) AND ${MediaStore.Audio.Media.DURATION} > $minMs", null,
                "${MediaStore.Audio.Media.ARTIST} COLLATE NOCASE, ${MediaStore.Audio.Media.ALBUM} COLLATE NOCASE, ${MediaStore.Audio.Media.TRACK}",
            )?.use { q ->
                while (q.moveToNext()) {
                    val raw = q.getString(1).orEmpty()
                    if (excluded.any { raw.startsWith(it) }) continue
                    if (!hidden && raw.contains("/.")) continue
                    val uriNow = android.content.ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, q.getLong(0))
                    val path = q.getString(1)?.takeIf { File(it).exists() } ?: run {
                        // a row whose file is gone (deleted outside the media store) and cannot be opened any more: removed from the store and left out, so no empty "null" song is listed
                        val alive = runCatching { c.contentResolver.openAssetFileDescriptor(uriNow, "r")?.use { true } ?: false }.getOrDefault(false)
                        if (!alive) { stale += uriNow; null } else uriNow.toString()
                    } ?: continue
                    val artist = fixTag(q.getString(4))?.takeIf { it != "<unknown>" }
                    val genre = if (Build.VERSION.SDK_INT >= 30) q.getString(7)?.takeIf { it.isNotBlank() } else null
                    // a file with no album tag gets its folder's name as album from the system ("Audio", "Music", "Download"): that is no album
                    val album0 = fixTag(q.getString(5))
                    val folder = File(raw).parentFile?.name.orEmpty()
                    val album = album0?.takeUnless { a -> a.equals(folder, true) && a.trim().lowercase() in FOLDER_ALBUMS || a.trim().lowercase() in setOf("audio", "<unknown>") }
                    // TRACK carries the disc in its thousands; "3/12" texts give the number where it is empty
                    val packed = q.getInt(11)
                    fun number(i: Int) = if (more.isEmpty()) 0 else q.getString(i)?.substringBefore('/')?.trim()?.toIntOrNull() ?: 0
                    val trackNo = if (packed % 1000 > 0) packed % 1000 else number(12)
                    val discNo = if (packed >= 1000) packed / 1000 else number(13)
                    val albumArtist = if (more.isEmpty()) null else fixTag(q.getString(14))?.takeIf { it.isNotBlank() && it != "<unknown>" }
                    out += Track(path, fixTag(q.getString(2)), (q.getLong(3) / 1000).toInt(), artist, album, q.getLong(6),
                        genre, q.getInt(8).takeIf { it > 0 } ?: 0, q.getString(9)?.takeIf { it.isNotBlank() && it != "<unknown>" }, q.getLong(10),
                        trackNo, discNo, albumArtist)
                }
            }
        } catch (e: SecurityException) {
            // permission revoked mid-scan: keep what the cache has
        }
        for (u in stale) runCatching { c.contentResolver.delete(u, null, null) }
        return out
    }

    private val mojibake = Regex("[\u00C2\u00C3\u00C4\u00C5][\u0080-\u00BF\u0131\u015F\u0178\u2018-\u203A\u20AC\u0152\u0153\u0160\u0161\u017D\u017E\u02C6\u02DC\u2122]")

    /** A tag whose UTF-8 bytes were read as Latin-1 ("CanlÄ±" for "Canlı") is read again the right way; a clean tag stays as it is. */
    internal fun fixTag(s: String?): String? {
        if (s == null || !mojibake.containsMatchIn(s)) return s
        val fixed = runCatching {
            // Windows-1252 first (the system's usual wrong reading), then Latin-1
            String(s.toByteArray(charset("windows-1252")), Charsets.UTF_8)
        }.getOrNull()
        return if (fixed != null && '\uFFFD' !in fixed && fixed.length < s.length) fixed else s
    }

    /** Albums by their label (two albums of one name stay two), each in disc and track order. */
    fun byAlbum(l: List<Track>): Map<String, List<Track>> = l.groupBy { AlbumIndex.label(it) ?: "?" }.mapValues { (k, v) -> if (k == "?") v else v.sortedWith(AlbumIndex.order) }
    fun byArtist(l: List<Track>): Map<String, List<Track>> = l.groupBy { it.artist ?: "?" }
    fun byGenre(l: List<Track>): Map<String, List<Track>> = l.groupBy { it.genre ?: "?" }
    fun byYear(l: List<Track>): Map<String, List<Track>> = l.groupBy { if (it.year > 0) it.year.toString() else "?" }
    fun byComposer(l: List<Track>): Map<String, List<Track>> = l.groupBy { it.composer ?: "?" }
    fun byFolder(l: List<Track>): Map<String, List<Track>> = l.groupBy { it.path.substringBeforeLast('/', "").substringAfterLast('/').ifEmpty { "?" } }
}

/** Folder names the system gives as album to songs without an album tag. */
/** Folder names that are no album (a song with no album tag lying in one is not given that name as its album). */
internal val FOLDER_ALBUMS = setOf("audio", "audios", "music", "musics", "müzik", "download", "downloads", "indirilenler", "sounds", "recordings", "voice recorder", "whatsapp audio", "telegram audio", "ringtones", "notifications", "alarms", "media", "0", "emulated")
