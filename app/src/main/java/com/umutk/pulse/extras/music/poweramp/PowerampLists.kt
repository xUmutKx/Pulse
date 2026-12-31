package com.umutk.pulse.extras.music.poweramp

import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.rounded.Pause
import com.umutk.pulse.extras.music.fold
import com.umutk.pulse.extras.music.foldHas
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SkipNext
import android.widget.Toast
import com.umutk.pulse.extras.music.shownArtist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.GraphicEq
import com.umutk.pulse.extras.whitenoise.WhiteNoiseHub
import androidx.compose.material3.CircularProgressIndicator
import com.umutk.pulse.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.border
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.umutk.pulse.extras.music.Track
import com.umutk.pulse.extras.lyrics.LyricHit
import com.umutk.pulse.extras.lyrics.Lyrics
import com.umutk.pulse.extras.lyrics.LyricsResult
import com.umutk.pulse.extras.lyrics.LyricsView
import com.umutk.pulse.extras.music.RecommendationHome
import com.umutk.pulse.extras.music.rememberTrackArt
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Where the library was left: closing the player or coming back to it shows the same page at the same row. */
private object LibPlace {
    var node: Any? = null
    var sortBy = 0
    var reversed = false
    val rows = HashMap<String, Pair<Int, Int>>()
}

private sealed interface Lib {
    object Root : Lib
    object Songs : Lib
    object Folders : Lib
    object Stats : Lib
    /** The library map: regions of a kind of music, four lenses (LatentJam's idea, our own drawing). */
    object Map : Lib
    /** The music recap: a full page that replaces the library (the same ad gate as the music screen). */
    object Recap : Lib
    object Favs : Lib
    /** Hidden categories (composers, folder tree), opened from the bottom row of the library list. */
    object More : Lib
    /** Full pages that replace the library (white noise hub, online playlists hub). */
    object WhiteNoise : Lib
    object AllSounds : Lib
    /** The suggestions and the mix maker, each on a page of its own (they were heavy at the bottom of the library list). */
    object Suggestions : Lib
    object MixMaker : Lib
    object Radio : Lib
    /** YouTube Music (0) or Spotify (1), opened from their cards at the top of the library. */
    class Online(val tab: Int) : Lib
    /** 0 most played, 1 recently played, 2 last added */
    class Quick(val kind: Int) : Lib
    object Playlists : Lib
    class Playlist(val name: String) : Lib
    /** A playlist file (.m3u / .m3u8) found on the phone. */
    class M3u(val path: String, val name: String) : Lib
    class Folder(val name: String) : Lib
    class Tree(val dir: String) : Lib
    /** kind 0 albums, 1 artists, 2 genres, 3 years, 4 composers: the list of groups. */
    class Cat(val kind: Int) : Lib
    class Group(val kind: Int, val key: String) : Lib
}

private val quickNames get() = listOf(tr("Most played", "En çok çalınan"), tr("Recently played", "Son çalınan"), tr("Last added", "Son eklenen"))

/** The group of [t] in category [kind]. Albums, artists and genres never drop a track: without a tag it falls back to the folder, the shown artist or "Unknown". */
internal fun groupKey(t: Track, kind: Int): String? = when (kind) {
    0 -> com.umutk.pulse.extras.music.AlbumIndex.label(t).tagOrNull() ?: t.folderName().takeIf { it.isNotBlank() } ?: tr("Unknown album", "Bilinmeyen albüm")
    1 -> t.shownArtist()
    2 -> t.genre.tagOrNull() ?: tr("Unknown genre", "Bilinmeyen tür")
    3 -> t.year.takeIf { it > 0 }?.toString() ?: tr("No year", "Yıl yok")
    else -> t.composer.tagOrNull() ?: tr("No composer", "Besteci yok")
}

private fun String?.tagOrNull(): String? = this?.trim()?.takeIf { it.isNotEmpty() && !it.equals("<unknown>", true) }

private val catNames get() = listOf(tr("Albums", "Albümler"), tr("Artists", "Sanatçılar"), tr("Genres", "Türler"), tr("Years", "Yıllar"), tr("Composers", "Besteciler"))
private val catIcons = listOf(Icons.Rounded.Album, Icons.Rounded.Person, Icons.Rounded.Piano, Icons.Rounded.Event, Icons.Rounded.Edit)

private fun dirOf(path: String) = path.substringBeforeLast('/', "")

private fun commonDir(a: String, b: String): String {
    val p = a.commonPrefixWith(b)
    return when {
        a == b -> a
        p == a && b.startsWith("$a/") -> a
        p == b && a.startsWith("$b/") -> b
        else -> p.substringBeforeLast('/', "")
    }
}

/**
 * Library: a category list (all songs, folders, folder tree) with coloured round icons, as in Poweramp.
 * Tapping a song starts the whole library from it.
 */
