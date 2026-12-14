package com.umutk.pulse.extras.music

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The "Spotify" look of a music home, shared by the music app's library and the YT home: filter chips, a two-column grid of quick tiles,
 * then shelves of square covers. It only draws; what the tiles are, and what a tap does, is the caller's. Always dark (black), whatever the theme.
 */
class SpotiItem(val key: String, val title: String, val sub: String = "", val onClick: () -> Unit, val art: @Composable (Modifier) -> Unit)

class SpotiShelfData(val title: String, val items: List<SpotiItem>)

val SpotiGreen = Color(0xFF1DB954)

/** The page behind (Music settings > Look): "gray" is Spotify's own dark grey, "black" pure black, "blended" the blurred cover of what plays, darkened. The tiles are Spotify grey, or see-through glass on the blended page. */
@Composable
private fun spotiTone(): String = com.umutk.pulse.extras.music.MusicSettings.spotiTone(androidx.compose.ui.platform.LocalContext.current)

private val SpotiTileSolid = Color(0xFF2A2A2A)
/** The tiles and chips: Spotify grey, or with the blended page behind, see-through glass over the blurred cover (they blend with it like the page). */
private val SpotiTile: Color @Composable get() = if (spotiTone() == "blended") Color.White.copy(alpha = .11f) else SpotiTileSolid

/** The page behind a Spotify-look home; [art] or [url] is the cover that is blurred for the blended tone. */
@Composable
fun SpotiBackdrop(art: androidx.compose.ui.graphics.ImageBitmap? = null, url: String? = null, modifier: Modifier = Modifier) {
    val tone = spotiTone()
    Box(modifier.fillMaxSize().background(if (tone == "black") Color.Black else Color(0xFF121212))) {
        // Spotify's colours: the cover's own colour fading into its near-black
        if (tone == "spotify" && art != null) { val c = androidx.compose.runtime.remember(art) { com.umutk.pulse.extras.music.looks.spotiCoverColour(art) }; Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(0f to c, .6f to Color(0xFF121212)))) }
        if (tone == "blended" && (art != null || url != null)) {
            if (art != null) androidx.compose.foundation.Image(art, null, Modifier.fillMaxSize().blur(40.dp), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            else coil.compose.AsyncImage(url, null, Modifier.fillMaxSize().blur(40.dp), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .6f)))
        }
    }
}

@Composable
fun SpotiChips(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { i, l ->
            val on = i == selected
            Box(Modifier.clip(CircleShape).background(if (on) SpotiGreen else SpotiTile).clickable { onSelect(i) }.padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                Text(l, color = if (on) Color.Black else Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.QuickTile(q: SpotiItem, modifier: Modifier) {
    Row(modifier.height(56.dp).clip(RoundedCornerShape(4.dp)).background(SpotiTile).clickable { q.onClick() }, verticalAlignment = Alignment.CenterVertically) {
        q.art(Modifier.size(56.dp))
        Text(q.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 10.dp))
    }
}

@Composable
fun SpotiQuickGrid(quick: List<SpotiItem>) {
    Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        quick.take(8).chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { q -> QuickTile(q, Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun SpotiShelfBlock(sh: SpotiShelfData) {
    Text(sh.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp, top = 24.dp, bottom = 10.dp))
    LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(sh.items) { s ->
            Column(Modifier.width(140.dp).clickable { s.onClick() }) {
                s.art(Modifier.size(140.dp).clip(RoundedCornerShape(4.dp)))
                Text(s.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                if (s.sub.isNotEmpty()) Text(s.sub, color = Color(0xFFA7A7A7), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

@Composable
fun SpotiHome(
    chips: List<String>, chip: Int, onChip: (Int) -> Unit,
    quick: List<SpotiItem>, shelves: List<SpotiShelfData>,
    modifier: Modifier = Modifier, blendArt: androidx.compose.ui.graphics.ImageBitmap? = null, header: @Composable () -> Unit = {},
) {
    Box(modifier.fillMaxSize()) {
        SpotiBackdrop(blendArt)
        LazyColumn(Modifier.fillMaxSize()) {
            item { header() }
            item { SpotiChips(chips, chip, onChip) }
            if (quick.isNotEmpty()) item { SpotiQuickGrid(quick) }
            items(shelves) { SpotiShelfBlock(it) }
            item { Spacer(Modifier.height(120.dp)) }
        }
    }
}
