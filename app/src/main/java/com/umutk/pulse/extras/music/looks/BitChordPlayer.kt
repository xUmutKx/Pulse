/*
 * The BitChord look (after BitChord's player, github.com/kushagrasinghx/BitChord, GPL-3.0): the cover's own colours as a slow
 * mesh behind everything (the cover averaged into a grid, kept in its proportions), the animated canvas when one is found, a big
 * rounded cover, a thin seek line, a large play button, Apple-like synced lyrics, the queue and Listen on Spotify.
 * Pulse's own features stay: library, settings, sleep timer, the engine (Automix, ReplayGain, EQ).
 */
package com.umutk.pulse.extras.music.looks

import com.umutk.pulse.extras.music.songClick
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.extras.music.MusicPlayerEngine
import com.umutk.pulse.extras.music.Track
import com.umutk.pulse.extras.music.rememberTrackArt
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.cos
import kotlin.math.sin

/** The cover reduced to a 4×4 grid of mean colours (the backdrop's blobs). */
private fun meshOf(img: ImageBitmap?): List<Color> {
    if (img == null) return List(16) { Color(0xFF1B1B22) }
    val b = runCatching { android.graphics.Bitmap.createScaledBitmap(img.asAndroid(), 4, 4, true) }.getOrNull() ?: return List(16) { Color(0xFF1B1B22) }
    return List(16) { i -> Color(b.getPixel(i % 4, i / 4)).let { c -> Color(c.red * .78f, c.green * .78f, c.blue * .78f) } }
}

private fun ImageBitmap.asAndroid(): android.graphics.Bitmap = this.asAndroidBitmap()

@Composable
fun BitChordBackdrop(cover: ImageBitmap?, modifier: Modifier = Modifier) {
    // BitChord's own mesh (its MeshGradient code); the older grid backdrop stays for when the mesh is switched off
    BitChordPrefs.ver.intValue
    val ctx = LocalContext.current
    if (BitChordPrefs.mesh(ctx)) { MeshGradientBackground(rememberMeshPalette(cover), modifier.background(Color.Black), trackKey = cover); return }
    val mesh = remember(cover) { meshOf(cover) }
    val t by rememberInfiniteTransition(label = "bcMesh").animateFloat(0f, (2 * Math.PI).toFloat(), infiniteRepeatable(tween(28_000, easing = LinearEasing), RepeatMode.Restart), label = "bcT")
    Canvas(modifier.background(Color.Black)) {
        // each grid cell is a soft blob near its place, drifting on its own slow circle; the lower half is the upper flipped, like BitChord's seam
        for (i in 0 until 16) {
            val gx = (i % 4 + .5f) / 4f; val gy = (i / 4 + .5f) / 4f
            val ph = i * 1.7f
            val c = Offset(size.width * (gx + .08f * cos(t + ph)), size.height * (gy * .55f + .06f * sin(t * 1.3f + ph)))
            val r = size.maxDimension * .42f
            drawCircle(Brush.radialGradient(listOf(mesh[i], mesh[i].copy(alpha = 0f)), c, r), r, c)
            val m = Offset(c.x, size.height - c.y * .9f)
            drawCircle(Brush.radialGradient(listOf(mesh[15 - i].copy(alpha = .8f), Color.Transparent), m, r), r, m)
        }
        drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .05f), Color.Black.copy(alpha = .55f))))
    }
}

private fun mmss(ms: Int): String { val s = (ms / 1000).coerceAtLeast(0); return "%d:%02d".format(s / 60, s % 60) }