@Composable
fun LibraryScreen(
    tracks: List<Track>,
    current: Track?,
    style: PowerampStyle,
    onPlay: (Int) -> Unit,
    modifier: Modifier = Modifier,
    queue: List<Track> = emptyList(),
    onPlayTracks: (List<Track>, Int) -> Unit = { _, _ -> },
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var sortBy by remember { mutableIntStateOf(LibPlace.sortBy) } // 0 title, 1 folder, 2 library order, 3 year, 4 stars
    var reversed by remember { mutableStateOf(LibPlace.reversed) }   // the other direction of the picked order
    var node by remember { mutableStateOf(LibPlace.node as? Lib ?: Lib.Root) }
    androidx.compose.runtime.SideEffect { LibPlace.node = node; LibPlace.sortBy = sortBy; LibPlace.reversed = reversed }
    // the player's artist line opens that artist's page here (the group of the artists list)
    LaunchedEffect(com.umutk.pulse.extras.music.MusicNav.artist) {
        com.umutk.pulse.extras.music.MusicNav.artist?.let { node = Lib.Group(1, it); com.umutk.pulse.extras.music.MusicNav.artist = null }
    }
    LaunchedEffect(com.umutk.pulse.extras.music.MusicNav.genre) {
        com.umutk.pulse.extras.music.MusicNav.genre?.let { node = Lib.Group(2, it); com.umutk.pulse.extras.music.MusicNav.genre = null }
    }
    LaunchedEffect(com.umutk.pulse.extras.music.MusicNav.album) {
        com.umutk.pulse.extras.music.MusicNav.album?.let { node = Lib.Group(0, it); com.umutk.pulse.extras.music.MusicNav.album = null }
    }
    val fg = style.onBackdrop
    // the tree starts at the longest directory shared by every file
    val root = remember(tracks) {
        tracks.map { dirOf(it.path) }.reduceOrNull(::commonDir) ?: ""
    }
    // a page you open fades and rises in; going back (or coming back to the library) shows the page at once, no black frame and no fade
    val enter = remember { Animatable(1f) }
    var stepBack by remember { mutableStateOf(false) }
    var mounted by remember { mutableStateOf(false) }
    LaunchedEffect(node) {
        if (!mounted || stepBack) { mounted = true; stepBack = false; enter.snapTo(1f) }
        else { enter.snapTo(0f); enter.animateTo(1f, tween(450)) }
    }
    fun goBack(to: Lib) {
        // an artist or album page opened from the search goes back to the search
        if (node is Lib.Group && com.umutk.pulse.extras.music.MusicNav.fromSearch) {
            com.umutk.pulse.extras.music.MusicNav.fromSearch = false
            com.umutk.pulse.extras.music.MusicNav.returnSearch = true
            stepBack = true; node = Lib.Root
            return
        }
        stepBack = true; node = to
    }
    BackHandler(enabled = node != Lib.Root) {
        goBack(when (val n = node) {
            is Lib.Tree -> if (n.dir.length > root.length) Lib.Tree(dirOf(n.dir)) else Lib.Root
            is Lib.Folder -> Lib.Folders
            is Lib.Playlist, is Lib.M3u -> Lib.Playlists
            is Lib.Group -> Lib.Cat(n.kind)
            else -> Lib.Root
        })
    }
    val title = when (val n = node) {
        Lib.Root -> tr("Library", "Kütüphane")
        Lib.Songs -> tr("All songs", "Tüm şarkılar")
        Lib.Folders -> tr("Folders", "Klasörler")
        Lib.Stats -> tr("Statistics", "İstatistikler")
        Lib.Map -> tr("Map", "Harita")
        Lib.Recap -> tr("Music recap", "Müzik özeti")
        Lib.Favs -> tr("Favourites", "Favoriler")
        Lib.More -> tr("More categories", "Daha fazla kategori")
        is Lib.Quick -> quickNames[n.kind]
        Lib.WhiteNoise -> tr("White noise", "Beyaz gürültü")
        Lib.AllSounds -> tr("All sounds", "Tüm sesler")
        Lib.Radio -> tr("Radio", "Radyo")
        is Lib.Online -> if (n.tab == 0) "YouTube Music" else "Spotify"
        Lib.Suggestions -> tr("Recommendations", "Öneriler")
        Lib.MixMaker -> tr("Mix maker", "Mix yapıcı")
        Lib.Playlists -> tr("Playlists", "Çalma listeleri")
        is Lib.Playlist -> n.name
        is Lib.M3u -> n.name
        is Lib.Cat -> catNames[n.kind]
        is Lib.Group -> n.key
        is Lib.Folder -> n.name
        is Lib.Tree -> n.dir.substringAfterLast('/').ifEmpty { tr("Folders", "Klasörler") }
    }
    // these hubs have their own header and back button, so they replace the library page
    when (node) {
        Lib.WhiteNoise, Lib.AllSounds -> { Box(modifier.fillMaxSize()) { WhiteNoiseHub(onBack = { node = Lib.Root }, blendInk = if (PowerampPrefs.blended(ctx)) style.onBackdrop else null) }; return@LibraryScreen }
        Lib.Recap -> { Box(modifier.fillMaxSize()) { RecapGated(back = { node = Lib.Root }) }; return@LibraryScreen }
        // the radio of the app (the one in the music screen's top bar)
        Lib.Radio -> { Box(modifier.fillMaxSize()) { com.umutk.pulse.extras.radio.RadioScreen(back = { node = Lib.Root }) }; return@LibraryScreen }
        is Lib.Online -> { val t = (node as Lib.Online).tab; Box(modifier.fillMaxSize()) { com.umutk.pulse.extras.music.OnlineBrowse(t, embedded = true) { node = Lib.Root } }; return@LibraryScreen }
        else -> Unit
    }
    // Spotify in the list: off until it is switched on (Music settings > Library)
    val spotifyRow = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("music_hub", 0).getBoolean("libSpotify", false)
    Column(modifier.fillMaxSize().graphicsLayer { alpha = enter.value; translationY = (1f - enter.value) * 24.dp.toPx() }) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (node != Lib.Root) {
                IconButton(onClick = { goBack(Lib.Root) }) { Icon(Icons.Rounded.ArrowBack, tr("Back", "Geri"), tint = fg) }
            }
            Text(title, color = fg, fontSize = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (node == Lib.Songs) {
                Text(listOf(tr("Title", "Ad"), tr("Folder", "Klasör"), tr("Library", "Kütüphane"), tr("Year", "Yıl"), tr("Stars", "Yıldız"))[sortBy], color = style.textDim, fontSize = 13.sp)
                IconButton(onClick = { sortBy = (sortBy + 1) % 5 }) { Icon(if (sortBy == 4) Icons.Rounded.Star else Icons.Rounded.SortByAlpha, tr("Sort", "Sırala"), tint = style.accent) }
                IconButton(onClick = { reversed = !reversed }) { Icon(if (reversed) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward, tr("Direction", "Yön"), tint = style.accent) }
            }
        }
        // the chip row (Albums, Artists, Genres ...) is gone: the same entries are rows of the list below
        // every page of the library sits on a soft see-through plate, so the list does not float on a bare backdrop
        Box(Modifier.weight(1f).fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 6.dp).clip(RoundedCornerShape(24.dp)).background(style.chip.copy(alpha = .30f))) {
        when (val n = node) {
            Lib.Root -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 8.dp)) {
                val cats = listOf(
                    Triple(Icons.Rounded.LibraryMusic, Color(0xFF5B8DD9), Lib.Songs to tr("All songs", "Tüm şarkılar")),
                    Triple(Icons.Rounded.TrendingUp, Color(0xFFD9695B), Lib.Quick(0) to quickNames[0]),
                    Triple(Icons.Rounded.NewReleases, Color(0xFF6BC08A), Lib.Quick(2) to quickNames[2]),
                    Triple(Icons.Rounded.Air, Color(0xFF4FA3C7), Lib.WhiteNoise to tr("White noise", "Beyaz gürültü")),
                    Triple(Icons.Rounded.Radio, Color(0xFFD9785B), Lib.Radio to tr("Radio", "Radyo")),
                    Triple(Icons.Rounded.AutoAwesome, Color(0xFFB65BD9), Lib.Suggestions to tr("Recommendations", "Öneriler")),
                    Triple(Icons.Rounded.Tune, Color(0xFF5BD9B0), Lib.MixMaker to tr("Mix maker", "Mix yapıcı")),
                    Triple(Icons.Rounded.Album, Color(0xFFD96B6B), Lib.Cat(0) to catNames[0]),
                    Triple(Icons.Rounded.Person, Color(0xFFD98A5B), Lib.Cat(1) to catNames[1]),
                    Triple(Icons.Rounded.Piano, Color(0xFF9B6BD9), Lib.Cat(2) to catNames[2]),
                    Triple(Icons.Rounded.Event, Color(0xFF5BA0D9), Lib.Cat(3) to catNames[3]),
                    Triple(Icons.Rounded.Folder, Color(0xFF4A7BD6), Lib.Folders to tr("Folders", "Klasörler")),
                    Triple(Icons.Rounded.QueueMusic, Color(0xFF8E5BD9), Lib.Playlists to tr("Playlists", "Çalma listeleri")),
                    Triple(Icons.Rounded.History, Color(0xFF5BA0D9), Lib.Quick(1) to quickNames[1]),
                    Triple(Icons.Rounded.Star, Color(0xFFD9A05B), Lib.Favs to tr("Favourites", "Favoriler")),
                    Triple(Icons.Rounded.BarChart, Color(0xFF5BB5A8), Lib.Stats to tr("Statistics", "İstatistikler")),
                    Triple(Icons.Rounded.Public, Color(0xFF6B8CD9), Lib.Map to tr("Map", "Harita")),
                    Triple(Icons.Rounded.Insights, Color(0xFFC0609A), Lib.Recap to tr("Music recap", "Müzik özeti")),
                    // the online services are rows like the others, at the end of the list
                    Triple(Icons.Rounded.PlayArrow, Color(0xFFFF0033), Lib.Online(0) to "YouTube Music"),
                    Triple(Icons.Rounded.GraphicEq, Color(0xFF1DB954), Lib.Online(1) to "Spotify"),
                ).filter { spotifyRow || (it.third.first as? Lib.Online)?.tab != 1 }
                itemsIndexed(cats) { _, (ic, col, p) ->
                    val yt = (p.first as? Lib.Online)?.tab == 0
                    var menu by remember { mutableStateOf(false) }
                    var spoti by remember { mutableStateOf(com.umutk.pulse.extras.music.MusicSettings.spotiOnline(ctx)) }
                    Box {
                        CatRow(ic, col, p.second, style, onLong = if (yt) ({ menu = true }) else null) { node = p.first }
                        // hold YouTube Music: its look (the Spotify UI) is a switch right here
                        if (yt) androidx.compose.material3.DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, modifier = Modifier.background(com.umutk.pulse.extras.music.menuBg())) {
                            androidx.compose.material3.DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.GraphicEq, null, tint = Color(0xFF1DB954)) },
                                text = { Text((if (spoti) "✓  " else "    ") + "Spotify UI", color = Color.White) },
                                onClick = { spoti = !spoti; com.umutk.pulse.extras.music.MusicSettings.setSpotiOnline(ctx, spoti); menu = false },
                            )
                        }
                    }
                }
            }
            // the suggestions and the mix maker open from the list: two taps, and the library list itself stays light
            Lib.Suggestions -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 8.dp)) {
                item { RecommendationHome(tracks, current, style.onBackdrop, style.textDim, style.chip, style.accent, round = true, onPlay = onPlay, onQueue = onPlayTracks, showMix = false) }
            }
            Lib.MixMaker -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                item { com.umutk.pulse.extras.music.MixMaker(tracks, style.onBackdrop, style.textDim, style.chip, style.accent) { l -> onPlayTracks(l, 0) } }
            }
            is Lib.Cat -> {
                val groups = remember(tracks, n.kind) {
                    tracks.mapNotNull { t -> groupKey(t, n.kind)?.let { it to t } }.groupBy({ it.first }, { it.second })
                        .toList().let { if (n.kind == 3) it.sortedByDescending { g -> g.first.toIntOrNull() ?: 0 } else it.sortedBy { g -> g.first.lowercase() } }
                }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 8.dp)) {
                    itemsIndexed(groups) { _, (name, list) -> CatRow(catIcons[n.kind], Color(0xFF6E8BE8), name, style, count = list.size, art = list.firstOrNull(), artist = if (n.kind == 1) name else null) { node = Lib.Group(n.kind, name) } }
                }
            }
            is Lib.Group -> {
                // an album is listed in its own order: disc, then track
                val items = tracks.withIndex().filter { groupKey(it.value, n.kind) == n.key }.let { l -> if (n.kind == 0) l.sortedWith(compareBy(com.umutk.pulse.extras.music.AlbumIndex.order) { it.value }) else l }
                val groupSongs = items.map { it.value }
                SongList(items, current, style, onPlay, onPlayTracks, place = "songs", searchable = true, hidePlay = true,
                    top = { items.firstOrNull()?.value?.let { BigCover(it, style, artist = if (n.kind == 1) n.key else null, onPlay = { com.umutk.pulse.extras.music.PlayModes.inOrderNext(); onPlayTracks(groupSongs, 0) }, onShuffle = { com.umutk.pulse.extras.music.PlayModes.shuffleListNext(); onPlayTracks(groupSongs.shuffled(), 0) }) } })
            }
            Lib.Songs -> {
                val stars = remember(tracks) { com.umutk.pulse.extras.music.stats.MusicStats.ratings(ctx) }
                val items = remember(tracks, sortBy, reversed) {
                    val l = tracks.withIndex().toList()
                    val sorted = when (sortBy) {
                        4 -> l.sortedWith(compareByDescending<IndexedValue<Track>> { stars[it.value.path] ?: 0 }.thenBy { it.value.displayName().lowercase() })
                        0 -> l.sortedBy { it.value.displayName().lowercase() }
                        1 -> l.sortedBy { it.value.folderName().lowercase() }
                        // newest year first; tracks without a year tag go last
                        3 -> l.sortedWith(compareBy<IndexedValue<Track>> { if (it.value.year > 0) 0 else 1 }.thenByDescending { it.value.year })
                        else -> l
                    }
                    if (reversed) sorted.reversed() else sorted
                }
                SongList(items, current, style, onPlay, onPlayTracks, stars)
            }
            Lib.Stats -> StatsPage(style)
            // the map sits on the same see-through plate as the other pages, so the blurred/blended cover shows behind it (it was a flat black card)
            Lib.Map -> com.umutk.pulse.extras.music.LibraryMapPage(tracks, style.solid, style.text, style.textDim, style.accent, onPlay = { l, sh -> onPlayTracks(if (sh) l.shuffled() else l, 0) }, pageBg = Color.Transparent)
            Lib.Recap -> Unit
            Lib.More -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 8.dp)) {
                val hidden = listOf(
                    Triple(Icons.Rounded.Edit, Color(0xFF6BC08A), Lib.Cat(4) to catNames[4]),
                    Triple(Icons.Rounded.AccountTree, Color(0xFF5B63D9), Lib.Tree(root) to tr("Folder tree", "Klasör ağacı")),
                )
                itemsIndexed(hidden) { _, (ic, col, p) -> CatRow(ic, col, p.second, style) { node = p.first } }
            }
            Lib.WhiteNoise, Lib.AllSounds, Lib.Radio, is Lib.Online -> Unit // shown above
            Lib.Playlists -> PlaylistsPage(queue, style, onOpenFile = { node = Lib.M3u(it.path, it.name) }, onOpen = { node = Lib.Playlist(it) })
            is Lib.M3u -> {
                val l by androidx.compose.runtime.produceState(emptyList<Track>(), n.path) {
                    value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.umutk.pulse.extras.music.M3uFiles.load(n.path, tracks) }
                }
                SongList(l.withIndex().toList(), current, style, { onPlayTracks(l, it) }, onPlayTracks)
            }
            is Lib.Playlist -> {
                val l = remember(n.name) { com.umutk.pulse.extras.music.Playlists.load(ctx, n.name) }
                SongList(l.withIndex().toList(), current, style, { onPlayTracks(l, it) }, onPlayTracks)
            }
            is Lib.Quick -> {
                val ix = remember(n.kind, tracks) {
                    val st = com.umutk.pulse.extras.music.stats.MusicStats
                    val byPath = tracks.withIndex().associateBy { it.value.path }
                    when (n.kind) {
                        0 -> st.mostPlayed(ctx, 100).mapNotNull { byPath[it.path] }
                        1 -> st.recent(ctx, 100).mapNotNull { byPath[it.path] }
                        else -> tracks.withIndex().filter { it.value.dateAdded > 0 }.sortedByDescending { it.value.dateAdded }.take(100)
                    }
                }
                SongList(ix, current, style, onPlay, onPlayTracks)
            }
            Lib.Favs -> {
                // the songs marked as favourite and the ones that were given stars, each with its star count: sorted by stars (most first) or by name
                val fav = com.umutk.pulse.extras.music.stats.MusicStats.favourites(ctx)
                val stars = com.umutk.pulse.extras.music.stats.MusicStats.ratings(ctx)
                var byStars by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(true) }
                var favReversed by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
                val items = remember(tracks, fav, stars, byStars, favReversed) {
                    val l = tracks.withIndex().filter { it.value.path in fav || (stars[it.value.path] ?: 0) > 0 }
                    val sorted = if (byStars) l.sortedWith(compareByDescending<IndexedValue<Track>> { stars[it.value.path] ?: 0 }.thenBy { it.value.displayName().lowercase() })
                    else l.sortedBy { it.value.displayName().lowercase() }
                    if (favReversed) sorted.reversed() else sorted
                }
                SongList(items, current, style, onPlay, onPlayTracks, stars, headerExtra = {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(style.chip).clickable { favReversed = !favReversed }, contentAlignment = Alignment.Center) {
                        Icon(if (favReversed) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward, tr("Direction", "Yön"), tint = style.accent, modifier = Modifier.size(22.dp))
                    }
                    Box(Modifier.size(40.dp).clip(CircleShape).background(style.chip).clickable { byStars = !byStars }, contentAlignment = Alignment.Center) {
                        Icon(if (byStars) Icons.Rounded.Star else Icons.Rounded.SortByAlpha, tr("Sort", "Sırala"), tint = style.accent, modifier = Modifier.size(22.dp))
                    }
                })
            }
            Lib.Folders -> {
                val groups = remember(tracks) { tracks.groupBy { it.folderName() }.toList().sortedBy { it.first.lowercase() } }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 8.dp)) {
                    itemsIndexed(groups) { _, (name, list) ->
                        CatRow(Icons.Rounded.Folder, Color(0xFF4A7BD6), name, style, count = list.size) { node = Lib.Folder(name) }
                    }
                }
            }
            is Lib.Folder -> SongList(tracks.withIndex().filter { it.value.folderName() == n.name }, current, style, onPlay, onPlayTracks)
            is Lib.Tree -> {
                val dirs = remember(tracks, n.dir) {
                    tracks.map { dirOf(it.path) }.filter { it.startsWith(n.dir + "/") }
                        .map { n.dir + "/" + it.removePrefix(n.dir + "/").substringBefore('/') }.distinct().sorted()
                }
                val here = remember(tracks, n.dir) { tracks.withIndex().filter { dirOf(it.value.path) == n.dir } }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 8.dp)) {
                    itemsIndexed(dirs) { _, d -> CatRow(Icons.Rounded.Folder, Color(0xFF4A7BD6), d.substringAfterLast('/'), style) { node = Lib.Tree(d) } }
                    itemsIndexed(here) { _, (i, t) -> TrackRow(t, t == current, style, onClick = { onPlay(i) }) }
                }
            }
        }
        }
    }
}

