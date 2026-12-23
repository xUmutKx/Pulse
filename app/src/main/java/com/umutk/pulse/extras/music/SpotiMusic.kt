package com.umutk.pulse.extras.music

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.extras.music.poweramp.displayName
import com.umutk.pulse.tr
import kotlinx.coroutines.launch

/** A track's cover as a Spotify-look square. */
@Composable
private fun TrackSquare(t: Track, m: Modifier) {
    val art = rememberTrackArt(t)
    Box(m.background(Color(0xFF333333)), contentAlignment = Alignment.Center) {
        if (art != null) Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text("♪", color = Color(0xFFA7A7A7), fontSize = 28.sp)
    }
}

/** A Spotify list's square: green, with its first letter. */
@Composable
private fun SpTile(mark: String, m: Modifier) {
    Box(m.background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF450AF5), SpotiGreen))), contentAlignment = Alignment.Center) {
        Text(mark, color = Color.White, fontSize = 30.sp)
    }
}

/**
 * The music app's library in the Spotify look (a setting of the music app: Settings > Look). Chips pick what the home shows;
 * the tiles are the most recent songs, the shelves are albums, artists and the rest of the songs.
 */
@Composable
fun SpotiMusicHome(tracks: List<Track>, onPlayTracks: (List<Track>, Int) -> Unit, modifier: Modifier = Modifier, current: Track? = null, header: @Composable () -> Unit = {}) {
    var chip by rememberSaveable { mutableIntStateOf(0) }
    val labels = listOf(tr("All", "Tümü"), tr("Songs", "Şarkılar"), tr("Albums", "Albümler"), tr("Artists", "Sanatçılar"), "Spotify")
    // the Spotify account (once signed in) is part of this same library: its playlists and Liked Songs are a shelf here, played from the songs on the phone
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val ver = ArtCanvas.version.intValue
    val signed = remember(ver) { ArtCanvas.spDc(ctx).isNotEmpty() }
    var spLists by remember { androidx.compose.runtime.mutableStateOf<List<Triple<String, String, Int>>>(emptyList()) }
    var spNote by remember { androidx.compose.runtime.mutableStateOf("") }
    androidx.compose.runtime.LaunchedEffect(signed) {
        if (signed) spLists = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { ArtCanvas.spotifyPlaylists(ctx.applicationContext) }.getOrNull().orEmpty() }
    }
    fun playSpotify(id: String) {
        spNote = tr("Loading from Spotify…", "Spotify'dan yükleniyor…")
        scope.launch {
            val songs = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { ArtCanvas.spotifyPlaylistTracks(ctx.applicationContext, id) }.getOrNull().orEmpty() }
            val found = ArtCanvas.matchLocal(songs, tracks)
            when {
                songs.isEmpty() -> spNote = tr("Spotify sent nothing. Sign in again in Settings.", "Spotify bir şey göndermedi. Ayarlar'dan yeniden giriş yap.")
                // most of the list is on the phone: play those; else the whole list plays online (found on YouTube Music), as Spotify would
                found.size * 2 >= songs.size -> { spNote = ""; onPlayTracks(found, 0) }
                else -> {
                    spNote = tr("Playing online", "Çevrimiçi çalınıyor")
                    OnlineMusic.start(ctx, songs.map { (t, a) -> OnlineMusic.Hit(t, a, null, "sp", null) }, 0, 30)
                }
            }
        }
    }
    val spotify = remember(spLists) {
        listOf(SpotiItem("sp:liked", tr("Liked Songs", "Beğenilen şarkılar"), "Spotify", { playSpotify("liked") }) { m -> SpTile("♥", m) }) +
            spLists.map { (id, name, n) -> SpotiItem("sp:$id", name, tr("$n songs", "$n şarkı"), { playSpotify(id) }) { m -> SpTile(name.take(1).uppercase(), m) } }
    }
    val recent = remember(tracks) { tracks.sortedByDescending { it.dateAdded }.take(40) }
    fun song(t: Track) = SpotiItem(t.path, t.displayName(), t.shownArtist(), { onPlayTracks(tracks, tracks.indexOf(t).coerceAtLeast(0)) }) { m -> TrackSquare(t, m) }
    val albums = remember(tracks) {
        tracks.filter { !it.album.isNullOrBlank() }.groupBy { AlbumIndex.label(it) ?: it.album!! }.entries.sortedByDescending { e -> e.value.maxOf { it.dateAdded } }.take(30).map { (name, l) ->
            SpotiItem("al:$name", name, l.first().shownArtist(), { onPlayTracks(l, 0) }) { m -> TrackSquare(l.first(), m) }
        }
    }
    val artists = remember(tracks) {
        tracks.groupBy { it.shownArtist() }.entries.sortedByDescending { it.value.size }.take(30).map { (name, l) ->
            SpotiItem("ar:$name", name, tr("${l.size} songs", "${l.size} şarkı"), { onPlayTracks(l, 0) }) { m -> TrackSquare(l.first(), m) }
        }
    }
    val quick = remember(recent, chip) { if (chip == 0 || chip == 1) recent.take(8).map { song(it) } else emptyList() }
    val shelves = buildList {
        if ((chip == 0 || chip == 4) && signed) add(SpotiShelfData(tr("Your Spotify", "Spotify'ın"), spotify))
        if (chip == 0 || chip == 2) if (albums.isNotEmpty()) add(SpotiShelfData(tr("Albums", "Albümler"), albums))
        if (chip == 0 || chip == 3) if (artists.isNotEmpty()) add(SpotiShelfData(tr("Artists", "Sanatçılar"), artists))
        if (chip == 0 || chip == 1) add(SpotiShelfData(tr("Recently added", "Son eklenenler"), recent.drop(8).take(24).map { song(it) }.ifEmpty { recent.take(24).map { song(it) } }))
    }
    val backArt = rememberTrackArt(current ?: tracks.firstOrNull())
    SpotiHome(labels, chip, { chip = it }, quick, shelves, modifier, blendArt = backArt, header = {
        // not signed in yet: the sign-in sits here, in the library (no separate page)
        if (chip == 4 && !signed) Box(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) { com.umutk.pulse.extras.music.looks.SpotifyShelf(tracks) { l -> if (l.isNotEmpty()) onPlayTracks(l, 0) } }
        if (spNote.isNotEmpty() && chip in setOf(0, 4)) Text(spNote, color = Color(0xFFB3B3B3), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
    })
}
