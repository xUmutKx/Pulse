package com.umutk.pulse.extras.music

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.umutk.pulse.extras.music.stats.MusicStats
import com.umutk.pulse.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * The music as Android Auto (and other media browsers) walks through it: songs, albums, artists, playlists, recent and most played,
 * with search by voice. A song's id is "t|<folder id>|<path>", so picking one plays the whole folder from it.
 */
class AutoLibrary(context: Context) {
    private val c = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private fun on() = MusicSettings.carBrowse(c)

    private fun library(): List<Track> {
        // the car may start the app itself: the library is read first (from the cache, then a scan)
        if (MusicLibrary.tracks.value.isEmpty()) kotlinx.coroutines.runBlocking { runCatching { MusicLibrary.refresh(c) } }
        return MusicLibrary.tracks.value
    }

    private fun folder(id: String, title: String, type: Int = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED) = MediaItem.Builder().setMediaId(id)
        .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setIsBrowsable(true).setIsPlayable(false).setMediaType(type).build()).build()

    private fun song(t: Track, parent: String) = MediaItem.Builder().setMediaId("t|${Uri.encode(parent)}|${t.path}")
        .setMediaMetadata(
            MediaMetadata.Builder().setTitle(shownTitle(t.title ?: t.path.substringAfterLast('/').substringBeforeLast('.'))).setArtist(t.artist).setAlbumTitle(t.album)
                .setIsBrowsable(false).setIsPlayable(true).setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .also { if (t.albumId > 0) it.setArtworkUri(Uri.parse("content://media/external/audio/albumart/${t.albumId}")) }.build(),
        ).build()

    private fun tracksOf(id: String): List<Track> {
        val lib = library()
        val arg = id.substringAfter(':', "")
        return when (id.substringBefore(':')) {
            "songs" -> lib.sortedBy { (it.title ?: it.path.substringAfterLast('/')).lowercase() }
            "album" -> lib.filter { AlbumIndex.label(it) == arg }.sortedWith(AlbumIndex.order)
            "artist" -> lib.filter { it.artist == arg }.sortedWith(compareBy<Track> { it.album.orEmpty() }.then(AlbumIndex.order))
            "playlist" -> { val by = lib.associateBy { it.path }; Playlists.load(c, arg).map { by[it.path] ?: it } }
            "recent" -> lib.sortedByDescending { it.dateAdded }.take(100)
            "most" -> { val by = lib.associateBy { it.path }; MusicStats.all(c).filter { it.plays > 0 }.sortedByDescending { it.plays }.mapNotNull { by[it.path] }.take(100) }
            "search" -> search(arg)
            else -> emptyList()
        }
    }

    private fun childrenOf(id: String): List<MediaItem> = when (id) {
        ROOT -> listOf(
            folder("recent", tr("Recently added", "Son eklenenler")), folder("most", tr("Most played", "En çok çalınanlar")),
            folder("playlists", tr("Playlists", "Çalma listeleri"), MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS),
            folder("albums", tr("Albums", "Albümler"), MediaMetadata.MEDIA_TYPE_FOLDER_ALBUMS),
            folder("artists", tr("Artists", "Sanatçılar"), MediaMetadata.MEDIA_TYPE_FOLDER_ARTISTS), folder("songs", tr("Songs", "Şarkılar")),
        )
        "albums" -> library().mapNotNull { AlbumIndex.label(it) }.distinct().sortedBy { it.lowercase() }.map { folder("album:$it", it, MediaMetadata.MEDIA_TYPE_ALBUM) }
        "artists" -> library().mapNotNull { it.artist }.distinct().sortedBy { it.lowercase() }.map { folder("artist:$it", it, MediaMetadata.MEDIA_TYPE_ARTIST) }
        "playlists" -> Playlists.names(c).map { folder("playlist:$it", it, MediaMetadata.MEDIA_TYPE_PLAYLIST) }
        else -> tracksOf(id).map { song(it, id) }
    }

    /** Songs whose title, artist, album or genre hold every word said. */
    private fun search(query: String): List<Track> {
        val words = query.lowercase().split(' ').filter { it.isNotBlank() }
        return library().filter { t ->
            val hay = "${t.title ?: t.path.substringAfterLast('/')} ${t.artist.orEmpty()} ${t.album.orEmpty()} ${t.genre.orEmpty()}".lowercase()
            words.all { it in hay }
        }.take(100)
    }

    private fun <T> later(work: () -> T): ListenableFuture<T> {
        val f = SettableFuture.create<T>()
        scope.launch { runCatching(work).fold({ f.set(it) }, { f.setException(it) }) }
        return f
    }

    fun root(params: LibraryParams?): ListenableFuture<LibraryResult<MediaItem>> =
        Futures.immediateFuture(LibraryResult.ofItem(folder(ROOT, "Pulse"), params))

    fun item(mediaId: String): ListenableFuture<LibraryResult<MediaItem>> = later {
        val t = if (mediaId.startsWith("t|")) library().firstOrNull { it.path == mediaId.split('|', limit = 3)[2] } else null
        LibraryResult.ofItem(if (t != null) song(t, "songs") else folder(mediaId, mediaId.substringAfter(':')), null)
    }

    private fun page(all: List<MediaItem>, page: Int, size: Int, params: LibraryParams?): LibraryResult<ImmutableList<MediaItem>> {
        val from = (page.toLong() * size).coerceAtMost(all.size.toLong()).toInt()
        val to = (from.toLong() + size).coerceAtMost(all.size.toLong()).toInt()
        return LibraryResult.ofItemList(ImmutableList.copyOf(all.subList(from, to)), params)
    }

    fun children(parentId: String, page: Int, size: Int, params: LibraryParams?): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> =
        later { page(if (on()) childrenOf(parentId) else emptyList(), page, size, params) }

    fun searched(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, query: String, params: LibraryParams?): ListenableFuture<LibraryResult<Void>> {
        scope.launch { val n = if (on()) search(query).size else 0; session.notifySearchResultChanged(browser, query, n, params) }
        return Futures.immediateFuture(LibraryResult.ofVoid())
    }

    fun searchResult(query: String, page: Int, size: Int, params: LibraryParams?): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> =
        later { page(if (on()) search(query).map { song(it, "search:$query") } else emptyList(), page, size, params) }

    /**
     * What a controller asks to play, as full queue entries: a browsed song brings its folder, a spoken request its matches
     * (nothing said: the library, shuffled). Entries that already carry their address are left as they are.
     */
    fun resolve(items: List<MediaItem>, startIndex: Int, startPositionMs: Long, engine: MusicPlayerEngine): ListenableFuture<MediaSession.MediaItemsWithStartPosition> = later {
        var start = startIndex
        var position = startPositionMs
        val first = items.singleOrNull()
        val out: List<MediaItem> = when {
            first != null && first.mediaId.startsWith("t|") -> {
                val p = first.mediaId.split('|', limit = 3)
                val list = tracksOf(Uri.decode(p[1]))
                val at = list.indexOfFirst { it.path == p[2] }
                start = at.coerceAtLeast(0); position = C.TIME_UNSET
                (if (at >= 0) list else listOf(Track(p[2]))).map { engine.itemOf(it) }
            }
            first != null && first.localConfiguration == null && first.requestMetadata.searchQuery != null -> {
                val q = first.requestMetadata.searchQuery.orEmpty()
                val list = if (q.isBlank()) library().shuffled().take(200) else search(q)
                start = 0; position = C.TIME_UNSET
                list.map { engine.itemOf(it) }
            }
            else -> {
                val by = library().associateBy { it.path }
                items.map { m -> if (m.localConfiguration != null) m else engine.itemOf(by[m.mediaId.substringAfterLast('|')] ?: Track(m.mediaId.substringAfterLast('|'))) }
            }
        }
        MediaSession.MediaItemsWithStartPosition(out, start, position)
    }

    companion object { const val ROOT = "root" }
}