/** Category switcher: albums, artists, genres, years, composers, folders and the folder tree in one horizontal row. */
@Composable
private fun CatChips(selected: Any?, root: String, style: PowerampStyle, onNode: (Lib) -> Unit) {
    val chips = buildList<Pair<Any, Pair<String, Lib>>> {
        catNames.forEachIndexed { k, name -> add(k to (name to Lib.Cat(k))) }
        add("folders" to (tr("Folders", "Klasörler") to Lib.Folders))
        add("tree" to (tr("Folder tree", "Klasör ağacı") to Lib.Tree(root)))
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        chips.forEach { (key, p) ->
            val on = key == selected
            Text(p.first, color = if (on) style.onAccent else style.onBackdrop, fontSize = 14.sp, maxLines = 1,
                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.clip(CircleShape).background(if (on) style.accent else style.chip).clickable { onNode(p.second) }.padding(horizontal = 14.dp, vertical = 7.dp))
        }
    }
}

/** A list of songs: icons on top play it in its order or shuffled; a tapped song starts this list from that song. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SongList(itemsIn: List<IndexedValue<Track>>, current: Track?, style: PowerampStyle, onPlay: (Int) -> Unit, onPlayTracks: (List<Track>, Int) -> Unit, stars: Map<String, Int>? = null, searchable: Boolean = false, hidePlay: Boolean = false, headerExtra: @Composable () -> Unit = {}, top: (@Composable () -> Unit)? = null, place: String? = null) {
    // a page opened on its own (an artist, an album ...) has a search of its own over its songs
    var q by remember { mutableStateOf("") }
    val items = remember(itemsIn, q) { if (q.isBlank()) itemsIn else itemsIn.filter { (_, t) -> t.displayName().foldHas(q) || t.artist.foldHas(q) || t.album.foldHas(q) } }
    val songs = remember(items) { items.map { it.value } }
    val appCtx = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val starMap = stars ?: remember { com.umutk.pulse.extras.music.stats.MusicStats.ratings(appCtx) }
    // an empty page says so instead of staying blank
    if (itemsIn.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(tr("No songs here", "Burada şarkı yok"), color = style.textDim, fontSize = 15.sp) }
        return
    }
    // how the songs are laid out: one per row, or two or three to a row with the cover on top and the name under it
    // (the column count is back to one list each time the songs are opened: it is not kept for good)
    var cols by remember { androidx.compose.runtime.mutableIntStateOf(1) }
    // many songs at once: a long press picks the first, a tap picks or drops the next ones; the bin deletes them after one question
    var picked by remember { mutableStateOf(setOf<String>()) }
    var askDelete by remember { mutableStateOf(false) }
    val selecting = picked.isNotEmpty()
    val scope = rememberCoroutineScope()
    val sysDelete = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == android.app.Activity.RESULT_OK) { android.widget.Toast.makeText(appCtx, tr("Deleted", "Silindi"), android.widget.Toast.LENGTH_SHORT).show(); picked = emptySet() }
        scope.launch { com.umutk.pulse.extras.music.MusicLibrary.refresh(appCtx) }
    }
    BackHandler(enabled = selecting) { picked = emptySet() }
    fun toggle(t: Track) { picked = if (t.path in picked) picked - t.path else picked + t.path }
    if (askDelete) com.umutk.pulse.WinAlert(
        onDismissRequest = { askDelete = false },
        title = { Text(tr("Delete ${picked.size} songs?", "${picked.size} şarkı silinsin mi?")) },
        text = { Text(tr("The files are deleted from the phone. This cannot be undone.", "Dosyalar telefondan silinir. Bu geri alınamaz.")) },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                askDelete = false
                val victims = songs.filter { it.path in picked }
                scope.launch {
                    val out = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { deleteTracks(appCtx, victims) }
                    if (out.ask != null) {
                        // Android 11 and newer: one system question for all the songs that were left
                        runCatching { sysDelete.launch(androidx.activity.result.IntentSenderRequest.Builder(out.ask).build()) }
                    } else {
                        android.widget.Toast.makeText(appCtx, if (out.failed == 0) tr("Deleted", "Silindi") else tr("${out.deleted} deleted, ${out.failed} could not be", "${out.deleted} silindi, ${out.failed} silinemedi"), android.widget.Toast.LENGTH_SHORT).show()
                        picked = emptySet()
                        com.umutk.pulse.extras.music.MusicLibrary.refresh(appCtx)
                    }
                }
            }) { Text(tr("Delete", "Sil")) }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = { askDelete = false }) { Text(tr("Cancel", "Vazgeç")) } },
    )
    val stars5: @Composable (Track, Dp) -> Unit = { t, sz ->
        val n = (starMap[t.path] ?: 0).coerceAtMost(5)
        if (n > 0) Row(verticalAlignment = Alignment.CenterVertically) { repeat(n) { Icon(Icons.Rounded.Star, null, tint = Color.White, modifier = Modifier.size(sz)) } }
    }
    val header: @Composable () -> Unit = {
        if (selecting) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            // the number of picked songs stands at the left, where the count of the list was; the buttons are on the right
            Text("${picked.size}", color = style.accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(tr("selected", "seçili"), color = style.textDim, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Box(Modifier.size(40.dp).clip(CircleShape).background(style.chip).clickable { picked = songs.map { it.path }.toSet() }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.SelectAll, tr("Select all", "Tümünü seç"), tint = style.accent, modifier = Modifier.size(22.dp)) }
            Box(Modifier.size(40.dp).clip(CircleShape).background(style.chip).clickable {
                // the picked songs play next, in the order they are listed
                com.umutk.pulse.extras.music.MusicPlayerEngine.get(appCtx).playNext(songs.filter { it.path in picked }); picked = emptySet()
            }, contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon("forward", style.accent, 22.dp) }
            Box(Modifier.size(40.dp).clip(CircleShape).background(style.chip).clickable { askDelete = true }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Delete, tr("Delete", "Sil"), tint = Color(0xFFFF5A5F), modifier = Modifier.size(22.dp)) }
            Box(Modifier.size(40.dp).clip(CircleShape).background(style.chip).clickable { picked = emptySet() }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Close, tr("Cancel", "Vazgeç"), tint = style.accent, modifier = Modifier.size(22.dp)) }
        } else Column {
        val keys = com.umutk.pulse.extras.music.rememberSearchKeys()
        if (searchable) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clip(CircleShape).background(style.chip).then(keys.box).padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Search, null, tint = style.textDim, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (q.isEmpty()) Text(tr("Search", "Ara"), color = style.textDim, fontSize = 15.sp)
                androidx.compose.foundation.text.BasicTextField(q, { q = it }, singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = style.onBackdrop, fontSize = 15.sp), cursorBrush = androidx.compose.ui.graphics.SolidColor(style.accent), modifier = Modifier.fillMaxWidth().then(keys.field))
            }
            if (q.isNotEmpty()) Icon(Icons.Rounded.Close, null, tint = style.textDim, modifier = Modifier.size(20.dp).clickable { q = "" })
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            // Play and Shuffle side by side on the left, the number of songs and the view button at the right edge
            headerExtra()
            // (a page with its play and shuffle floating over the cover has no pair here)
            if (!hidePlay) ListAction(Icons.Rounded.PlayArrow, tr("Play", "Çal"), style) { com.umutk.pulse.extras.music.PlayModes.inOrderNext(); onPlayTracks(songs, 0) }
            if (!hidePlay) ListAction(Icons.Rounded.Shuffle, tr("Shuffle", "Karıştır"), style) { com.umutk.pulse.extras.music.PlayModes.shuffleListNext(); onPlayTracks(songs.shuffled(), 0) }
            Spacer(Modifier.weight(1f))
            Text("${items.size}", color = style.textDim, fontSize = 13.sp)
            Box(Modifier.size(40.dp).clip(CircleShape).background(style.chip).clickable { cols = cols % 3 + 1 }, contentAlignment = Alignment.Center) {
                // the picture says the layout: a list for one column, 2 x 2 or 3 x 3 squares for the grids (no number)
                ViewModeGlyph(cols, style.accent, Modifier.size(22.dp))
            }
        }
        }
    }
    val at = place?.let { LibPlace.rows[it] }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(at?.first ?: 0, at?.second ?: 0)
    if (place != null) androidx.compose.runtime.DisposableEffect(place) {
        onDispose { LibPlace.rows[place] = listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
    }
    if (cols == 1) LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 8.dp)) {
        top?.let { p -> item { p() } }
        item { header() }
        itemsIndexed(items) { pos, (_, t) -> TrackRow(t, t == current, style, onClick = { if (selecting) toggle(t) else onPlayTracks(songs, pos) }, onLongClick = { toggle(t) }, checked = t.path in picked, trailing = {
            Box(Modifier.padding(end = 8.dp)) { stars5(t, 13.dp) }
        }) }
    } else androidx.compose.foundation.lazy.grid.LazyVerticalGrid(androidx.compose.foundation.lazy.grid.GridCells.Fixed(cols), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        top?.let { p -> item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { p() } }
        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { header() }
        gridItemsIndexed(items) { pos, (_, t) ->
            val art = rememberTrackArt(t)
            Column(Modifier.combinedClickable(onClick = { if (selecting) toggle(t) else onPlayTracks(songs, pos) }, onLongClick = { toggle(t) })) {
                Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(style.chip), contentAlignment = Alignment.Center) {
                    if (art != null) Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Icon(Icons.Rounded.MusicNote, null, tint = style.textDim, modifier = Modifier.size(32.dp))
                    if (t.path in picked) Box(Modifier.fillMaxSize().background(style.accent.copy(alpha = .35f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                }
                Text(t.displayName(), color = if (t == current) style.accent else style.onBackdrop, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                stars5(t, 11.dp)
            }
        }
    }
}

/**
 * The cover of an artist or album page: a square as wide as the screen with soft corners, at the top. An artist's page shows the artist's own picture (fetched by name, the
 * album cover meanwhile). Play and shuffle float over its foot, round, on a soft shade, so they sit on the picture and not between it and the black.
 */
