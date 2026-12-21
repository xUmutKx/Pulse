package com.umutk.pulse.extras.music

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.launch
import kotlin.math.abs

/** One album of the library: its songs in track order (the order they were found) and the song whose cover stands for it. */
private class ShelfAlbum(val key: String, val title: String, val artist: String, val tracks: List<Track>)

private fun shelfAlbums(library: List<Track>): List<ShelfAlbum> =
    library.filter { !it.album.isNullOrBlank() }
        .groupBy { if (it.albumId >= 0) "id:" + it.albumId else (it.album.orEmpty().lowercase() + "|" + it.artist.orEmpty().lowercase()) }
        .map { (k, ts) -> ShelfAlbum(k, ts.first().album.orEmpty(), ts.mapNotNull { it.artist }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key.orEmpty(), ts) }
        .sortedBy { it.title.lowercase() }

/**
 * The album shelf: the library's albums as covers standing in a row on a dark stage, the one in front facing out and the others turned
 * towards it, each over its reflection on the floor. Flick to go along the shelf; a tap on the front cover plays the album, on another brings it forward.
 */
@Composable
fun AlbumShelf(engine: MusicPlayerEngine, library: List<Track>, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val albums = remember(library) { shelfAlbums(library) }
    val pager = rememberPagerState { albums.size.coerceAtLeast(1) }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF07080C), Color(0xFF14161E), Color(0xFF020203))))) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClose), contentAlignment = Alignment.Center) { PIcon("back", Color.White, 22.dp) }
                Text(tr("Albums", "Albümler"), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 6.dp))
                if (albums.isNotEmpty()) Text("${pager.currentPage + 1} / ${albums.size}", color = Color.White.copy(alpha = .55f), fontSize = 13.sp, modifier = Modifier.padding(end = 12.dp))
            }
            if (albums.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { PIcon("music", Color.White.copy(alpha = .4f), 64.dp) }
                return@Column
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val side = minOf(maxWidth * .62f, maxHeight * .48f)
                HorizontalPager(pager, Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = (maxWidth - side) / 2), beyondViewportPageCount = 3) { i ->
                    val a = albums[i]
                    val off = (pager.currentPage - i) + pager.currentPageOffsetFraction
                    val cover = rememberTrackArt(a.tracks.first())
                    Column(Modifier.fillMaxSize().graphicsLayer {
                        val o = off.coerceIn(-3f, 3f)
                        rotationY = (o * 52f).coerceIn(-62f, 62f)
                        cameraDistance = 14f * density
                        val s = 1f - (abs(o) * .16f).coerceAtMost(.34f)
                        scaleX = s; scaleY = s
                        alpha = 1f - (abs(o) * .22f).coerceAtMost(.6f)
                    }.clickable {
                        if (i == pager.currentPage) engine.playQueue(a.tracks, 0) else scope.launch { pager.animateScrollToPage(i) }
                    }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        ShelfCover(cover, a.title, Modifier.size(side).clip(RoundedCornerShape(6.dp)))
                        // the reflection on the shiny floor: the cover upside down, fading out
                        Box(Modifier.size(side, side * .42f).graphicsLayer { scaleY = -1f; alpha = .28f }.clip(RoundedCornerShape(6.dp))) {
                            ShelfCover(cover, a.title, Modifier.size(side))
                            Box(Modifier.matchParentSizeCompat().background(Brush.verticalGradient(listOf(Color(0xFF020203), Color.Transparent))))
                        }
                    }
                }
            }
            val a = albums.getOrNull(pager.currentPage)
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(a?.title.orEmpty(), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                Text(a?.artist.orEmpty(), color = Color.White.copy(alpha = .65f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(Color.White).clickable { a?.let { engine.playQueue(it.tracks, 0) } }, contentAlignment = Alignment.Center) { PIcon("play", Color.Black, 26.dp) }
                    Box(Modifier.size(56.dp).clip(CircleShape).background(Color.White.copy(alpha = .14f)).clickable { a?.let { engine.playQueue(it.tracks.shuffled(), 0) } }, contentAlignment = Alignment.Center) { PIcon("shuffle", Color.White, 24.dp) }
                }
                Text("${a?.tracks?.size ?: 0} " + tr("songs", "şarkı"), color = Color.White.copy(alpha = .45f), fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
            }
        }
    }
}

/** The cover, or a plate with the album's first letter when it has none. */
@Composable
private fun ShelfCover(cover: ImageBitmap?, title: String, modifier: Modifier) {
    if (cover != null) Image(cover, null, modifier, contentScale = ContentScale.Crop)
    else {
        val hue = remember(title) { (title.hashCode() and 0xFFFF) % 360f }
        Box(modifier.background(Brush.linearGradient(listOf(Color.hsv(hue, .55f, .55f), Color.hsv((hue + 40f) % 360f, .6f, .25f)))), contentAlignment = Alignment.Center) {
            Text(title.take(1).uppercase(), color = Color.White.copy(alpha = .85f), fontSize = 64.sp, fontWeight = FontWeight.Black)
        }
    }
}

private fun Modifier.matchParentSizeCompat(): Modifier = this.then(Modifier.fillMaxSize())