@Composable
fun BitChordPlayer(engine: MusicPlayerEngine, library: List<Track>, modifier: Modifier = Modifier, onSettings: () -> Unit = {}) {
    val ctx = LocalContext.current
    val st by engine.state.collectAsState()
    val cur = st.current
    val cover = rememberTrackArt(cur)
    val title = cur?.title ?: cur?.path?.substringAfterLast('/')?.substringBeforeLast('.') ?: tr("Nothing playing", "Çalan yok")
    val artist = cur?.artist.orEmpty()
    val canvas = com.umutk.pulse.extras.music.rememberArtCanvas(cur?.title, cur?.artist, cur?.album, cur?.path)
    var pos by remember { mutableIntStateOf(0) }
    var dur by remember { mutableIntStateOf(0) }
    com.umutk.pulse.LaunchedVisible(cur, st.isPlaying) { while (true) { pos = engine.positionMs; dur = engine.durationMs; delay(if (st.isPlaying) 200L else 1000L) } }
    var page by remember { mutableIntStateOf(0) } // 0 player, 1 lyrics, 2 queue, 3 library
    // a tap on the lyrics notification: the player with its own lyrics on the cover, not the full lyrics page
    androidx.compose.runtime.LaunchedEffect(com.umutk.pulse.extras.music.MusicNav.request) { if (com.umutk.pulse.extras.music.MusicNav.request == "lyrics") { page = 1; com.umutk.pulse.extras.music.MusicNav.request = null } }
    androidx.activity.compose.BackHandler(enabled = page != 0) { page = 0 }
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val white = Color.White

    Box(modifier.fillMaxSize()) {
        BitChordBackdrop(cover, Modifier.fillMaxSize())
        if (canvas != null) com.umutk.pulse.extras.music.ArtCanvasLayer(canvas, st.isPlaying, Modifier.fillMaxSize())
        if (canvas != null) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .7f)))))

        @Composable fun art(m: Modifier) {
            if (canvas == null) Box(m.shadow(24.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .08f)), contentAlignment = Alignment.Center) {
                if (cover != null) Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else PIcon("music", white.copy(alpha = .5f), 64.dp)
            } else Spacer(m)
        }

        @Composable fun controls() {
            Column(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(com.umutk.pulse.extras.music.shownTitle(title), color = white, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (artist.isNotEmpty()) Text(artist, color = white.copy(alpha = .65f), fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(Modifier.size(36.dp).clip(CircleShape).background(white.copy(alpha = .14f)).clickable {
                        Thread { com.umutk.pulse.extras.music.ArtCanvas.playOnSpotify(ctx.applicationContext, title, artist) }.start()
                    }, contentAlignment = Alignment.Center) { PIcon("open", white, 18.dp) }
                }
                Slider(if (dur > 0) pos.toFloat() / dur else 0f, { pos = (it * dur).toInt() }, onValueChangeFinished = { engine.seekTo(pos) },
                    colors = SliderDefaults.colors(thumbColor = white, activeTrackColor = white, inactiveTrackColor = white.copy(alpha = .25f)), modifier = Modifier.padding(top = 6.dp).height(24.dp))
                Row(Modifier.fillMaxWidth()) {
                    Text(mmss(pos), color = white.copy(alpha = .55f), fontSize = 11.sp)
                    Spacer(Modifier.weight(1f))
                    Text("-" + mmss(dur - pos), color = white.copy(alpha = .55f), fontSize = 11.sp)
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).clip(CircleShape).clickable { engine.previous() }, contentAlignment = Alignment.Center) { SkipGlyph(false, white, 34.dp) }
                    Box(Modifier.size(76.dp).clip(CircleShape).clickable { engine.togglePlayPause() }, contentAlignment = Alignment.Center) { PIcon(if (st.isPlaying) "pause" else "play", white, 50.dp) }
                    Box(Modifier.size(56.dp).clip(CircleShape).clickable { engine.next() }, contentAlignment = Alignment.Center) { SkipGlyph(true, white, 34.dp) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("note" to 1, "listView" to 2, "music" to 3, "download" to 4).forEach { (ic, p) ->
                        Box(Modifier.size(42.dp).clip(CircleShape).background(if (page == p) white.copy(alpha = .22f) else Color.Transparent).clickable { page = if (page == p) 0 else p }, contentAlignment = Alignment.Center) {
                            PIcon(ic, white.copy(alpha = if (page == p) 1f else .7f), 22.dp)
                        }
                    }
                    Box(Modifier.size(42.dp).clip(CircleShape).clickable(onClick = onSettings), contentAlignment = Alignment.Center) { PIcon("settings", white.copy(alpha = .7f), 22.dp) }
                }
            }
        }

        @Composable fun side(m: Modifier) {
            Box(m) {
                when (page) {
                    1 -> androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
                        com.umutk.pulse.extras.lyrics.LyricsPanel(cur, pos, Modifier.weight(1f).fillMaxWidth(), onSeek = { engine.seekTo(it) }, lineBlur = BitChordPrefs.ver.intValue.let { BitChordPrefs.lyricsBlur(ctx) })
                        com.umutk.pulse.extras.music.KaraokeBar(Color.White, com.umutk.pulse.Look.accent)
                    }
                    2 -> LazyColumn(Modifier.fillMaxSize()) {
                        itemsIndexed(st.queue) { i, t -> TrackRow(t, i == st.index) { engine.playAt(i) } }
                    }
                    3 -> {
                        // BitChord's search: a frosted pill over the mesh, the list filtered as it is typed (title, artist, album)
                        var q by remember { androidx.compose.runtime.mutableStateOf("") }
                        val shown = remember(q, library) { if (q.isBlank()) library else library.filter { t -> listOfNotNull(t.title, t.artist, t.album, t.path.substringAfterLast('/')).any { it.contains(q.trim(), ignoreCase = true) } } }
                        Column(Modifier.fillMaxSize()) {
                            val keys = com.umutk.pulse.extras.music.rememberSearchKeys()
                            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(22.dp)).background(white.copy(alpha = .14f)).then(keys.box).padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                                PIcon("search", white.copy(alpha = .75f), 18.dp)
                                androidx.compose.foundation.text.BasicTextField(q, { q = it }, singleLine = true, modifier = Modifier.weight(1f).padding(start = 10.dp).then(keys.field),
                                    textStyle = androidx.compose.ui.text.TextStyle(color = white, fontSize = 16.sp), cursorBrush = androidx.compose.ui.graphics.SolidColor(white),
                                    decorationBox = { inner -> Box { if (q.isEmpty()) Text(tr("Songs, artists, albums", "Şarkı, sanatçı, albüm"), color = white.copy(alpha = .5f), fontSize = 16.sp); inner() } })
                                if (q.isNotEmpty()) Box(Modifier.size(24.dp).clickable { q = "" }, contentAlignment = Alignment.Center) { PIcon("close", white.copy(alpha = .75f), 16.dp) }
                            }
                            LazyColumn(Modifier.fillMaxSize()) {
                                if (q.isBlank()) item { SpotifyShelf(library) { list -> if (list.isNotEmpty()) { engine.playQueue(list, 0); page = 0 } } }
                                itemsIndexed(shown) { i, t -> TrackRow(t, t.path == cur?.path) { engine.playQueue(shown, i) } }
                            }
                        }
                    }
                    // BitChord's addons: lossless search, play and download from the addons added
                    4 -> com.umutk.pulse.extras.music.addons.AddonsPage(engine, Modifier.fillMaxSize(), white)
                    else -> {}
                }
            }
        }

        if (land) Row(Modifier.fillMaxSize().systemBarsPadding().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                if (page == 0) art(Modifier.weight(1f).aspectRatio(1f).align(Alignment.CenterHorizontally)) else Spacer(Modifier.weight(1f))
                controls()
            }
            if (page != 0) side(Modifier.weight(1f).fillMaxHeight())
        } else Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp)) {
            if (page == 0) {
                Spacer(Modifier.weight(.2f))
                art(Modifier.fillMaxWidth().aspectRatio(1f))
                Spacer(Modifier.weight(.25f))
            } else {
                // the small cover and the names at the top, the page under them (like BitChord's lyrics and queue)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                    Box(Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)).background(white.copy(alpha = .1f))) { cover?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(com.umutk.pulse.extras.music.shownTitle(title), color = white, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(artist, color = white.copy(alpha = .65f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                side(Modifier.weight(1f).fillMaxWidth())
            }
            controls()
        }
    }
}