@Composable
private fun BigCover(t: Track, style: PowerampStyle, artist: String? = null, onPlay: (() -> Unit)? = null, onShuffle: (() -> Unit)? = null) {
    val trackArt = rememberTrackArt(t)
    val photo = if (artist != null) rememberArtistPhoto(artist) else null
    val art = photo ?: trackArt
    val soft = RoundedCornerShape(28.dp)
    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).aspectRatio(1f).clip(soft).background(style.chip), contentAlignment = Alignment.Center) {
        if (art != null) Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(Icons.Rounded.MusicNote, null, tint = style.textDim, modifier = Modifier.size(64.dp))
        if (onPlay != null || onShuffle != null) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(110.dp).background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .55f)))))
            Row(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (onPlay != null) Box(Modifier.size(54.dp).clip(CircleShape).background(Color.White).clickable { onPlay() }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.PlayArrow, tr("Play", "Çal"), tint = Color.Black, modifier = Modifier.size(30.dp)) }
                if (onShuffle != null) Box(Modifier.size(54.dp).clip(CircleShape).background(Color.White).clickable { onShuffle() }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Shuffle, tr("Shuffle", "Karıştır"), tint = Color.Black, modifier = Modifier.size(26.dp)) }
            }
        }
    }
}

@Composable
private fun ListAction(icon: ImageVector, label: String, style: PowerampStyle, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(style.accent).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = style.onAccent, modifier = Modifier.size(24.dp)) }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun CatRow(icon: ImageVector, color: Color, label: String, style: PowerampStyle, count: Int = -1, art: Track? = null, open: Boolean = false, artist: String? = null, onLong: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLong).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val ctxA = androidx.compose.ui.platform.LocalContext.current
        val pic by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, artist) { value = artist?.let { n -> kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.umutk.pulse.extras.music.ArtistArt.load(ctxA, n) ?: if (com.umutk.pulse.extras.music.ArtistArt.fetchOnline(ctxA, n)) com.umutk.pulse.extras.music.ArtistArt.load(ctxA, n) else null
        } } }
        val cover = pic ?: rememberTrackArt(art)
        Box(Modifier.size(40.dp).clip(CircleShape).background(color.copy(alpha = .45f)), contentAlignment = Alignment.Center) {
            if (cover != null) Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Icon(icon, null, tint = Color.White.copy(alpha = .92f), modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(16.dp))
        Text(label, color = style.onBackdrop, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (count >= 0) Text("$count", color = style.textDim, fontSize = 13.sp)
        trailing?.invoke()
        if (open) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = style.textDim)
    }
}

