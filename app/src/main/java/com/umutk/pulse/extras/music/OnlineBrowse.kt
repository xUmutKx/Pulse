package com.umutk.pulse.extras.music

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * YouTube Music and Spotify browsed from inside the music player, as one client (in the way of Spotube): YouTube Music's popular songs and a search,
 * the Spotify playlists and liked songs of the signed-in account. Every song plays through YouTube Music in YTXTube (Spotify only lets its own app play).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun OnlineBrowse(startTab: Int = 0, embedded: Boolean = false, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(startTab) }           // 0 YouTube Music, 1 Spotify
    var query by remember { mutableStateOf("") }
    var list by remember { mutableStateOf<List<OnlineMusic.Hit>>(emptyList()) }
    var title by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var ytIn by remember { mutableStateOf(false) }
    var ytLists by remember { mutableStateOf<List<com.umutk.pulse.extras.ytx.PlaylistRef>>(emptyList()) }
    var spLists by remember { mutableStateOf<List<com.umutk.pulse.extras.spotify.SpPlaylist>>(emptyList()) }
    // YouTube Music's home under the chips, each part different from the others: a speed dial of nine suggested songs (3 x 3), suggestions that are playlists (the albums of the
    // artists you play most), what was played lately, and at the end the rest of the suggested songs
    var dial by remember { mutableStateOf<List<OnlineMusic.Hit>>(emptyList()) }
    var lists by remember { mutableStateOf<List<OnlineArtists.Album>>(emptyList()) }
    var recent by remember { mutableStateOf<List<OnlineMusic.Hit>>(emptyList()) }
    var mixSeeds by remember { mutableStateOf<List<OnlineMusic.Hit>>(emptyList()) }
    LaunchedEffect(tab) {
        if (tab != 0) return@LaunchedEffect
        val hist = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { OnlineMusic.history(ctx) }.getOrDefault(emptyList()) }
        recent = hist.take(12)
        mixSeeds = hist.take(60).filter { it.artist.isNotBlank() && it.ytId != null }.groupBy { it.artist.lowercase() }.entries.sortedByDescending { it.value.size }.take(6).map { it.value.first() }
        val top = hist.map { it.artist }.filter { it.isNotBlank() }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(3).map { it.key }
        lists = top.flatMap { a -> runCatching { OnlineArtists.albums(ctx, a).take(4) }.getOrDefault(emptyList()) }.distinctBy { it.url }.take(12)
    }
    // "Played": everything that was listened to in the player (online and on the phone), searched and filtered here
    // artists that fit the search, and the artist page (their albums, Play artist)
    var artists by remember { mutableStateOf<List<OnlineArtists.Artist>>(emptyList()) }
    var artist by remember { mutableStateOf<OnlineArtists.Artist?>(null) }
    // the artist's page as YouTube Music has it: a shelf of albums, a shelf of singles and EPs (each with its covers); the album search when the page doesn't come
    var shelves by remember { mutableStateOf<List<OnlineArtists.Shelf>>(emptyList()) }
    LaunchedEffect(artist) {
        shelves = emptyList()
        artist?.let { a -> shelves = OnlineArtists.page(ctx, a).ifEmpty { OnlineArtists.albums(ctx, a.name).takeIf { it.isNotEmpty() }?.let { listOf(OnlineArtists.Shelf(tr("Albums", "Albümler"), it)) }.orEmpty() } }
    }
    // the online playlists (songs kept by their id), the songs picked by a long press, and the songs the playlist window is open for
    var myLists by remember { mutableStateOf(OnlinePlaylists.names(ctx)) }
    var openList by remember { mutableStateOf<String?>(null) }
    var picked by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var pickFor by remember { mutableStateOf<List<OnlineMusic.Hit>?>(null) }
    LaunchedEffect(list) { picked = emptySet() }
    pickFor?.let { hs -> OnlinePlaylistPicker(hs) { pickFor = null; picked = emptySet(); myLists = OnlinePlaylists.names(ctx) } }
    var played by remember { mutableStateOf(false) }
    // a mix, a suggestion or a playlist opened from the home: a page of its own like an album (cover, name, play), Back returns to the home as it was
    var album by remember { mutableStateOf(false) }
    var albumCover by remember { mutableStateOf<String?>(null) }
    // an album opened from an artist's page goes back to that page (its songs), one opened from the home to the home
    var beforeAlbum by remember { mutableStateOf<Pair<List<OnlineMusic.Hit>, String>?>(null) }
    fun closeAlbum() {
        album = false; openList = null; picked = emptySet()
        val b = beforeAlbum; beforeAlbum = null
        if (b != null) { list = b.first; title = b.second } else { list = OnlineHomeCache.list; title = OnlineHomeCache.title }
    }
    BackHandler { if (picked.isNotEmpty()) picked = emptySet() else if (played) played = false else if (album) closeAlbum() else if (artist != null) artist = null else onBack() }
    var playedKind by remember { mutableIntStateOf(0) }   // 0 all, 1 online, 2 on the phone
    var ytSec by remember { mutableIntStateOf(0) }       // YouTube Music's own tabs: 0 Home, 1 Explore, 2 Library
    // each load takes a number: only the newest one may fill the list (an older search, or the home refreshing in the background, finishing late
    // used to swap the results under your finger)
    val seq = remember { intArrayOf(0) }
    fun show(t: String, load: suspend () -> List<OnlineMusic.Hit>) {
        played = false; title = t; busy = true; val my = ++seq[0]
        scope.launch { val r = runCatching { load() }.getOrDefault(emptyList()); if (my == seq[0]) { list = r; busy = false } }
    }
    fun openAlbum(t: String, cover: String?, load: suspend () -> List<OnlineMusic.Hit>) {
        if (!album) beforeAlbum = if (artist != null || query.isNotBlank()) list to title else null
        picked = emptySet(); albumCover = cover; album = true; list = emptyList(); show(t, load)
    }
    LaunchedEffect(tab) {
        // the home of the last visit shows at once (no empty flash, no tiles sliding in); the fresh one replaces it when it comes
        if (tab == 0 && OnlineHomeCache.dial.isNotEmpty()) { list = OnlineHomeCache.list; dial = OnlineHomeCache.dial; title = OnlineHomeCache.title; ytLists = OnlineHomeCache.yt; ytIn = OnlineHomeCache.ytIn }
        else list = emptyList()
        if (tab == 0) {
            // signed in to YouTube Music (in YTXTube): your own liked songs first, then your playlists; else what is popular
            ytIn = OnlineMusic.ytSignedIn(ctx)
            ytLists = (if (ytIn) OnlineMusic.ytPlaylists(ctx) else emptyList()).ifEmpty { if (ytIn) OnlineHomeCache.yt else emptyList() }
            OnlineHomeCache.yt = ytLists; OnlineHomeCache.ytIn = ytIn
            // what was played here comes first: the "For you" list (the radio of the latest songs); with nothing played yet, your liked songs or what is popular
            fun home(t: String, load: suspend () -> List<OnlineMusic.Hit>) {
                val keep = OnlineHomeCache.dial.isNotEmpty()
                if (keep) { val my = seq[0]; scope.launch {
                    val all = runCatching { load() }.getOrDefault(emptyList())
                    if (all.size > 9 && my == seq[0] && query.isBlank() && !album && !played) { dial = all.take(9); list = all.drop(9); title = t; OnlineHomeCache.dial = dial; OnlineHomeCache.list = list; OnlineHomeCache.title = t }
                } } else show(t) { val all = load(); dial = all.take(9); all.drop(9).also { OnlineHomeCache.dial = dial; OnlineHomeCache.list = it; OnlineHomeCache.title = t } }
            }
            if (OnlineMusic.history(ctx).isNotEmpty()) home(tr("More for you", "Senin için daha fazlası")) { OnlineMusic.forYou(ctx) }
            else if (ytIn) home(tr("Your liked songs", "Beğendiğin şarkılar")) { OnlineMusic.ytLiked(ctx) } else home(tr("Popular now", "Şu an popüler")) { OnlineMusic.youtube(ctx, "top hits this week") }
        }
        else {
            spLists = runCatching { com.umutk.pulse.extras.spotify.SpotifyApi(ctx).playlists() }.getOrDefault(emptyList())
            show(tr("Liked songs", "Beğenilen şarkılar")) { com.umutk.pulse.extras.spotify.SpotifyApi(ctx).liked().map { OnlineMusic.Hit(it.title, it.artist, it.image, "sp", null) } }
        }
    }
    LaunchedEffect(query, tab, played) {
        if (played || query.trim().length < 2) return@LaunchedEffect
        delay(600)
        artist = null
        show("“$query”") { if (tab == 0) OnlineMusic.youtube(ctx, query) else OnlineMusic.spotify(ctx, query) }
        artists = if (tab == 0) OnlineArtists.artists(ctx, query.trim()) else emptyList()
    }
    // Spotify needs its sign-in first: the login page itself opens here (not a note pointing at the settings)
    LaunchedEffect(Unit) { com.umutk.pulse.extras.spotify.SpotifyAuth.restore(ctx) }
    if (tab == 1 && !com.umutk.pulse.extras.spotify.SpotifyAuth.loggedIn) { com.umutk.pulse.extras.spotify.LoginPage(onBack); return }
    // inside the library (embedded) the page takes its place and look: no window background or insets of its own
    val spotiPage = MusicSettings.spotiOnline(ctx) && tab == 0 && query.isBlank() && !played && artist == null && !album
    Box(Modifier.fillMaxSize()) {
    // the blended backdrop follows the song playing now (its cover), not the first suggestion; with nothing playing, the first suggestion
    val nowPlaying by MusicPlayerEngine.get(ctx).state.collectAsState()
    val nowArt = rememberTrackArt(nowPlaying.current)
    if (spotiPage) SpotiBackdrop(art = nowArt, url = if (nowPlaying.current == null) dial.firstOrNull()?.thumb else null)
    Column(Modifier.fillMaxSize().then(if (embedded || spotiPage) Modifier else Modifier.background(T.bg)).then(if (embedded) Modifier else Modifier.statusBarsPadding().navigationBarsPadding()).padding(horizontal = if (spotiPage) 0.dp else 14.dp)) {
        // the Spotify look fills the screen edge to edge like the app itself: a greeting on top, no back bar (Back still closes it)
        val sp = if (spotiPage) Modifier.padding(horizontal = 12.dp) else Modifier
        if (spotiPage) Row(Modifier.padding(start = 12.dp, top = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            YtMusicMark(Modifier.padding(end = 8.dp).size(22.dp))
            Text(
            when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) { in 5..11 -> tr("Good morning", "Günaydın"); in 12..17 -> tr("Good afternoon", "Tünaydın"); else -> tr("Good evening", "İyi akşamlar") },
            color = androidx.compose.ui.graphics.Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold,
        ) }
        else Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable { if (played) played = false else if (album) closeAlbum() else if (artist != null) artist = null else onBack() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
            if (tab == 0) YtMusicMark(Modifier.padding(start = 4.dp).size(22.dp))
            Text(if (tab == 1) "Spotify" else "YouTube Music", color = T.text, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
        }
        // the keyboard stays down when the page opens; a tap on the search box brings it
        val keys = rememberSearchKeys()
        BasicTextField(query, { query = it }, singleLine = true, textStyle = TextStyle(color = T.text, fontSize = 16.sp), cursorBrush = SolidColor(Look.accent),
            modifier = sp.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(T.panel).then(keys.box).padding(horizontal = 16.dp, vertical = 12.dp).then(keys.field),
            decorationBox = { inner -> if (query.isEmpty()) Text(tr("Search songs", "Şarkı ara"), color = T.sub, fontSize = 16.sp); inner() })
        // a tapped song shows that it is opening (and is tried again by itself when slow); a song that could not be opened says so for a moment
        val opening by OnlineMusic.loading.collectAsState()
        val couldNot by OnlineMusic.failed.collectAsState()
        LaunchedEffect(couldNot) { if (couldNot != null) { delay(3500); OnlineMusic.failed.value = null } }
        if (opening != null || couldNot != null) Row(sp.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(T.panel).padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            if (opening != null) androidx.compose.material3.CircularProgressIndicator(Modifier.size(18.dp), color = Look.accent, strokeWidth = 2.dp)
            else PIcon("close", T.sub, 18.dp)
            Text(if (opening != null) tr("Opening ", "Açılıyor: ") + opening else tr("Couldn't open ", "Açılamadı: ") + couldNot, color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 10.dp))
        }
        // YouTube Music's tabs, as in the app: Home, Explore (moods and genres), Library (your lists and liked songs); the line under the chosen one slides
        if (tab == 0 && query.isBlank() && !album && !played && artist == null) {
            val names = listOf(tr("Home", "Ana sayfa"), tr("Explore", "Keşfet"), tr("Library", "Kitaplık"))
            Row(sp.fillMaxWidth().padding(top = 10.dp)) {
                names.forEachIndexed { i, n ->
                    val on = ytSec == i
                    val line by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0f, label = "ytTab")
                    Column(Modifier.weight(1f).clickable { ytSec = i }.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(n, color = if (on) T.text else T.sub, fontSize = 14.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                        Box(Modifier.padding(top = 4.dp).height(2.dp).fillMaxWidth(.5f * line).clip(RoundedCornerShape(1.dp)).background(Look.accent))
                    }
                }
            }
        }
        if (tab == 0 && query.isBlank() && !album && !played && artist == null && ytSec == 1) {
            // Explore: moods and genres as coloured tiles, two to a row; each opens a list of its songs
            val moods = listOf(
                Triple(tr("New releases", "Yeni çıkanlar"), "new music releases this week", 0xFF1E88E5), Triple(tr("Charts", "Listeler"), "top 50 global songs", 0xFFE53935),
                Triple(tr("Chill", "Sakin"), "chill songs", 0xFF26A69A), Triple(tr("Workout", "Spor"), "workout music", 0xFFF4511E),
                Triple(tr("Focus", "Odak"), "focus music instrumental", 0xFF5E35B1), Triple(tr("Party", "Parti"), "party hits", 0xFFD81B60),
                Triple(tr("Sleep", "Uyku"), "sleep music", 0xFF3949AB), Triple(tr("Romance", "Romantik"), "romantic songs", 0xFFC2185B),
                Triple("Pop", "pop hits", 0xFFAB47BC), Triple("Rock", "rock classics", 0xFF6D4C41), Triple("Hip-hop", "hip hop hits", 0xFFFFA000), Triple(tr("Turkish", "Türkçe"), "türkçe pop hit şarkılar", 0xFFC62828),
                Triple("Jazz", "jazz classics", 0xFF00897B), Triple(tr("Classical", "Klasik"), "classical music", 0xFF546E7A), Triple("Electronic", "electronic dance music", 0xFF00ACC1), Triple("Lo-fi", "lofi hip hop", 0xFF8D6E63),
            )
            androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f).padding(top = 8.dp)) {
                items(moods.chunked(2)) { row ->
                    Row(sp.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (n, q, col) ->
                            Box(Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(10.dp)).background(T.panel).clickable { openAlbum(n, null) { OnlineMusic.youtube(ctx, q) } }) {
                                Box(Modifier.width(6.dp).fillMaxHeight().background(androidx.compose.ui.graphics.Color(col)))
                                Text(n, color = T.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.CenterStart).padding(start = 16.dp, end = 8.dp))
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            return@Column
        }
        if (tab == 0 && query.isBlank() && !album && !played && artist == null && ytSec == 2) {
            // Library: your liked songs, what you played, then every playlist of yours as a row with its cover
            androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f).padding(top = 8.dp)) {
                @Composable fun libRow(t: String, sub: String, icon: String?, thumb: String?, on: () -> Unit) = Row(sp.fillMaxWidth().clickable { on() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)).background(T.panel), contentAlignment = Alignment.Center) {
                        if (thumb != null) coil.compose.AsyncImage(thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else if (icon != null) PIcon(icon, T.text, 24.dp)
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(t, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (sub.isNotEmpty()) Text(sub, color = T.sub, fontSize = 12.sp, maxLines = 1)
                    }
                }
                if (ytIn) item(key = "liked") { libRow(tr("Liked songs", "Beğenilen şarkılar"), "", "heart", null) { openAlbum(tr("Your liked songs", "Beğendiğin şarkılar"), null) { OnlineMusic.ytLiked(ctx) } } }
                item(key = "hist") { libRow(tr("History", "Geçmiş"), "", "history", null) { played = true; playedKind = 1; title = tr("Played online", "Çevrimiçi dinlediklerin") } }
                item(key = "foryou") { libRow(tr("For you", "Senin için"), "", "radio", null) { openAlbum(tr("For you", "Senin için"), null) { OnlineMusic.forYou(ctx) } } }
                items(ytLists, key = { "pl" + it.id }) { pl -> libRow(pl.title, tr("Playlist", "Çalma listesi"), null, pl.thumbnail) { openAlbum(pl.title, pl.thumbnail) { OnlineMusic.ytPlaylist(ctx, pl.id) } } }
            }
            return@Column
        }
        // your YouTube Music: liked, recent, popular, then your playlists as covers
        // (in the Spotify look the row is the first item of the scrolling page, so nothing slides under it; elsewhere it stays on top)
        var chipsUi: (@Composable () -> Unit)? = null
        if (tab == 0 && query.isBlank() && !album) {
            // one row of equal tiles (an icon over a short word) that always fits the width: the row used to run off the edge and look cut
            chipsUi = { Row(sp.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                @Composable fun chip(t: String, icon: String, on: () -> Unit) = Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(T.panel).clickable { on() }.padding(horizontal = 4.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    PIcon(icon, T.text, 20.dp)
                    Text(t, color = T.text, fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                }
                if (ytIn) { chip(tr("Liked", "Beğenilen"), "heart") { openAlbum(tr("Your liked songs", "Beğendiğin şarkılar"), null) { OnlineMusic.ytLiked(ctx) } }; chip(tr("Recent", "Son"), "restore") { openAlbum(tr("Played lately", "Son çalınanlar"), null) { OnlineMusic.ytHistory(ctx) } } }
                chip(tr("For you", "Senin için"), "radio") { openAlbum(tr("For you", "Senin için"), null) { OnlineMusic.forYou(ctx) } }
                // History is the page of the songs played online, searched with the box above
                // (the online songs only: what was played from the phone is not in this history)
                chip(tr("History", "Geçmiş"), "history") { played = true; playedKind = 1; title = tr("Played online", "Çevrimiçi dinlediklerin") }
                chip(tr("Popular", "Popüler"), "flash") { openAlbum(tr("Popular now", "Şu an popüler"), null) { OnlineMusic.youtube(ctx, "top hits this week") } }
            } }
            if (!spotiPage) chipsUi?.invoke()
            if (!ytIn) Text(tr("Sign in to YouTube in YTXTube to see your own songs here.", "Kendi şarkıların burada görünsün diye YTXTube'da YouTube'a giriş yap."), color = T.sub, fontSize = 12.sp, modifier = sp.padding(top = 6.dp))
            // in the Spotify look your playlists are the last shelf of the page (they stood still on top)
            if (ytLists.isNotEmpty() && !MusicSettings.spotiOnline(ctx)) androidx.compose.foundation.lazy.LazyRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ytLists) { pl ->
                    // a speed dial: the square cover alone, no title under it
                    Box(Modifier.size(104.dp).clip(RoundedCornerShape(14.dp)).background(T.panel).clickable { openAlbum(pl.title, pl.thumbnail) { OnlineMusic.ytPlaylist(ctx, pl.id) } }) {
                        coil.compose.AsyncImage(pl.thumbnail, pl.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                }
            }
        }
        if (tab == 1 && spLists.isNotEmpty() && query.isBlank()) androidx.compose.foundation.lazy.LazyRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(spLists) { pl ->
                Column(Modifier.width(96.dp).clickable { show(pl.name) { com.umutk.pulse.extras.spotify.SpotifyApi(ctx).playlistTracks(pl.id).map { OnlineMusic.Hit(it.title, it.artist, it.image, "sp", null) } } }) {
                    coil.compose.AsyncImage(pl.image, null, Modifier.size(96.dp).clip(RoundedCornerShape(12.dp)).background(T.panel), contentScale = ContentScale.Crop)
                    Text(pl.name, color = T.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (tab == 1 && spLists.isEmpty() && list.isEmpty() && !busy) Text(com.umutk.pulse.extras.spotify.SpotifyApi.lastError.ifEmpty { tr("Nothing came back from Spotify. Open the log-in screen (the power icon in Spotify) and use Test the connection.", "Spotify’dan bir şey gelmedi. Giriş ekranını aç (Spotify’daki güç simgesi) ve Bağlantıyı dene’yi kullan.") }, color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
        val ar = artist
        if (tab == 0 && ar != null && !album) {
            // the artist's page: their picture and name, Play artist (every song of theirs), and their albums
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                coil.compose.AsyncImage(ar.thumb, null, Modifier.size(64.dp).clip(RoundedCornerShape(32.dp)).background(T.panel), contentScale = ContentScale.Crop)
                Text(ar.name, color = T.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 12.dp))
                // every song of the artist listed below: into a playlist, or downloaded
                Box(Modifier.size(40.dp).clickable(enabled = list.isNotEmpty() && !busy) { pickFor = list }, contentAlignment = Alignment.Center) { PIcon("add", T.text, 22.dp) }
                Box(Modifier.size(40.dp).clickable(enabled = list.isNotEmpty() && !busy) { downloadHits(ctx, list) }, contentAlignment = Alignment.Center) { PIcon("download", T.text, 22.dp) }
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).background(Look.accent).clickable {
                    scope.launch { busy = true; title = ar.name; val all = OnlineArtists.artistSongs(ctx, ar.name); list = all; busy = false; if (all.isNotEmpty()) OnlineMusic.start(ctx, all, 0, max = 200) }
                }, contentAlignment = Alignment.Center) { PIcon("play", androidx.compose.ui.graphics.Color.White, 22.dp) }
            }
            // artists like this one, mixed (YouTube Music's radio of this artist, one artist after another)
            Row(Modifier.padding(top = 10.dp).clip(RoundedCornerShape(18.dp)).background(T.panel).clickable {
                openAlbum(tr("Like ", "Benzer: ") + ar.name, ar.thumb) { OnlineMusic.similarMix(ctx, ar.name) }
            }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("shuffle", T.text, 18.dp)
                Text(tr("Similar artists mix", "Benzer sanatçılar karışık"), color = T.text, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
            }
        } else if (tab == 0 && artists.isNotEmpty() && query.isNotBlank() && !album) {
            // the artists that fit the search, as round pictures: a tap opens the artist
            androidx.compose.foundation.lazy.LazyRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(artists) { a0 ->
                    Column(Modifier.width(84.dp).clickable { artist = a0; show(a0.name) { OnlineArtists.artistSongs(ctx, a0.name) } }, horizontalAlignment = Alignment.CenterHorizontally) {
                        coil.compose.AsyncImage(a0.thumb, a0.name, Modifier.size(72.dp).clip(RoundedCornerShape(36.dp)).background(T.panel), contentScale = ContentScale.Crop)
                        Text(a0.name, color = T.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
        }
        val homeNow = tab == 0 && query.isBlank() && !played && artist == null && !album
        if (!homeNow && !album) Text(if (busy) tr("Loading…", "Yükleniyor…") else title, color = T.sub, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
        // filtered as you type, at once; the online search then brings the rest
        // the results of this very search stay whole; an older list (the home, a mix) is only filtered, never shown whole under a search it has nothing to do with
        val shown = remember(list, query, title) { val q = query.trim(); if (q.isEmpty() || title == "“$q”" || title == "“$query”") list else list.filter { it.title.contains(q, true) || it.artist.contains(q, true) } }
        // a new page (a list opened, back to the home, history) comes in with a short fade and rise instead of jumping in
        val pageIn = remember { androidx.compose.animation.core.Animatable(1f) }
        LaunchedEffect(album, played, artist, ytSec) { pageIn.snapTo(0f); pageIn.animateTo(1f, androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
        val pageMod = Modifier.graphicsLayer { alpha = pageIn.value; translationY = (1f - pageIn.value) * 24.dp.toPx() }
        if (played) Box(Modifier.weight(1f).then(pageMod)) { PlayedList(query, playedKind, onlyOnline = tab == 0) { playedKind = it } } else LazyColumn(Modifier.weight(1f).then(pageMod)) {
            // the artist's albums, then singles and EPs: shelves that scroll with the songs under them
            if (tab == 0 && artist != null && !album) shelves.forEachIndexed { si, sh -> item(key = "shelf$si") {
                Column {
                Text(sh.title, color = T.sub, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(sh.albums, key = { it.url }) { al ->
                        Column(Modifier.width(110.dp).clickable { openAlbum(al.title, al.thumb) { OnlineArtists.albumSongs(ctx, al) } }) {
                            coil.compose.AsyncImage(al.thumb, al.title, Modifier.size(110.dp).clip(RoundedCornerShape(14.dp)).background(T.panel), contentScale = ContentScale.Crop)
                            Text(al.title, color = T.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                            if (al.sub.isNotBlank()) Text(al.sub, color = T.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                }
            } }
            if (album) item(key = "albumHead") {
                // the opened mix or list: its cover, its name, how many songs, and play / shuffle
                Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    coil.compose.AsyncImage(albumCover ?: list.firstOrNull()?.thumb, null, Modifier.size(180.dp).clip(RoundedCornerShape(16.dp)).background(T.panel), contentScale = ContentScale.Crop)
                    Text(title, color = T.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 12.dp))
                    Text(if (busy) tr("Loading…", "Yükleniyor…") else tr("${list.size} songs", "${list.size} şarkı"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
                    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        // the whole list: into a playlist, shuffled, played, downloaded (a playlist of your own can be deleted instead of added to)
                        val ol = openList
                        if (ol != null) Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).background(T.panel).clickable { OnlinePlaylists.delete(ctx, ol); myLists = OnlinePlaylists.names(ctx); closeAlbum() }, contentAlignment = Alignment.Center) { PIcon("delete", T.text, 22.dp) }
                        else Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).background(T.panel).clickable { if (list.isNotEmpty()) pickFor = list }, contentAlignment = Alignment.Center) { PIcon("add", T.text, 22.dp) }
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).background(T.panel).clickable { if (list.isNotEmpty()) { val sh = list.shuffled(); OnlineMusic.start(ctx, sh, 0) } }, contentAlignment = Alignment.Center) { PIcon("shuffle", T.text, 22.dp) }
                        Box(Modifier.size(56.dp).clip(RoundedCornerShape(28.dp)).background(Look.accent).clickable { if (list.isNotEmpty()) OnlineMusic.start(ctx, list, 0) }, contentAlignment = Alignment.Center) { PIcon("play", androidx.compose.ui.graphics.Color.White, 26.dp) }
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).background(T.panel).clickable { if (list.isNotEmpty()) downloadHits(ctx, list) }, contentAlignment = Alignment.Center) { PIcon("download", T.text, 22.dp) }
                    }
                }
            }
            if (homeNow) {
                @Composable fun head(t: String, top: Int = 14) = Text(t, color = T.sub, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = top.dp, bottom = 6.dp))
                val spoti = MusicSettings.spotiOnline(ctx)
                if (spoti) {
                    chipsUi?.let { cu -> item(key = "chips") { cu() } }
                    // the Spotify look: quick tiles of the first songs, then shelves of covers
                    if (dial.isNotEmpty()) item(key = "sdial") {
                        Spacer(Modifier.height(14.dp))
                        SpotiQuickGrid(dial.take(8).mapIndexed { i, h -> SpotiItem("d$i", com.umutk.pulse.extras.music.shownTitle(h.title), h.artist, { com.umutk.pulse.extras.music.OnlineMusic.start(ctx, dial, i) }) { m -> coil.compose.AsyncImage(h.thumb, null, m.background(androidx.compose.ui.graphics.Color(0xFF333333)), contentScale = ContentScale.Crop) } })
                    }
                    // "Made for you": daily mixes cut from the suggested songs, each with the first song's cover and its mix name on it
                    val mixSrc = (dial.drop(8) + list).distinctBy { it.title + it.artist }
                    if (mixSrc.size >= 6) item(key = "smix") {
                        val mixes = mixSrc.chunked(12).filter { it.size >= 4 }.take(4)
                        SpotiShelfBlock(SpotiShelfData(tr("Made for you", "Senin için"), mixes.mapIndexed { i, l ->
                            SpotiItem("m$i", tr("Daily Mix ${i + 1}", "Günlük Mix ${i + 1}"), l.map { it.artist }.filter { it.isNotBlank() }.distinct().take(3).joinToString(", "),
                                // a mix opens as a list of its own, like a playlist
                                { val n = tr("Daily Mix ${i + 1}", "Günlük Mix ${i + 1}"); openAlbum(n, l.first().thumb) { l } }) { m ->
                                Box(m.background(androidx.compose.ui.graphics.Color(0xFF333333))) {
                                    coil.compose.AsyncImage(l.first().thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color(0xCC000000)))))
                                    Text(tr("Daily Mix 0${i + 1}", "Günlük Mix 0${i + 1}"), color = androidx.compose.ui.graphics.Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomStart).padding(8.dp))
                                }
                            }
                        }))
                    }
                    if (lists.isNotEmpty()) item(key = "slists") {
                        SpotiShelfBlock(SpotiShelfData(tr("Suggestions", "Öneriler"), lists.mapIndexed { i, al -> SpotiItem("l$i", al.title, al.artist, { openAlbum(al.title, al.thumb) { OnlineArtists.albumSongs(ctx, al) } }) { m -> coil.compose.AsyncImage(al.thumb, null, m.background(androidx.compose.ui.graphics.Color(0xFF333333)), contentScale = ContentScale.Crop) } }))
                    }
                    if (mixSeeds.isNotEmpty()) item(key = "ssim") {
                        SpotiShelfBlock(SpotiShelfData(tr("Similar artists mixes", "Benzer sanatçı karışıkları"), mixSeeds.mapIndexed { i, h -> SpotiItem("m$i", tr("Like ", "Benzer: ") + h.artist, tr("Artists like this, mixed", "Benzer sanatçılar karışık"), { openAlbum(tr("Like ", "Benzer: ") + h.artist, h.thumb) { OnlineMusic.similarMix(ctx, h.artist, h.ytId) } }) { m -> coil.compose.AsyncImage(h.thumb, null, m.background(androidx.compose.ui.graphics.Color(0xFF333333)), contentScale = ContentScale.Crop) } }))
                    }
                    if (myLists.isNotEmpty()) item(key = "smine") {
                        SpotiShelfBlock(SpotiShelfData(tr("Your playlists", "Çalma listelerin"), myLists.mapIndexed { i, n ->
                            val first = remember(n, myLists) { OnlinePlaylists.load(ctx, n) }
                            SpotiItem("o$i", n, tr("${first.size} songs", "${first.size} şarkı"), { openAlbum(n, first.firstOrNull()?.thumb) { OnlinePlaylists.load(ctx, n) }; openList = n }) { m -> coil.compose.AsyncImage(first.firstOrNull()?.thumb, null, m.background(androidx.compose.ui.graphics.Color(0xFF333333)), contentScale = ContentScale.Crop) }
                        }))
                    }
                    if (recent.isNotEmpty()) item(key = "srecent") {
                        SpotiShelfBlock(SpotiShelfData(tr("Jump back in", "Kaldığın yerden"), recent.mapIndexed { i, h -> SpotiItem("r$i", com.umutk.pulse.extras.music.shownTitle(h.title), h.artist, { com.umutk.pulse.extras.music.OnlineMusic.start(ctx, recent, i) }) { m -> coil.compose.AsyncImage(h.thumb, null, m.background(androidx.compose.ui.graphics.Color(0xFF333333)), contentScale = ContentScale.Crop) } }))
                    }
                    if (ytLists.isNotEmpty()) item(key = "sytlists") {
                        SpotiShelfBlock(SpotiShelfData(tr("Your YouTube playlists", "YouTube çalma listelerin"), ytLists.mapIndexed { i, pl -> SpotiItem("y$i", pl.title, "", { openAlbum(pl.title, pl.thumbnail) { OnlineMusic.ytPlaylist(ctx, pl.id) } }) { m -> coil.compose.AsyncImage(pl.thumbnail, null, m.background(androidx.compose.ui.graphics.Color(0xFF333333)), contentScale = ContentScale.Crop) } }))
                    }
                }
                // the speed dial: nine suggested songs, three by three
                if (!spoti && dial.isNotEmpty()) item(key = "dial") {
                    Column {
                        head(tr("Speed dial", "Hızlı erişim"), 6)
                        dial.chunked(3).forEachIndexed { r, row ->
                            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEachIndexed { c, h ->
                                    val at = r * 3 + c
                                    Column(Modifier.weight(1f).clickable { com.umutk.pulse.extras.music.OnlineMusic.start(ctx, dial, at) }) {
                                        coil.compose.AsyncImage(h.thumb, h.title, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(T.panel), contentScale = ContentScale.Crop)
                                        Text(com.umutk.pulse.extras.music.shownTitle(h.title), color = T.text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                                    }
                                }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                // suggestions: playlists (albums of the artists you play most); a tap opens the list
                if (!spoti && lists.isNotEmpty()) item(key = "lists") {
                    Column {
                        head(tr("Suggestions", "Öneriler"))
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(lists.size) { i ->
                                val al = lists[i]
                                Column(Modifier.width(120.dp).clickable { openAlbum(al.title, al.thumb) { OnlineArtists.albumSongs(ctx, al) } }) {
                                    coil.compose.AsyncImage(al.thumb, al.title, Modifier.size(120.dp).clip(RoundedCornerShape(16.dp)).background(T.panel), contentScale = ContentScale.Crop)
                                    Text(al.title, color = T.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                                    Text(al.artist, color = T.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                // a mix of artists like each one you play most (the artists come from YouTube Music's radio, nothing fixed)
                if (!spoti && mixSeeds.isNotEmpty()) item(key = "sim") {
                    Column {
                        head(tr("Similar artists mixes", "Benzer sanatçı karışıkları"))
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(mixSeeds.size) { i ->
                                val h = mixSeeds[i]
                                Column(Modifier.width(120.dp).clickable { openAlbum(tr("Like ", "Benzer: ") + h.artist, h.thumb) { OnlineMusic.similarMix(ctx, h.artist, h.ytId) } }) {
                                    coil.compose.AsyncImage(h.thumb, h.artist, Modifier.size(120.dp).clip(RoundedCornerShape(16.dp)).background(T.panel), contentScale = ContentScale.Crop)
                                    Text(tr("Like ", "Benzer: ") + h.artist, color = T.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                                    Text(tr("Artists like this, mixed", "Benzer sanatçılar karışık"), color = T.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                // your own online playlists
                if (!spoti && myLists.isNotEmpty()) item(key = "mine") {
                    Column {
                        head(tr("Your playlists", "Çalma listelerin"))
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(myLists.size) { i ->
                                val n = myLists[i]
                                val songs = remember(n, myLists) { OnlinePlaylists.load(ctx, n) }
                                Column(Modifier.width(120.dp).clickable { openAlbum(n, songs.firstOrNull()?.thumb) { OnlinePlaylists.load(ctx, n) }; openList = n }) {
                                    coil.compose.AsyncImage(songs.firstOrNull()?.thumb, n, Modifier.size(120.dp).clip(RoundedCornerShape(16.dp)).background(T.panel), contentScale = ContentScale.Crop)
                                    Text(n, color = T.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                                    Text(tr("${songs.size} songs", "${songs.size} şarkı"), color = T.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                // what was played lately: under the suggestions
                if (!spoti && recent.isNotEmpty()) item(key = "recent") {
                    Column {
                        head(tr("History", "Geçmiş"))
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(recent.size) { i ->
                                val h = recent[i]
                                Column(Modifier.width(88.dp).clickable { com.umutk.pulse.extras.music.OnlineMusic.start(ctx, recent, i) }) {
                                    coil.compose.AsyncImage(h.thumb, h.title, Modifier.size(88.dp).clip(RoundedCornerShape(14.dp)).background(T.panel), contentScale = ContentScale.Crop)
                                    Text(com.umutk.pulse.extras.music.shownTitle(h.title), color = T.text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                                }
                            }
                        }
                    }
                }
                // the rest of the suggested songs, at the end
                if (shown.isNotEmpty()) item(key = "restHead") { head(if (busy) tr("Loading…", "Yükleniyor…") else title) }
            }
            // the results of a search: shuffle (left) and play all (right) across from each other; a single song tapped goes on with songs of its own kind (a setting)
            val searching = query.isNotBlank() && !album && !played
            if (searching && shown.size > 1) item(key = "searchPlay") {
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).background(T.panel).clickable { OnlineMusic.start(ctx, shown.shuffled(), 0) }, contentAlignment = Alignment.Center) { PIcon("shuffle", T.text, 22.dp) }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).background(Look.accent).clickable { OnlineMusic.start(ctx, shown, 0) }, contentAlignment = Alignment.Center) { PIcon("play", androidx.compose.ui.graphics.Color.White, 24.dp) }
                }
            }
            // songs picked with a long press: how many, into a playlist, downloaded, or let go
            if (picked.isNotEmpty()) item(key = "pickBar") {
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(16.dp)).background(T.panel).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clickable { picked = emptySet() }, contentAlignment = Alignment.Center) { PIcon("close", T.text, 20.dp) }
                    Text("${picked.size}", color = T.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 4.dp))
                    Box(Modifier.size(40.dp).clickable { picked = if (picked.size == shown.size) emptySet() else shown.indices.toSet() }, contentAlignment = Alignment.Center) { PIcon("check", T.text, 20.dp) }
                    // play the picked songs as one queue (and keep going with more of their kind)
                    Box(Modifier.size(40.dp).clickable { val sel = picked.sorted().mapNotNull { shown.getOrNull(it) }; if (sel.isNotEmpty()) OnlineMusic.start(ctx, sel, 0, max = 30, similar = true); picked = emptySet() }, contentAlignment = Alignment.Center) { PIcon("play", T.text, 22.dp) }
                    // after the playing song, or at the end of the queue (the song that plays goes on)
                    Box(Modifier.size(40.dp).clickable { val sel = picked.sorted().mapNotNull { shown.getOrNull(it) }; OnlineMusic.enqueue(ctx, sel, next = true) { n -> android.widget.Toast.makeText(ctx.applicationContext, tr("$n play next", "$n şarkı sıradaki"), android.widget.Toast.LENGTH_SHORT).show() }; picked = emptySet() }, contentAlignment = Alignment.Center) { PIcon("forward", T.text, 22.dp) }
                    Box(Modifier.size(40.dp).clickable { val sel = picked.sorted().mapNotNull { shown.getOrNull(it) }; OnlineMusic.enqueue(ctx, sel, next = false) { n -> android.widget.Toast.makeText(ctx.applicationContext, tr("$n added to queue", "$n şarkı sıraya eklendi"), android.widget.Toast.LENGTH_SHORT).show() }; picked = emptySet() }, contentAlignment = Alignment.Center) { PIcon("music", T.text, 22.dp) }
                    Box(Modifier.size(40.dp).clickable { pickFor = picked.sorted().mapNotNull { shown.getOrNull(it) } }, contentAlignment = Alignment.Center) { PIcon("add", T.text, 22.dp) }
                    Box(Modifier.size(40.dp).clickable { downloadHits(ctx, picked.sorted().mapNotNull { shown.getOrNull(it) }); picked = emptySet() }, contentAlignment = Alignment.Center) { PIcon("download", T.text, 22.dp) }
                }
            }
            items(shown.size) { i ->
                val h = shown[i]
                val on = i in picked
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (on) Look.accent.copy(alpha = .18f) else androidx.compose.ui.graphics.Color.Transparent)
                    .combinedClickable(
                        onLongClick = { picked = if (on) picked - i else picked + i },
                    ) { if (picked.isNotEmpty()) picked = if (on) picked - i else picked + i else com.umutk.pulse.extras.music.OnlineMusic.start(ctx, shown, i, similar = searching) }
                    .padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp)) {
                        coil.compose.AsyncImage(h.thumb, null, Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(T.panel), contentScale = ContentScale.Crop)
                        if (on) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(Look.accent.copy(alpha = .7f)), contentAlignment = Alignment.Center) { PIcon("check", androidx.compose.ui.graphics.Color.White, 22.dp) }
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(com.umutk.pulse.extras.music.shownTitle(h.title), color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(h.artist, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    // a song of your own playlist leaves it here; any other song goes into a playlist
                    val ol = openList
                    if (ol != null && album) Box(Modifier.size(40.dp).clickable { OnlinePlaylists.remove(ctx, ol, h); list = OnlinePlaylists.load(ctx, ol); myLists = OnlinePlaylists.names(ctx) }, contentAlignment = Alignment.Center) { PIcon("delete", T.sub, 20.dp) }
                    else if (h.ytId != null) Box(Modifier.size(40.dp).clickable { pickFor = listOf(h) }, contentAlignment = Alignment.Center) { PIcon("add", T.sub, 22.dp) }
                    else PIcon("play", T.sub, 22.dp)
                }
            }
        }
    }
    }
}


/** Everything played in the music player, newest first (the listening log): a filter for online songs or songs of the phone, and the search box above filters it as you type. */
@Composable
private fun PlayedList(query: String, kind: Int, onlyOnline: Boolean = false, onKind: (Int) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val all = remember { ListenLog.all(ctx) }
    val thumbs = remember { OnlineHistory.all(ctx).associate { it.id to it.thumb } }
    val q = query.trim()
    val shown = remember(all, q, kind) { all.filter { e -> (kind == 0 || (kind == 1) == e.online) && (q.isEmpty() || e.title.contains(q, true) || e.artist.contains(q, true)) } }
    val fmt = remember { java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT) }
    Column(Modifier.fillMaxSize()) {
        if (!onlyOnline) Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to tr("All", "Hepsi"), 1 to tr("Online", "Çevrimiçi"), 2 to tr("On the phone", "Telefonda")).forEach { (k, n) ->
                Text(n, color = if (kind == k) T.bg else T.text, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (kind == k) Look.accent else T.panel).clickable { onKind(k) }.padding(horizontal = 14.dp, vertical = 7.dp))
            }
        }
        if (shown.isEmpty()) Text(tr("Nothing here yet: what you play is saved by itself", "Henüz yok: çaldıkların kendiliğinden kaydedilir"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(shown.size) { i ->
                val e = shown[i]
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                    if (e.online) {
                        val hits = shown.filter { it.online }.map { OnlineMusic.Hit(it.title, it.artist, thumbs[it.key], "yt", it.key) }
                        val at = hits.indexOfFirst { it.ytId == e.key }.coerceAtLeast(0)
                        OnlineMusic.start(ctx, hits, at)
                    } else {
                        val local = shown.filter { !it.online }
                        MusicPlayerEngine.get(ctx).playQueue(local.map { Track(path = it.key, title = it.title, artist = it.artist) }, local.indexOfFirst { it.key == e.key }.coerceAtLeast(0))
                    }
                }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (e.online) coil.compose.AsyncImage(thumbs[e.key], null, Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(T.panel), contentScale = ContentScale.Crop)
                    else Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(T.panel), contentAlignment = Alignment.Center) { PIcon("play", T.sub, 22.dp) }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(e.title, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOf(e.artist, fmt.format(java.util.Date(e.at))).filter { it.isNotBlank() }.joinToString(" · "), color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}


/** The online home of the last visit, kept while the app runs: it shows at once the next time and is refreshed behind it. */
internal object OnlineHomeCache {
    var dial: List<OnlineMusic.Hit> = emptyList()
    var list: List<OnlineMusic.Hit> = emptyList()
    var title = ""
    var yt: List<com.umutk.pulse.extras.ytx.PlaylistRef> = emptyList()
    var ytIn = false
}


/** The small YouTube Music mark before the page's name: a red disc with a white ring and a play triangle. */
@Composable
internal fun YtMusicMark(modifier: Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val r = size.minDimension / 2f
        drawCircle(androidx.compose.ui.graphics.Color(0xFFFF0033), r, center)
        drawCircle(androidx.compose.ui.graphics.Color.White, r * 0.56f, center, style = androidx.compose.ui.graphics.drawscope.Stroke(r * 0.09f))
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(center.x - r * 0.18f, center.y - r * 0.28f); lineTo(center.x + r * 0.30f, center.y); lineTo(center.x - r * 0.18f, center.y + r * 0.28f); close()
        }
        drawPath(p, androidx.compose.ui.graphics.Color.White)
    }
}
