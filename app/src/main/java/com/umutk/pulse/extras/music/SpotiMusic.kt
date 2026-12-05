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

/** A track's cover as a Spotify-look square. */
@Composable
private fun TrackSquare(t: Track, m: Modifier) {
    val art = rememberTrackArt(t)
    Box(m.background(Color(0xFF333333)), contentAlignment = Alignment.Center) {
        if (art != null) Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text("♪", color = Color(0xFFA7A7A7), fontSize = 28.sp)
    }
}

/**
 * The music app's library in the Spotify look (a setting of the music app: Settings > Look). Chips pick what the home shows;
 * the tiles are the most recent songs, the shelves are albums, artists and the rest of the songs.
 */
@Composable
fun SpotiMusicHome(tracks: List<Track>, onPlayTracks: (List<Track>, Int) -> Unit, modifier: Modifier = Modifier, current: Track? = null) {
    var chip by rememberSaveable { mutableIntStateOf(0) }
    val labels = listOf(tr("All", "Tümü"), tr("Songs", "Şarkılar"), tr("Albums", "Albümler"), tr("Artists", "Sanatçılar"))
    val recent = remember(tracks) { tracks.sortedByDescending { it.dateAdded }.take(40) }
    fun song(t: Track) = SpotiItem(t.path, t.displayName(), t.shownArtist(), { onPlayTracks(tracks, tracks.indexOf(t).coerceAtLeast(0)) }) { m -> TrackSquare(t, m) }
    val albums = remember(tracks) {
        tracks.filter { !it.album.isNullOrBlank() }.groupBy { it.album!! }.entries.sortedByDescending { e -> e.value.maxOf { it.dateAdded } }.take(30).map { (name, l) ->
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
        if (chip == 0 || chip == 2) if (albums.isNotEmpty()) add(SpotiShelfData(tr("Albums", "Albümler"), albums))
        if (chip == 0 || chip == 3) if (artists.isNotEmpty()) add(SpotiShelfData(tr("Artists", "Sanatçılar"), artists))
        if (chip == 0 || chip == 1) add(SpotiShelfData(tr("Recently added", "Son eklenenler"), recent.drop(8).take(24).map { song(it) }.ifEmpty { recent.take(24).map { song(it) } }))
    }
    val backArt = rememberTrackArt(current ?: tracks.firstOrNull())
    SpotiHome(labels, chip, { chip = it }, quick, shelves, modifier, blendArt = backArt)
}