/** What a search found: the songs with their place in the library, the albums, the artists, and all of their songs once. */
private class SearchFound(val hits: List<IndexedValue<Track>>, val songs: List<Track>, val albums: List<Pair<String, List<Track>>>, val artists: List<Pair<String, List<Track>>>, val all: List<Track>) {
    companion object { val NONE = SearchFound(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()) }
}

/** The library's names already folded for searching (see fold), made once per library, so a key press only compares texts. Off the main thread. */
private class SearchIndex(val library: List<Track>) {
    private class Row(val at: IndexedValue<Track>, val hay: String, val artist: String, val album: String)
    private val rows = library.withIndex().map { v ->
        val t = v.value
        val artist = t.artist?.takeIf { it.isNotBlank() }?.fold().orEmpty(); val album = t.album?.takeIf { it.isNotBlank() }?.fold().orEmpty()
        Row(v, t.displayName().fold() + "\n" + t.title.orEmpty().fold() + "\n" + artist + "\n" + album + "\n" + t.path.fold(), artist, album)
    }

    fun find(query: String): SearchFound {
        val q = query.fold()
        val hits = rows.filter { it.hay.contains(q) }.map { it.at }
        val songs = hits.map { it.value }
        val albums = rows.filter { it.album.contains(q) && it.album.isNotEmpty() }.map { it.at.value }.groupBy { com.umutk.pulse.extras.music.AlbumIndex.label(it) ?: it.album.orEmpty() }.toList().map { (k, v) -> k to v.sortedWith(com.umutk.pulse.extras.music.AlbumIndex.order) }
        val artists = rows.filter { it.artist.contains(q) && it.artist.isNotEmpty() && it.artist != "<unknown>" }.map { it.at.value }.groupBy { it.artist.orEmpty() }.toList()
        return SearchFound(hits, songs, albums, artists, (songs + albums.flatMap { it.second } + artists.flatMap { it.second }).distinctBy { it.path })
    }

    companion object {
        @Volatile private var last: SearchIndex? = null
        fun of(library: List<Track>): SearchIndex = last?.takeIf { it.library === library } ?: SearchIndex(library).also { last = it }
    }
}

/** The artist's photo for a search row: the kept one at once, one from the internet only when the row stays a moment (not for every letter typed). */
@Composable
private fun rememberArtistPhoto(name: String): androidx.compose.ui.graphics.ImageBitmap? {
    val ctx = LocalContext.current.applicationContext
    return androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, name) {
        val io = kotlinx.coroutines.Dispatchers.IO
        delay(60)
        value = kotlinx.coroutines.withContext(io) { com.umutk.pulse.extras.music.ArtistArt.load(ctx, name) }
        if (value == null) {
            delay(900)
            value = kotlinx.coroutines.withContext(io) { if (com.umutk.pulse.extras.music.ArtistArt.fetchOnline(ctx, name)) com.umutk.pulse.extras.music.ArtistArt.load(ctx, name) else null }
        }
    }.value
}