@Composable
private fun TrackRow(t: Track, on: Boolean, onClick: () -> Unit) {
    val art = rememberTrackArt(t)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (on) Color.White.copy(alpha = .12f) else Color.Transparent).songClick(t, onClick).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = .08f))) { art?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(com.umutk.pulse.extras.music.shownTitle(t.title ?: t.path.substringAfterLast('/')), color = Color.White, fontSize = 15.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(t.artist.orEmpty(), color = Color.White.copy(alpha = .6f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** BitChord's skip button: two filled triangles (no picture of it in the icon sets). */
@Composable
private fun SkipGlyph(forward: Boolean, tint: Color, size: androidx.compose.ui.unit.Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        fun tri(x0: Float) {
            val p = androidx.compose.ui.graphics.Path()
            if (forward) { p.moveTo(x0, h * .22f); p.lineTo(x0 + w * .42f, h * .5f); p.lineTo(x0, h * .78f) }
            else { p.moveTo(x0 + w * .42f, h * .22f); p.lineTo(x0, h * .5f); p.lineTo(x0 + w * .42f, h * .78f) }
            p.close(); drawPath(p, tint)
        }
        tri(w * .08f); tri(w * .5f)
    }
}

/** Spotify in the library (as in BitChord): the account's playlists and Liked Songs, or a pasted playlist link; the songs found on the phone play in its order. */
@Composable
internal fun SpotifyShelf(library: List<Track>, onPlay: (List<Track>) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ver = com.umutk.pulse.extras.music.ArtCanvas.version.intValue
    val signed = remember(ver) { com.umutk.pulse.extras.spotify.SpotifyAuth.restore(ctx); com.umutk.pulse.extras.music.ArtCanvas.spDc(ctx).isNotEmpty() || com.umutk.pulse.extras.spotify.SpotifyAuth.loggedIn }
    var open by remember { mutableStateOf(false) }
    var login by remember { mutableStateOf(false) }
    var lists by remember { mutableStateOf<List<Triple<String, String, Int>>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    val green = Color(0xFF1ED760)
    fun play(id: String) {
        busy = true; note = ""
        scope.launch {
            val songs = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.umutk.pulse.extras.music.ArtCanvas.spotifyPlaylistTracks(ctx.applicationContext, id) }
            val found = com.umutk.pulse.extras.music.ArtCanvas.matchLocal(songs, library)
            busy = false
            note = "${found.size} / ${songs.size}"
            onPlay(found)
        }
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = .08f))) {
        Row(Modifier.fillMaxWidth().clickable { if (signed) { open = !open; if (open && lists == null) scope.launch { lists = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.umutk.pulse.extras.music.ArtCanvas.spotifyPlaylists(ctx.applicationContext) } } } else login = true }
            .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(28.dp).clip(CircleShape).background(green), contentAlignment = Alignment.Center) { PIcon("music", Color.Black, 16.dp) }
            Text("Spotify", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp).weight(1f))
            if (busy) com.umutk.pulse.PLoader() else if (note.isNotEmpty()) Text(note, color = Color.White.copy(alpha = .6f), fontSize = 12.sp)
            if (!signed) Text(tr("Sign in", "Giriş yap"), color = green, fontSize = 13.sp)
            else PIcon("chevron", Color.White.copy(alpha = .6f), 18.dp, Modifier.graphicsLayer { rotationZ = if (open) 90f else 0f })
        }
        if (open && signed) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.text.BasicTextField(link, { link = it }, singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp), cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White),
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = .1f)).padding(10.dp),
                    decorationBox = { inner -> if (link.isEmpty()) Text("open.spotify.com/playlist/…", color = Color.White.copy(alpha = .4f), fontSize = 14.sp); inner() })
                Box(Modifier.padding(start = 8.dp).size(36.dp).clip(CircleShape).background(green).clickable(enabled = link.isNotBlank()) { play(link) }, contentAlignment = Alignment.Center) { PIcon("play", Color.Black, 18.dp) }
            }
            Text(tr("Liked Songs", "Beğenilen şarkılar"), color = Color.White, fontSize = 15.sp, modifier = Modifier.fillMaxWidth().clickable { play("liked") }.padding(horizontal = 14.dp, vertical = 10.dp))
            when (val l = lists) {
                null -> Box(Modifier.fillMaxWidth().padding(10.dp), contentAlignment = Alignment.Center) { com.umutk.pulse.PLoader() }
                else -> l.forEach { (id, name, n) ->
                    Row(Modifier.fillMaxWidth().clickable { play(id) }.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(name, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("$n", color = Color.White.copy(alpha = .5f), fontSize = 12.sp)
                    }
                }
            }
        }
    }
    if (login) com.umutk.pulse.extras.music.SpotifyLoginDialog { v -> login = false; if (!v.isNullOrBlank()) com.umutk.pulse.extras.music.ArtCanvas.setSpDc(ctx, v) }
}