/**
 * Search over the library by title and path. Results keep their library index when played.
 * The lyrics chip switches the results to an online lyrics search of the same text (the lyrics search screen's rule).
 */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun SearchScreen(library: List<Track>, current: Track?, style: PowerampStyle, onPlay: (Int) -> Unit, modifier: Modifier = Modifier, onPlayList: (List<Track>, Int) -> Unit = { _, _ -> }, autoKeyboard: Boolean = true) {
    // the text lives in MusicNav: an artist or album page opened from here returns to the same search
    // coming back to the search selects the last text, so typing replaces it at once
    var field by remember { val q = com.umutk.pulse.extras.music.MusicNav.searchQuery; mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(q, androidx.compose.ui.text.TextRange(0, q.length))) }
    val query = field.text
    LaunchedEffect(query) { com.umutk.pulse.extras.music.MusicNav.searchQuery = query }
    // what the page shows: 0 everything, 1 songs, 2 albums, 3 artists, 4 lyrics (icons only, no words)
    var kind by remember { mutableIntStateOf(0) }
    fun openFromSearch(album: String?, artist: String?) {
        com.umutk.pulse.extras.music.MusicNav.fromSearch = true
        if (album != null) com.umutk.pulse.extras.music.MusicNav.album = album
        if (artist != null) com.umutk.pulse.extras.music.MusicNav.artist = artist
    }
    var lyricHits by remember { mutableStateOf<List<LyricHit>>(emptyList()) }
    var lyricsBusy by remember { mutableStateOf(false) }
    var lyricsOpen by remember { mutableStateOf<LyricsResult?>(null) }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val fg = style.onBackdrop
    // the library is looked through off the main thread a moment after the last key: it was done for every key on the main thread, all songs, several times over
    val everything = remember(library) { library.withIndex().toList() }
    var found by remember { mutableStateOf(SearchFound.NONE) }
    LaunchedEffect(query, library) {
        if (query.isBlank()) { found = SearchFound.NONE; return@LaunchedEffect }
        delay(120)
        found = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { SearchIndex.of(library).find(query) }
    }
    val hits = if (query.isBlank()) everything else found.hits
    // the songs of the results, the albums and the artists that match: play and shuffle play these (never the lyrics hits, they have no file)
    val shown = if (query.isBlank()) SearchFound.NONE else found
    val songHits = shown.songs
    val albumGroups = shown.albums
    val artistGroups = shown.artists
    val allFound = shown.all
    // the lyrics are searched while the text is typed: no extra switch
    LaunchedEffect(query) {
        lyricHits = emptyList()
        if (query.trim().length < 3) { lyricsBusy = false; return@LaunchedEffect }
        delay(900)
        lyricsBusy = true
        // the phone's lyrics first (instant), then the online catalogue
        lyricHits = Lyrics.searchByText(ctx, query, online = false)
        lyricHits = Lyrics.searchByText(ctx, query)
        lyricsBusy = false
    }
    // YouTube Music and Spotify (a setting): searched after a pause in the typing, listed after the songs on the phone
    var online by remember { mutableStateOf<List<com.umutk.pulse.extras.music.OnlineMusic.Hit>>(emptyList()) }
    // the ⋮ menu of an online result (held or its dots): play next, add to queue
    var onlineMenu by remember { mutableStateOf<com.umutk.pulse.extras.music.OnlineMusic.Hit?>(null) }
    onlineMenu?.let { h -> OnlineHitSheet(h) { onlineMenu = null } }
    LaunchedEffect(query) {
        online = emptyList()
        if (query.trim().length < 2 || !com.umutk.pulse.extras.music.MusicSettings.onlineSearch(ctx)) return@LaunchedEffect
        delay(1_000)
        val yt = com.umutk.pulse.extras.music.OnlineMusic.youtube(ctx, query)
        val sp = com.umutk.pulse.extras.music.OnlineMusic.spotify(ctx, query)
        online = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { com.umutk.pulse.extras.music.OnlineMusic.merge(library, yt, sp) }
    }
    // the search always opens with the keyboard up; an earlier text comes back selected, ready to be typed over
    // the search drawn under the now playing page while it is pulled down, and the one that takes over after the pull, keep the keyboard down:
    // each of them asked for it, so a pull down made the keyboard come up, go down and come up again
    val keys = com.umutk.pulse.extras.music.rememberSearchKeys(open = remember { autoKeyboard && android.os.SystemClock.uptimeMillis() - com.umutk.pulse.extras.music.MusicNav.pulledBackAt >= 2_000L })
    Box(modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp).clip(CircleShape).background(SearchGlass).then(keys.box).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, null, tint = style.textDim, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = field,
                onValueChange = { field = it },
                singleLine = true,
                // the typed text always reads on the field: in the blended and AMOLED backdrops the backdrop ink could be the field's own colour
                textStyle = TextStyle(color = run {
                    val chipL = SearchGlass.copy(alpha = 1f).luminance()
                    if (kotlin.math.abs(fg.luminance() - chipL) < .35f || fg.alpha < .5f) (if (chipL > .5f) Color.Black else Color.White) else fg
                }, fontSize = 17.sp),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier.weight(1f).then(keys.field),
            )
            if (query.isNotEmpty()) {
                // a 40 dp touch target around the 22 dp glyph
                Box(
                    Modifier.size(40.dp).clip(CircleShape)
                        .semantics { contentDescription = tr("Clear", "Temizle"); role = Role.Button }
                        .clickable { field = androidx.compose.ui.text.input.TextFieldValue("") },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Close, null, tint = style.textDim, modifier = Modifier.size(22.dp)) }
            }
        }
        Spacer(Modifier.height(8.dp))
        // the kinds as round icons: list = all, note = songs, disc = albums, person = artists, mic = lyrics
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(Icons.Rounded.Menu to tr("All", "Tümü"), Icons.Rounded.MusicNote to tr("Songs", "Şarkılar"), Icons.Rounded.Album to tr("Albums", "Albümler"), Icons.Rounded.Person to tr("Artists", "Sanatçılar"), Icons.Rounded.Mic to tr("Lyrics", "Sözler")).forEachIndexed { i, (ic, name) ->
                val on = kind == i
                Box(
                    Modifier.weight(1f).height(44.dp).clip(CircleShape).background(if (on) Color.White else SearchGlass)
                        .semantics { contentDescription = name; role = Role.Tab; selected = on }
                        .clickable { kind = i },
                    contentAlignment = Alignment.Center,
                ) { Icon(ic, null, tint = if (on) Color.Black else style.textDim, modifier = Modifier.size(24.dp)) }
            }
        }
        Spacer(Modifier.height(8.dp))
        // play and shuffle for everything found, then the songs, the albums and the artists (each with its own play and shuffle), and last the lyrics that contain the text
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // the artists on top: one row of round pictures that scrolls sideways
            if (artistGroups.isNotEmpty() && kind == 0) item {
                androidx.compose.foundation.lazy.LazyRow(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    itemsIndexed(artistGroups, key = { _, g -> g.first }) { _, (name, list) ->
                        val photo = rememberArtistPhoto(name)
                        val art = photo ?: rememberTrackArt(list.firstOrNull(), row = true)
                        Column(Modifier.width(76.dp).clip(RoundedCornerShape(12.dp)).clickable { openFromSearch(null, name) }, horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(72.dp).clip(CircleShape).background(SearchGlass), contentAlignment = Alignment.Center) {
                                if (art != null) Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Icon(Icons.Rounded.Person, null, tint = style.textDim, modifier = Modifier.size(32.dp))
                            }
                            Text(name, color = fg, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
            // the artists kind: a list of the artists, round picture and name
            if (kind == 3) itemsIndexed(artistGroups, key = { _, g -> "artist:" + g.first }) { _, (name, list) ->
                val photo = rememberArtistPhoto(name)
                val art = photo ?: rememberTrackArt(list.firstOrNull(), row = true)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { openFromSearch(null, name) }.padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(SearchGlass), contentAlignment = Alignment.Center) {
                        if (art != null) Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Icon(Icons.Rounded.Person, null, tint = style.textDim, modifier = Modifier.size(24.dp))
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(name, color = fg, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${list.size}", color = style.textDim, fontSize = 12.sp)
                    }
                    SearchRoundBtn(Icons.Rounded.PlayArrow, style) { onPlayList(list, 0) }
                }
            }
            // shuffle and play of what the kind shows: round outlined icon buttons
            val playSet = when (kind) { 1 -> songHits; 2 -> albumGroups.flatMap { it.second }; 3 -> artistGroups.flatMap { it.second }; 4 -> emptyList(); else -> allFound }
            if (playSet.isNotEmpty()) item {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(Icons.Rounded.Shuffle to true, Icons.Rounded.PlayArrow to false).forEach { (ic, shuf) ->
                        Box(Modifier.size(width = 64.dp, height = 44.dp).clip(CircleShape).border(1.dp, style.textDim.copy(alpha = .45f), CircleShape)
                            .semantics { contentDescription = if (shuf) tr("Shuffle", "Karıştır") else tr("Play", "Çal"); role = Role.Button }
                            .clickable { if (shuf) com.umutk.pulse.extras.music.PlayModes.shuffleListNext() else com.umutk.pulse.extras.music.PlayModes.inOrderNext(); onPlayList(if (shuf) playSet.shuffled() else playSet, 0) }, contentAlignment = Alignment.Center) {
                            Icon(ic, null, tint = style.onBackdrop, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
            if (songHits.isNotEmpty() && (kind == 0 || kind == 1)) item { SearchHeader(tr("Songs", "Şarkılar"), style, { com.umutk.pulse.extras.music.PlayModes.inOrderNext(); onPlayList(songHits, 0) }, { com.umutk.pulse.extras.music.PlayModes.shuffleListNext(); onPlayList(songHits.shuffled(), 0) }) }
            if (kind == 0 || kind == 1) { if (query.isNotBlank()) itemsIndexed(hits, key = { _, h -> h.index }) { pos, (_, t) -> TrackRow(t, t == current, style, onClick = { onPlayList(songHits, pos) }, onLongClick = { com.umutk.pulse.extras.music.SongMenus.open(t) }, trailing = { SearchMore(style) { com.umutk.pulse.extras.music.SongMenus.open(t) } }) }
            else itemsIndexed(hits, key = { _, h -> h.index }) { _, (i, t) -> TrackRow(t, t == current, style, onClick = { onPlay(i) }, onLongClick = { com.umutk.pulse.extras.music.SongMenus.open(t) }, trailing = { SearchMore(style) { com.umutk.pulse.extras.music.SongMenus.open(t) } }) } }
            if (online.isNotEmpty() && (kind == 0 || kind == 1)) {
                item { SearchHeader(tr("Online", "Çevrimiçi"), style, { com.umutk.pulse.extras.music.PlayModes.inOrderNext(); com.umutk.pulse.extras.music.OnlineMusic.start(ctx, online, 0, similar = true) }, { com.umutk.pulse.extras.music.PlayModes.shuffleListNext(); com.umutk.pulse.extras.music.OnlineMusic.start(ctx, online.shuffled(), 0, similar = true) }) }
                itemsIndexed(online) { oi, h ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).combinedClickable(onLongClick = { onlineMenu = h }) { com.umutk.pulse.extras.music.OnlineMusic.start(ctx, online, oi, similar = true) }.padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(SearchGlass)) { coil.compose.AsyncImage(h.thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(com.umutk.pulse.extras.music.shownTitle(h.title), color = fg, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(h.artist + "  ·  " + (if (h.source == "sp") "Spotify" else "YouTube Music"), color = style.textDim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        SearchMore(style) { onlineMenu = h }
                    }
                }
            }
            if (albumGroups.isNotEmpty() && (kind == 0 || kind == 2)) {
                item { SearchHeader(tr("Albums", "Albümler"), style, { com.umutk.pulse.extras.music.PlayModes.inOrderNext(); onPlayList(albumGroups.flatMap { it.second }, 0) }, { com.umutk.pulse.extras.music.PlayModes.shuffleListNext(); onPlayList(albumGroups.flatMap { it.second }.shuffled(), 0) }) }
                itemsIndexed(albumGroups, key = { _, g -> "album:" + g.first }) { _, (name, list) ->
                    val art = rememberTrackArt(list.firstOrNull(), row = true)
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { openFromSearch(name, null) }.padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(SearchGlass), contentAlignment = Alignment.Center) {
                            if (art != null) Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Icon(Icons.Rounded.Album, null, tint = style.textDim, modifier = Modifier.size(24.dp))
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(name, color = fg, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(list.firstOrNull()?.artist.orEmpty().takeIf { it.isNotBlank() && !it.equals("<unknown>", true) }?.let { "$it · ${list.size}" } ?: "${list.size}", color = style.textDim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        SearchRoundBtn(Icons.Rounded.PlayArrow, style) { onPlayList(list, 0) }
                    }
                }
            }
            if ((lyricHits.isNotEmpty() || lyricsBusy) && (kind == 0 || kind == 4)) item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SearchHeader(tr("Lyrics", "Sözler"), style)
                    if (lyricsBusy) CircularProgressIndicator(Modifier.padding(start = 12.dp, top = 8.dp).size(16.dp), color = style.accent, strokeWidth = 2.dp)
                }
            }
            itemsIndexed(if (kind == 0 || kind == 4) lyricHits else emptyList()) { _, h ->
                // the song's cover beside the hit (device songs; online hits have no file)
                val hitTrack = remember(h.id) { h.id.takeIf { it.startsWith("file:") }?.removePrefix("file:")?.let { p -> library.firstOrNull { it.path == p } } }
                val hitArt = rememberTrackArt(hitTrack, row = true)
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp)).background(SearchGlass)
                        .clickable { scope.launch { lyricsOpen = Lyrics.forHit(ctx, h) } }.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                if (hitArt != null) Image(hitArt, null, Modifier.padding(end = 10.dp).size(48.dp).clip(RoundedCornerShape(8.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                else Box(Modifier.padding(end = 10.dp).size(48.dp).clip(RoundedCornerShape(8.dp)).background(style.panel), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.MusicNote, null, tint = style.textDim, modifier = Modifier.size(22.dp)) }
                // a hit that is a song of the phone has a small play button: it plays that song at once (an online hit has no file)
                if (hitTrack != null) SearchRoundBtn(Icons.Rounded.PlayArrow, style, Modifier.padding(end = 8.dp)) { onPlayList(listOf(hitTrack), 0) }
                Column(Modifier.weight(1f)) {
                    Text(listOf(h.artist, com.umutk.pulse.extras.music.shownTitle(h.title)).filter { it.isNotBlank() }.joinToString(" - "), color = fg, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    h.before?.takeIf { it.isNotBlank() }?.let { Text(it, color = style.textDim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    Text(com.umutk.pulse.extras.lyrics.lyricMarked(h.line, query, style.accent), color = fg, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    h.after?.takeIf { it.isNotBlank() }?.let { Text(it, color = style.textDim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                }
            }
        }
    }
    // the opened lyrics fill the search page, close icon top right (same as the lyrics search)
    lyricsOpen?.let { r ->
        BackHandler { lyricsOpen = null }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            LyricsView(r, -1L, null, Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 48.dp), mark = query)
            Box(Modifier.align(Alignment.TopEnd).size(44.dp).clickable { lyricsOpen = null }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
        }
    }
    }
}

@Composable
private fun SearchHeader(text: String, style: PowerampStyle, onPlay: (() -> Unit)? = null, onShuffle: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), color = style.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 4.dp))
        // play and shuffle of this group, small, at the right end of its heading
        if (onPlay != null) SearchRoundBtn(Icons.Rounded.PlayArrow, style) { onPlay() }
        if (onShuffle != null) SearchRoundBtn(Icons.Rounded.Shuffle, style, Modifier.padding(start = 6.dp)) { onShuffle() }
    }
}

/** The three dots at the end of a search result: the song menu. */
@Composable
private fun SearchMore(style: PowerampStyle, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.MoreVert, tr("More", "Daha fazla"), tint = style.textDim, modifier = Modifier.size(22.dp))
    }
}

/** The song menu of an online search result: it is not in the queue yet, so it is put there first (right after the playing song, or at the end). */
@Composable
private fun OnlineHitSheet(h: com.umutk.pulse.extras.music.OnlineMusic.Hit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext
    fun said(ok: Boolean, yes: String) = Toast.makeText(app, if (ok) yes else tr("Could not open the song", "Şarkı açılamadı"), Toast.LENGTH_SHORT).show()
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        com.umutk.pulse.extras.music.BlurWindow()
        Column(Modifier.fillMaxWidth(.94f).clip(RoundedCornerShape(28.dp)).background(com.umutk.pulse.extras.music.menuBg(Color(0xFF222222))).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF333333))) { coil.compose.AsyncImage(h.thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(com.umutk.pulse.extras.music.shownTitle(h.title), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(h.artist, color = Color(0xFF9E9E9E), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(10.dp))
            listOf<Triple<ImageVector, String, () -> Unit>>(
                Triple(Icons.Rounded.SkipNext, tr("Play next", "Sonra oynat"), { onDismiss(); com.umutk.pulse.extras.music.OnlineMusic.enqueue(ctx, h, next = true) { said(it, tr("Plays next", "Sıradaki olarak çalacak")) } }),
                Triple(Icons.Rounded.QueueMusic, tr("Add to queue", "Sıraya ekle"), { onDismiss(); com.umutk.pulse.extras.music.OnlineMusic.enqueue(ctx, h, next = false) { said(it, tr("Added to queue", "Sıraya eklendi")) } }),
            ).forEach { (ic, label, run) ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = run).padding(horizontal = 8.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(ic, null, tint = Color.White, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(16.dp))
                    Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** The search page's cards: dark glass, so the blurred cover or canvas behind shows through instead of a grey chip. */
private val SearchGlass = Color.Black.copy(alpha = .42f)

/** A small round button of the search results. */
@Composable
private fun SearchRoundBtn(icon: ImageVector, style: PowerampStyle, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.size(34.dp).clip(CircleShape).background(SearchGlass).clickable(onClick = onClick), contentAlignment = Alignment.Center) { Icon(icon, null, tint = style.accent, modifier = Modifier.size(20.dp)) }
}

private val rowHeight = 64.dp

/**
 * Play queue. The current entry is highlighted, the handle drags an entry to a new place (applied on release),
 * the close icon removes it.
 */
@Composable
fun QueueScreen(
    tracks: List<Track>,
    currentIndex: Int,
    style: PowerampStyle,
    onPlay: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onMove: (Int, Int) -> Unit = { _, _ -> },
) {
    val ctx = LocalContext.current
    var from by remember { mutableIntStateOf(-1) }
    var off by remember { mutableFloatStateOf(0f) }
    val rowPx = with(LocalDensity.current) { rowHeight.toPx() }
    val count by rememberUpdatedState(tracks.size)
    val move by rememberUpdatedState(onMove)
    // picked songs: a held row starts the picking, and the finger slid on from there picks every row it passes
    var picked by remember { mutableStateOf(emptySet<Int>()) }
    LaunchedEffect(tracks.size) { picked = picked.filterTo(HashSet()) { it < tracks.size } }
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val edgePx = with(LocalDensity.current) { 72.dp.toPx() }
    val handlePx = with(LocalDensity.current) { 100.dp.toPx() }
    // while the finger is held near the top or the bottom the list moves under it and the rows it comes to are picked too
    var edge by remember { mutableFloatStateOf(0f) }
    var fingerY by remember { mutableFloatStateOf(-1f) }
    var anchor by remember { mutableIntStateOf(-1) }
    var base by remember { mutableStateOf(emptySet<Int>()) }
    fun rowAt(y: Float): Int? = list.layoutInfo.visibleItemsInfo.firstOrNull { y >= it.offset && y < it.offset + it.size }?.index
    fun spread() {
        val now = rowAt(fingerY) ?: return
        if (anchor < 0) return
        picked = base + (if (now >= anchor) anchor..now else now..anchor)
    }
    LaunchedEffect(edge) {
        while (edge != 0f) { list.scrollBy(edge); spread(); delay(16) }
    }
    Column(modifier.fillMaxSize()) {
        if (picked.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { picked = emptySet() }) { Icon(Icons.Rounded.Close, tr("Done", "Bitti"), tint = style.onBackdrop) }
                Text("${picked.size}", color = style.onBackdrop, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = { picked = if (picked.size == tracks.size) emptySet() else tracks.indices.toSet() }) { Icon(Icons.Rounded.SelectAll, tr("All", "Tümü"), tint = style.onBackdrop) }
                // the online songs among them go to YTXTube's downloads (a long video cut into songs is saved once)
                IconButton(onClick = {
                    val ids = picked.sorted().mapNotNull { tracks.getOrNull(it) }.mapNotNull { t -> com.umutk.pulse.extras.music.OnlineMusic.ofUrl(t.path)?.let { (h, id) -> Triple(t, h, id) } }.distinctBy { it.third }
                    ids.forEach { (t, h, id) -> runCatching { com.umutk.pulse.extras.ytx.YtxDownloadReceiver.send(ctx, id, h.title, h.artist, h.thumb, t.durationSec.coerceAtLeast(0).toLong()) } }
                    android.widget.Toast.makeText(ctx, if (ids.isEmpty()) tr("No online song among them", "Aralarında çevrimiçi şarkı yok") else tr("${ids.size} added to downloads", "${ids.size} şarkı indirmelere eklendi"), android.widget.Toast.LENGTH_SHORT).show()
                    if (ids.isNotEmpty()) picked = emptySet()
                }) { Icon(Icons.Rounded.Download, tr("Download", "İndir"), tint = style.onBackdrop) }
                IconButton(onClick = { picked.sortedDescending().forEach { if (it != currentIndex) onRemove(it) }; picked = emptySet() }) { Icon(Icons.Rounded.Delete, tr("Remove", "Kaldır"), tint = style.onBackdrop) }
            }
        }
    LazyColumn(
        Modifier.fillMaxSize().pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                // the reorder handle and the remove button keep their own touch
                if (down.position.x > size.width - handlePx) return@awaitEachGesture
                val slop = viewConfiguration.touchSlop
                val early = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    var gone = false
                    while (!gone) {
                        val c = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
                        if (c == null || !c.pressed || (c.position - down.position).getDistance() > slop) gone = true
                    }
                    true
                }
                if (early != null) return@awaitEachGesture
                val at = rowAt(down.position.y) ?: return@awaitEachGesture
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                base = picked; anchor = at; fingerY = down.position.y
                picked = base + at
                while (true) {
                    val c = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    c.consume()
                    if (!c.pressed) break
                    fingerY = c.position.y
                    edge = when { fingerY < edgePx -> -18f; fingerY > size.height - edgePx -> 18f; else -> 0f }
                    spread()
                }
                edge = 0f; anchor = -1; fingerY = -1f
            }
        },
        state = list, contentPadding = PaddingValues(bottom = 8.dp),
    ) {
        itemsIndexed(tracks) { i, t ->
            val dragging = i == from
            val idx by rememberUpdatedState(i)
            Box(
                Modifier.zIndex(if (dragging) 1f else 0f)
                    .graphicsLayer { translationY = if (dragging) off else 0f }
                    .background(if (dragging) style.chip else Color.Transparent),
            ) {
                TrackRow(t, i == currentIndex, style, checked = i in picked, onClick = { if (picked.isNotEmpty()) picked = if (i in picked) picked - i else picked + i else onPlay(i) }) {
                    IconButton(onClick = { onRemove(i) }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.Close, tr("Remove", "Kaldır"), tint = style.textDim)
                    }
                    Box(
                        Modifier.size(44.dp).pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { from = idx; off = 0f },
                                onDragEnd = {
                                    val to = (from + (off / rowPx).roundToInt()).coerceIn(0, count - 1)
                                    if (from >= 0 && to != from) move(from, to)
                                    from = -1; off = 0f
                                },
                                onDragCancel = { from = -1; off = 0f },
                            ) { c, d -> c.consume(); off += d.y }
                        }.semantics { contentDescription = tr("Reorder", "Sırala") },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.DragHandle, null, tint = style.textDim) }
                }
            }
        }
    }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun TrackRow(
    track: Track,
    selected: Boolean,
    style: PowerampStyle,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    checked: Boolean = false,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().height(rowHeight).background(if (checked) style.accent.copy(alpha = .32f) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val art = rememberTrackArt(track, row = true)
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(style.chip), contentAlignment = Alignment.Center) {
            if (art != null) Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Icon(Icons.Rounded.MusicNote, null, tint = if (selected) style.accent else style.textDim, modifier = Modifier.size(22.dp))
            // a picked song wears a check mark over its cover
            if (checked) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .55f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, null, tint = style.accent, modifier = Modifier.size(26.dp))
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.displayName(),
                color = if (selected) style.accent else style.onBackdrop,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(track.folderName(), color = style.textDim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) { trailing() }
    }
}

/** The music recap in the Poweramp library: one short ad opens it (shared with the music screen's recap: 30 minutes). */
@Composable
private fun RecapGated(back: () -> Unit) {
    val ctx = LocalContext.current
    val free = !com.umutk.pulse.ads.PulseAds.ENABLED || com.umutk.pulse.ads.Premium.on(ctx)
    var unlocked by remember { mutableStateOf(free || com.umutk.pulse.ads.AdUnlocks.isOpen(ctx, com.umutk.pulse.ads.AdUnlocks.PASS) || com.umutk.pulse.ads.AdUnlocks.isOpen(ctx, "recap")) }
    val gate = com.umutk.pulse.ads.rememberAdGate(tr("Music recap", "Müzik özeti"), tr("Watch a short ad to open the recap.", "Özeti açmak için kısa bir reklam izle."), key = "recap", minutes = 30)
    if (unlocked) {
        com.umutk.pulse.extras.music.stats.RecapScreen(back = back)
    } else {
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            com.umutk.pulse.PButton(tr("Watch an ad to open the recap", "Özeti açmak için reklam izle"), onClick = { gate { unlocked = true } })
        }
    }
}

/** The songs' layout button's picture: one column (a list), or a grid of two or three columns, drawn with the same weight as the other icons. */
@Composable
internal fun ViewModeGlyph(cols: Int, tint: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val w = size.width; val h = size.height
        if (cols <= 1) {
            // three rows: a dot and a bar each
            val r = w * .07f
            for (i in 0 until 3) {
                val y = h * (.2f + i * .3f)
                drawCircle(tint, r, androidx.compose.ui.geometry.Offset(w * .15f, y))
                drawRoundRect(tint, androidx.compose.ui.geometry.Offset(w * .32f, y - h * .07f), androidx.compose.ui.geometry.Size(w * .53f, h * .14f), androidx.compose.ui.geometry.CornerRadius(h * .07f))
            }
        } else {
            val n = cols
            val gap = w * .07f
            val cell = (w - gap * (n - 1)) / n
            val cellH = (h - gap * (n - 1)) / n
            val rad = cell * .18f
            for (row in 0 until n) for (col in 0 until n) {
                drawRoundRect(tint, androidx.compose.ui.geometry.Offset(col * (cell + gap), row * (cellH + gap)), androidx.compose.ui.geometry.Size(cell, cellH), androidx.compose.ui.geometry.CornerRadius(rad))
            }
        }
    }
}
