package com.umutk.pulse.extras.music.wmp7

import com.umutk.pulse.extras.music.songClick
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.extras.music.Track
import com.umutk.pulse.extras.music.poweramp.displayName
import com.umutk.pulse.extras.music.shownArtist
import com.umutk.pulse.tr

private val W_TEXT = Color(0xFFE8F3FA)
private val W_SUB = Color(0xFFB5CFDF)
private val W_LINK = Color(0xFF9CD3F5)
private val W_LINE = Color(0x33FFFFFF)

/** One of the looks of the player: the dark base, two glow colours and the colour of the lit things (progress, chosen rows, links). */
private class WTheme(val id: String, val en: String, val trName: String, val base: Long, val glow: Long, val glow2: Long, val accent: Long)

private val WTHEMES = listOf(
    WTheme("ocean", "Ocean", "Okyanus", 0xFF020A16, 0xFF1B86C9, 0xFF0A3E78, 0xFF3B9BFF),
    WTheme("aurora", "Aurora", "Aurora", 0xFF02100E, 0xFF1FB394, 0xFF0B5A52, 0xFF3FE0C0),
    WTheme("ember", "Ember", "Kor", 0xFF140603, 0xFFE0621F, 0xFF7A2208, 0xFFFF9A55),
    WTheme("violet", "Violet", "Mor", 0xFF0B0516, 0xFF8350E0, 0xFF35187A, 0xFFB48CFF),
    WTheme("steel", "Steel", "Çelik", 0xFF06080B, 0xFF6C8AA6, 0xFF2A3947, 0xFF9FC4E6),
    WTheme("cover", "Album", "Albüm", 0xFF02060C, 0xFF1B86C9, 0xFF0A3E78, 0xFF6FB6FF),
)

private val LocalWmpAcc = androidx.compose.runtime.compositionLocalOf { Color(0xFF3B9BFF) }
@Composable private fun acc(): Color = LocalWmpAcc.current

/**
 * The player of Windows Media Player 12 (Windows 7), made after the real one. Two pages:
 * - Now Playing: the song and its artist at the top left, the cover large in the middle, "Show list" at the top right (when the window is wide or maximized the play
 *   list stands at the right side for good); at the foot the progress line and the glossy pill (shuffle, repeat, stop, back, play, forward, volume).
 * - Library: the back arrow and the path ("Library > Music > Album"), a search box, the tree at the left (Playlists, and Music by All music, Album, Artist, Genre, Year, Composer
 *   and Folder, as the categories of the Poweramp library), and the albums as the real library draws them: the cover, the name, and the songs with number, title, length and artist.
 */
@Composable
fun Wmp12Player(
    title: String, artist: String, album: String?, cover: ImageBitmap?, playing: Boolean, pos: Int, dur: Int,
    onPrev: () -> Unit, onPlayPause: () -> Unit, onNext: () -> Unit, onStop: () -> Unit, onSeek: (Int) -> Unit, modifier: Modifier = Modifier,
    queue: List<Track> = emptyList(), current: Int = -1, onPick: (Int) -> Unit = {},
    library: List<Track> = emptyList(), albumCover: suspend (String) -> ImageBitmap? = { null }, onPlayTracks: (List<Track>, Int) -> Unit = { _, _ -> },
    playlists: List<String> = emptyList(), loadPlaylist: (String) -> List<Track> = { emptyList() },
    shuffleOn: Boolean = false, repeat: Int = 0, onShuffle: () -> Unit = {}, onRepeat: () -> Unit = {},
    maximized: Boolean = false, fluent: Boolean = false, mica: Boolean = false,
) {
    var lib by remember { mutableStateOf(false) }
    var showList by remember { mutableStateOf(false) }
    // the lyrics of the song (the tags, an .lrc file, or online), in the middle in place of the cover; the same pane every player shows
    var showLyrics by remember { mutableStateOf(false) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val sp = remember { ctx.getSharedPreferences("music_wmp12", android.content.Context.MODE_PRIVATE) }
    var themeId by remember { mutableStateOf(sp.getString("theme", "ocean") ?: "ocean") }
    var picking by remember { mutableStateOf(false) }
    val th = WTHEMES.firstOrNull { it.id == themeId } ?: WTHEMES[0]
    // the title bar of the window is glass (the desktop shows through it, as the Aero frame of the real player)
    val deskWin = com.umutk.pulse.extras.launcher.LocalDesktopWin.current
    androidx.compose.runtime.DisposableEffect(deskWin) { deskWin?.glass = true; onDispose { deskWin?.glass = false } }
    androidx.compose.runtime.CompositionLocalProvider(LocalWmpAcc provides (if (fluent) Color(0xFF4CC2FF) else Color(th.accent))) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        if (fluent) FluentBackdrop(mica, cover) else WmpBackdrop(th, cover)
        // the list stands beside the cover when there is room, or when the window is maximized
        val side = maxWidth >= 520.dp || (maximized && maxWidth >= 340.dp)
        val roomy = maxWidth >= 520.dp
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (lib) WmpLibrary(library, queue, current, albumCover, onPlayTracks, playlists, loadPlaylist, roomy, onBack = { lib = false })
                else NowPlaying(title, artist, album, cover, queue, current, onPick, side, showList, { showList = !showList }, fluent,
                    showLyrics, { showLyrics = !showLyrics; if (showLyrics) showList = false }, queue.getOrNull(current), pos, onSeek)
            }
            if (fluent) FluentTransport(pos, dur, playing, onPrev, onPlayPause, onNext, onSeek, shuffleOn, repeat, onShuffle, onRepeat, lib, { lib = !lib }, library.isNotEmpty())
            // the control bar lies on a band that runs the whole width of the window, edge to edge, so the pill is never left on bare ground
            else Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC0A0F15))))) {
                Transport(pos, dur, playing, onPrev, onPlayPause, onNext, onStop, onSeek, shuffleOn, repeat, onShuffle, onRepeat, lib, { lib = !lib }, library.isNotEmpty(), { picking = !picking })
            }
        }
        // the looks to choose from: round swatches over the pill
        if (picking && !fluent) Row(Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 78.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xDD0B1118)).border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WTHEMES.forEach { t ->
                Box(Modifier.size(24.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(t.glow), Color(t.base)))).border(if (t.id == th.id) 2.dp else 1.dp, if (t.id == th.id) Color.White else Color(0x66FFFFFF), CircleShape)
                    .clickable { themeId = t.id; sp.edit().putString("theme", t.id).apply(); picking = false })
            }
        }
    }
    }
}

/** The dark ground of the player: a base, a wide glow of the look's colour low on the right, and soft light ribbons across it; the "Album" look glows with the cover itself. */
@Composable
private fun WmpBackdrop(th: WTheme, cover: ImageBitmap?) {
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        drawRect(Color(th.base))
        val big = maxOf(w, h)
        // two glows low on the window, one each side, so a wide (turned) window is lit all along and neither end is left dark or empty
        drawRect(Brush.radialGradient(listOf(Color(th.glow).copy(alpha = .9f), Color(th.glow2).copy(alpha = .7f), Color.Transparent), center = androidx.compose.ui.geometry.Offset(w * .72f, h * .74f), radius = big * .75f))
        drawRect(Brush.radialGradient(listOf(Color(th.glow).copy(alpha = .75f), Color(th.glow2).copy(alpha = .55f), Color.Transparent), center = androidx.compose.ui.geometry.Offset(w * .22f, h * .78f), radius = big * .65f))
        drawRect(Brush.radialGradient(listOf(Color(th.glow2).copy(alpha = .55f), Color.Transparent), center = androidx.compose.ui.geometry.Offset(w * .08f, h * .12f), radius = big * .55f))
        // the light ribbons
        fun ribbon(y0: Float, amp: Float, a: Float, wd: Float) {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(-20f, h * y0)
                cubicTo(w * .25f, h * (y0 - amp), w * .5f, h * (y0 + amp), w * .75f, h * (y0 - amp * .5f))
                cubicTo(w * .9f, h * (y0 - amp * .9f), w * 1.0f, h * (y0 + amp * .3f), w + 20f, h * (y0 - amp * .2f))
            }
            drawPath(path, Brush.horizontalGradient(listOf(Color.Transparent, Color(th.accent).copy(alpha = a), Color.White.copy(alpha = a * .6f), Color.Transparent)), style = androidx.compose.ui.graphics.drawscope.Stroke(width = wd, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
        ribbon(.62f, .16f, .20f, 18f); ribbon(.66f, .12f, .26f, 6f); ribbon(.58f, .2f, .12f, 30f); ribbon(.70f, .1f, .16f, 3f)
        // a darker foot and edges, as the real window's vignette
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .30f)), startY = h * .6f, endY = h))
    }
    if (th.id == "cover" && cover != null) {
        com.umutk.pulse.features.SoftArt(cover, 40.dp, Modifier.fillMaxSize(), alpha = .45f)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x66000000), Color(0xCC000000)))))
    }
}


/** The player page's way to its settings: set by the music page, so the Windows Media Player look has the settings entry the other looks have. */
val LocalMusicSettings = androidx.compose.runtime.compositionLocalOf<(() -> Unit)?> { null }

@Composable
private fun NowPlaying(
    title: String, artist: String, album: String?, cover: ImageBitmap?, queue: List<Track>, current: Int, onPick: (Int) -> Unit,
    side: Boolean, showList: Boolean, toggleList: () -> Unit, fluent: Boolean = false,
    showLyrics: Boolean = false, toggleLyrics: () -> Unit = {}, track: Track? = null, pos: Int = 0, onSeek: (Int) -> Unit = {},
) {
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxHeight().padding(start = 18.dp, end = if (side) 10.dp else 18.dp, top = 14.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val sub = listOfNotNull(artist.takeIf { it.isNotBlank() }, album?.takeIf { it.isNotBlank() }).joinToString(" - ")
                    if (sub.isNotEmpty()) Text(sub, color = W_TEXT, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                }
                // "Show list" with its little list mark, as at the top right of the real window, and the lyrics beside it
                Column(Modifier.padding(start = 10.dp, top = 4.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (queue.isNotEmpty() && !side) Row(Modifier.clickable { toggleList() }, verticalAlignment = Alignment.CenterVertically) {
                        ListMark()
                        Text(if (showList) tr("Hide list", "Listeyi gizle") else tr("Show list", "Listeyi göster"), color = W_TEXT, fontSize = 12.sp, modifier = Modifier.padding(start = 5.dp))
                    }
                    LocalMusicSettings.current?.let { open ->
                        Row(Modifier.clickable { open() }, verticalAlignment = Alignment.CenterVertically) {
                            com.umutk.pulse.PIcon("settings", W_TEXT, 14.dp)
                            Text(tr("Settings", "Ayarlar"), color = W_TEXT, fontSize = 12.sp, modifier = Modifier.padding(start = 5.dp))
                        }
                    }
                    if (track != null) Row(Modifier.clickable { toggleLyrics() }, verticalAlignment = Alignment.CenterVertically) {
                        com.umutk.pulse.PIcon("document", if (showLyrics) acc() else W_TEXT, 14.dp)
                        Text(tr("Lyrics", "Sözler"), color = if (showLyrics) acc() else W_TEXT, fontSize = 12.sp, fontWeight = if (showLyrics) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.padding(start = 5.dp))
                    }
                    if (track != null) Row(Modifier.clickable { com.umutk.pulse.extras.music.SongMenus.open(track) }, verticalAlignment = Alignment.CenterVertically) {
                        com.umutk.pulse.PIcon("more", W_TEXT, 14.dp)
                        Text(tr("Song", "Şarkı"), color = W_TEXT, fontSize = 12.sp, modifier = Modifier.padding(start = 5.dp))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (showLyrics && track != null) com.umutk.pulse.extras.music.MusicLyricsPane(track, pos, onSeek, Modifier.fillMaxSize())
                else if (showList && !side) QueueList(queue, current, onPick, Modifier.fillMaxSize())
                else {
                    // the cover is as large as the room allows, square, in a thin frame
                    // not larger than a part of the window: on a turned screen the cover took most of the width
                    val s = minOf(maxWidth, maxHeight, if (side) 200.dp else 300.dp).coerceAtLeast(60.dp)
                    val cs = RoundedCornerShape(if (fluent) 12.dp else 2.dp)
                    Box(Modifier.size(s).then(if (fluent) Modifier.shadow(16.dp, cs) else Modifier).clip(cs).background(Color(0x22FFFFFF)).then(if (fluent) Modifier else Modifier.border(1.dp, Color(0x66FFFFFF), cs)), contentAlignment = Alignment.Center) {
                        if (cover != null) Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        // no picture of the song: the glossy note the real player shows in its place
                        else com.umutk.pulse.PIcon("music", Color(0xFFBFE3FA), s * .55f)
                    }
                }
            }
        }
        if (side) Column(Modifier.width(250.dp).fillMaxHeight().padding(end = 12.dp, top = 12.dp, bottom = 6.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Unsaved list", "Kaydedilmemiş liste"), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(W_LINE))
            QueueList(queue, current, onPick, Modifier.weight(1f).fillMaxWidth())
            val mins = queue.sumOf { it.durationSec.coerceAtLeast(0) } / 60
            Text(tr("${queue.size} items, $mins min", "${queue.size} öğe, $mins dk"), color = W_SUB, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun QueueList(queue: List<Track>, current: Int, onPick: (Int) -> Unit, modifier: Modifier) {
    val st = rememberLazyListState()
    androidx.compose.runtime.LaunchedEffect(current) { if (current in queue.indices) st.animateScrollToItem((current - 2).coerceAtLeast(0)) }
    LazyColumn(modifier, state = st) {
        itemsIndexed(queue) { i, t ->
            val on = i == current
            Row(Modifier.fillMaxWidth().background(if (on) acc().copy(alpha = .20f) else Color.Transparent).songClick(t) { onPick(i) }.padding(horizontal = 6.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t.displayName(), color = if (on) acc() else W_TEXT, fontSize = 12.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (t.durationSec > 0) Text(len(t.durationSec), color = W_SUB, fontSize = 11.sp, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

/** The page of the library: the path and the search at the top, the tree at the left, the albums (or songs) in the middle. */
@Composable
private fun WmpLibrary(
    all: List<Track>, queue: List<Track>, current: Int, albumCover: suspend (String) -> ImageBitmap?, onPlay: (List<Track>, Int) -> Unit,
    playlists: List<String>, loadPlaylist: (String) -> List<Track>, roomy: Boolean, onBack: () -> Unit,
) {
    var cat by remember { mutableStateOf("album") }
    var query by remember { mutableStateOf("") }
    val cats = listOf("songs" to tr("All music", "Tüm müzik"), "album" to tr("Album", "Albüm"), "artist" to tr("Artist", "Sanatçı"), "genre" to tr("Genre", "Tür"),
        "year" to tr("Year", "Yıl"), "composer" to tr("Composer", "Besteci"), "folder" to tr("Folder", "Klasör"))
    val groups = remember(all, cat, query) {
        val rows = if (query.isBlank()) all else all.filter { t -> t.displayName().contains(query, true) || t.shownArtist().contains(query, true) || (t.album ?: "").contains(query, true) }
        when {
            cat.startsWith("pl:") -> listOf("" to loadPlaylist(cat.removePrefix("pl:")))
            cat == "songs" -> listOf("" to rows.sortedBy { it.displayName().lowercase() })
            else -> rows.groupBy { t ->
                when (cat) {
                    "album" -> t.album?.trim().orEmpty().ifBlank { tr("Unknown album", "Bilinmeyen albüm") }
                    "artist" -> t.shownArtist()
                    "genre" -> t.genre?.trim().orEmpty().ifBlank { tr("Unknown genre", "Bilinmeyen tür") }
                    "year" -> if (t.year > 0) t.year.toString() else tr("No year", "Yıl yok")
                    "composer" -> t.composer?.trim().orEmpty().ifBlank { tr("No composer", "Besteci yok") }
                    else -> t.path.substringBeforeLast('/', "").substringAfterLast('/').ifBlank { "/" }
                }
            }.toList().sortedBy { it.first.lowercase() }
        }
    }
    val flat = remember(groups) { groups.flatMap { it.second } }
    val curPath = queue.getOrNull(current)?.path
    val catName = if (cat.startsWith("pl:")) cat.removePrefix("pl:") else cats.firstOrNull { it.first == cat }?.second.orEmpty()
    Column(Modifier.fillMaxSize()) {
        // the back arrow, the path and the search
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0x33FFFFFF)).border(1.dp, Color(0x66FFFFFF), CircleShape).clickable { onBack() }, contentAlignment = Alignment.Center) {
                Text("‹", color = Color.White, fontSize = 18.sp)
            }
            Text(if (cat.startsWith("pl:")) "Library › Playlists › $catName" else "Library › Music › $catName", color = W_TEXT, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
            val keys = com.umutk.pulse.extras.music.rememberSearchKeys()
            Row(Modifier.width(if (roomy) 160.dp else 110.dp).height(24.dp).clip(RoundedCornerShape(3.dp)).background(Color(0x33FFFFFF)).border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(3.dp)).then(keys.box).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) Text(tr("Search", "Ara"), color = W_SUB, fontSize = 11.sp)
                    BasicTextField(query, { query = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 12.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth().then(keys.field))
                }
                com.umutk.pulse.PIcon("search", W_SUB, 13.dp)
            }
        }
        // the toolbar: Play all, Shuffle all, and how many songs there are
        Row(Modifier.fillMaxWidth().background(Color(0x22FFFFFF)).padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(tr("Play all", "Tümünü çal") + " ▾", color = W_TEXT, fontSize = 12.sp, modifier = Modifier.clickable { if (flat.isNotEmpty()) { com.umutk.pulse.extras.music.PlayModes.inOrderNext(); onPlay(flat, 0) } })
            Text(tr("Shuffle all", "Tümünü karıştır") + " ▾", color = W_TEXT, fontSize = 12.sp, modifier = Modifier.clickable { if (flat.isNotEmpty()) { com.umutk.pulse.extras.music.PlayModes.shuffleListNext(); onPlay(flat.shuffled(), 0) } })
            Spacer(Modifier.weight(1f))
            Text(tr("${flat.size} songs", "${flat.size} şarkı"), color = W_SUB, fontSize = 11.sp)
        }
        Row(Modifier.weight(1f).fillMaxWidth()) {
            // the tree: Library, Playlists, Music with its categories
            val treeMod = if (roomy) Modifier.width(150.dp).fillMaxHeight().verticalScroll(rememberScrollState()) else Modifier
            if (roomy) Column(treeMod.padding(top = 6.dp, start = 6.dp, end = 4.dp)) {
                TreeRow(tr("Library", "Kitaplık"), false, 0, bold = true) {}
                TreeRow(tr("Playlists", "Çalma listeleri"), false, 1) {}
                playlists.forEach { n -> TreeRow(n, cat == "pl:$n", 2) { cat = "pl:$n" } }
                TreeRow(tr("Music", "Müzik"), false, 1) {}
                cats.forEach { (k, n) -> TreeRow(n, cat == k, 2) { cat = k } }
                Spacer(Modifier.height(10.dp))
            }
            if (roomy) Box(Modifier.width(1.dp).fillMaxHeight().background(W_LINE))
            Column(Modifier.weight(1f).fillMaxHeight()) {
                // narrow window: the tree is a row of the categories at the top
                if (!roomy) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (cats + playlists.map { "pl:$it" to it }).forEach { (k, n) ->
                        Text(n, color = if (cat == k) Color.White else W_SUB, fontSize = 12.sp, fontWeight = if (cat == k) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.clip(RoundedCornerShape(3.dp)).background(if (cat == k) acc().copy(alpha = .38f) else Color(0x22FFFFFF)).clickable { cat = k }.padding(horizontal = 9.dp, vertical = 4.dp))
                    }
                }
                if (flat.isEmpty()) Text(tr("Nothing here", "Burada bir şey yok"), color = W_SUB, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                LazyColumn(Modifier.fillMaxSize()) {
                    var offset = 0
                    groups.forEach { (name, tracks) ->
                        val start = offset; offset += tracks.size
                        if (name.isNotEmpty()) item(key = "g_$name") {
                            Column(Modifier.fillMaxWidth().padding(top = 8.dp, start = 8.dp, end = 8.dp)) {
                                Text(name, color = acc(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Box(Modifier.fillMaxWidth().padding(top = 2.dp).height(1.dp).background(Color(0x558CC9F2)))
                            }
                        }
                        item(key = "b_$name") {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                                if (cat != "songs" && !cat.startsWith("pl:")) {
                                    val c by produceState<ImageBitmap?>(null, tracks.first().path) { value = albumCover(tracks.first().path) }
                                    Box(Modifier.padding(end = 8.dp, top = 2.dp).size(if (roomy) 76.dp else 56.dp).background(Color(0x33FFFFFF)), contentAlignment = Alignment.Center) {
                                        val b = c
                                        if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else com.umutk.pulse.PIcon("music", Color(0xFF9CD3F5), 26.dp)
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    tracks.forEachIndexed { i, t ->
                                        val on = t.path == curPath
                                        Row(Modifier.fillMaxWidth().background(if (on) acc().copy(alpha = .20f) else Color.Transparent).songClick(t) { onPlay(flat, start + i) }.padding(vertical = 4.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text("${i + 1}", color = W_SUB, fontSize = 11.sp, modifier = Modifier.width(24.dp))
                                            Text(t.displayName(), color = if (on) acc() else Color.White, fontSize = 12.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            if (roomy) Text(t.shownArtist(), color = W_SUB, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(100.dp).padding(horizontal = 4.dp))
                                            if (t.durationSec > 0) Text(len(t.durationSec), color = W_SUB, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TreeRow(text: String, selected: Boolean, depth: Int, bold: Boolean = false, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(2.dp)).background(if (selected) acc().copy(alpha = .38f) else Color.Transparent).clickable(enabled = depth == 2) { onClick() }.padding(start = (depth * 12).dp, top = 3.dp, bottom = 3.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = if (selected) Color.White else if (depth == 2) W_TEXT else W_SUB, fontSize = 12.sp, fontWeight = if (bold || selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The thin progress line and the pill of controls; the same at the foot of both pages. */
@Composable
private fun Transport(
    pos: Int, dur: Int, playing: Boolean, onPrev: () -> Unit, onPlayPause: () -> Unit, onNext: () -> Unit, onStop: () -> Unit, onSeek: (Int) -> Unit,
    shuffleOn: Boolean, repeat: Int, onShuffle: () -> Unit, onRepeat: () -> Unit, lib: Boolean, toggleLib: () -> Unit, hasLib: Boolean, pickTheme: () -> Unit,
) {
    val vctx = androidx.compose.ui.platform.LocalContext.current
    val am = remember { vctx.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager }
    val vmax = remember { am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableFloatStateOf(am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC).toFloat() / vmax) }
    var drag by remember { mutableFloatStateOf(-1f) }
    val frac = if (drag >= 0f) drag else if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
    Column(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 8.dp)) {
        // the progress line: a tap or a slide seeks
        Box(
            Modifier.fillMaxWidth().height(16.dp)
                .pointerInput(dur) { detectTapGestures { o -> if (dur > 0) onSeek((o.x / size.width * dur).toInt().coerceIn(0, dur)) } }
                .pointerInput(dur) {
                    detectHorizontalDragGestures(onDragStart = { o -> drag = (o.x / size.width).coerceIn(0f, 1f) },
                        onDragEnd = { if (dur > 0 && drag >= 0f) onSeek((drag * dur).toInt()); drag = -1f }, onDragCancel = { drag = -1f }) { c, _ -> drag = (c.position.x / size.width).coerceIn(0f, 1f) }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x44FFFFFF)))
            Box(Modifier.fillMaxWidth(frac.coerceAtLeast(0.001f)).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Brush.horizontalGradient(listOf(acc().copy(alpha = .75f), Color.White.copy(alpha = .9f)))))
        }
        // the times under the ends of the line (they took the room the pill needs)
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            Text(mmss(pos), color = W_TEXT, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text(mmss(dur), color = W_TEXT, fontSize = 11.sp, textAlign = TextAlign.End)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // the pill: dark glass with a bright lip on top and a shade below, as the Aero control bar
            BoxWithConstraints(Modifier.weight(1f)) {
            // the volume (the icon and its slider) needs 66 dp more: it is left out of a narrow pill, so the forward key is never squeezed out
            val roomy = maxWidth >= 300.dp
            Row(
                Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(28.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF55616E), Color(0xFF232C36), Color(0xFF0A0F15), Color(0xFF1B232C))))
                    .border(1.dp, Brush.verticalGradient(listOf(Color(0xCCFFFFFF), Color(0x33FFFFFF), Color(0x88000000))), RoundedCornerShape(28.dp)).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundMark(Icons.Rounded.Shuffle, shuffleOn, onShuffle)
                RoundMark(if (repeat == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, repeat != 0, onRepeat)
                // stop, back and forward: the pictures of the Windows 7 pack, the pressed one while the finger holds the key
                PackKey("stop", onStop) {
                    Box(Modifier.size(12.dp).clip(RoundedCornerShape(2.dp)).background(Brush.verticalGradient(listOf(Color(0xFF9AD0FF), Color(0xFF2A78D8)))).border(1.dp, Color(0x88FFFFFF), RoundedCornerShape(2.dp)))
                }
                PackKey("prev", onPrev) { Icon(Icons.Rounded.SkipPrevious, null, tint = Color(0xFFBFE0F8), modifier = Modifier.size(24.dp)) }
                PlayOrb(playing, onPlayPause)
                PackKey("next", onNext) { Icon(Icons.Rounded.SkipNext, null, tint = Color(0xFFBFE0F8), modifier = Modifier.size(24.dp)) }
                if (roomy) Icon(Icons.Rounded.VolumeUp, null, tint = Color(0xFF8CC9F2), modifier = Modifier.size(18.dp))
                // the volume: a thin slider with a round thumb, a tap or a slide sets the phone's media volume
                if (roomy) Box(
                    Modifier.width(48.dp).height(24.dp)
                        .pointerInput(Unit) { detectTapGestures { o -> vol = (o.x / size.width).coerceIn(0f, 1f); am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (vol * vmax).toInt(), 0) } }
                        .pointerInput(Unit) { detectHorizontalDragGestures { c, _ -> vol = (c.position.x / size.width).coerceIn(0f, 1f); am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (vol * vmax).toInt(), 0) } },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x55FFFFFF)))
                    Box(Modifier.fillMaxWidth(vol.coerceAtLeast(0.001f)).height(3.dp).clip(RoundedCornerShape(2.dp)).background(acc()))
                    BoxWithConstraints(Modifier.fillMaxWidth()) { Box(Modifier.padding(start = (maxWidth - 10.dp).coerceAtLeast(0.dp) * (if (vol.isNaN()) 0f else vol.coerceIn(0f, 1f))).size(10.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(Color.White, Color(0xFF9CB8CC))))) }
                }
            }
            }
            // the looks and the switch between the two pages, at the right of the pill
            Box(Modifier.padding(start = 4.dp).size(24.dp).clip(CircleShape).background(Brush.radialGradient(listOf(acc(), Color(0xFF0A1220)))).border(1.dp, Color(0x99FFFFFF), CircleShape).clickable { pickTheme() })
            if (hasLib) Box(Modifier.padding(start = 6.dp).size(26.dp).clip(RoundedCornerShape(4.dp)).background(Color(0x33FFFFFF)).border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(4.dp)).clickable { toggleLib() }, contentAlignment = Alignment.Center) {
                if (lib) com.umutk.pulse.PIcon("play", W_TEXT, 15.dp) else com.umutk.pulse.PIcon("music", W_TEXT, 15.dp)
            }
        }
    }
}

/** The big glass play button of the Aero player: a chrome ring, a deep blue dome that lightens upward, a bright gloss on its upper half, and the white glyph. */
@Composable
private fun PlayOrb(playing: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(56.dp).shadow(12.dp, CircleShape, ambientColor = acc(), spotColor = acc()).clip(CircleShape).clickable { onClick() }, contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val c = center; val r = size.minDimension / 2f
            // the chrome ring
            drawCircle(Brush.verticalGradient(listOf(Color(0xFFF4F8FC), Color(0xFF8793A0), Color(0xFF2B323B), Color(0xFFC9D3DD))), radius = r)
            // the dark gap between the ring and the dome
            drawCircle(Color(0xFF06101C), radius = r * .86f)
            // the dome: bright blue low, deep blue high
            drawCircle(Brush.radialGradient(listOf(Color(0xFF6FC4FF), Color(0xFF1F7FE0), Color(0xFF0A3E94), Color(0xFF041C52)), center = androidx.compose.ui.geometry.Offset(c.x, c.y + r * .45f), radius = r * 1.05f), radius = r * .8f)
            // the gloss over the upper half
            drawOval(Brush.verticalGradient(listOf(Color.White.copy(alpha = .85f), Color.White.copy(alpha = .08f)), startY = c.y - r * .78f, endY = c.y - r * .05f), topLeft = androidx.compose.ui.geometry.Offset(c.x - r * .62f, c.y - r * .78f), size = androidx.compose.ui.geometry.Size(r * 1.24f, r * .78f))
            // a thin bright lip at the dome's lower edge
            drawArc(Color.White.copy(alpha = .45f), startAngle = 30f, sweepAngle = 120f, useCenter = false, topLeft = androidx.compose.ui.geometry.Offset(c.x - r * .72f, c.y - r * .72f), size = androidx.compose.ui.geometry.Size(r * 1.44f, r * 1.44f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = r * .05f))
        }
        Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(30.dp))
    }
}

/** The small round buttons at the left of the pill (shuffle, repeat): glass discs, lit with the look's colour when on. */
@Composable
private fun RoundMark(icon: androidx.compose.ui.graphics.vector.ImageVector, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(26.dp).clip(CircleShape)
            .background(if (on) Brush.verticalGradient(listOf(acc().copy(alpha = .9f), acc().copy(alpha = .35f))) else Brush.verticalGradient(listOf(Color(0xFF59687A), Color(0xFF1C2631))))
            .border(1.dp, Color(0x88FFFFFF), CircleShape).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
}

/** Back and forward: just the light glyph on the glass of the pill, with a soft glow. */
@Composable
private fun WmpFlat(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(Modifier.size(width = 34.dp, height = 34.dp).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color(0xFFBFE0F8), modifier = Modifier.size(24.dp))
    }
}

/**
 * A transport key drawn with the picture of the Windows 7 pack under [key] (assets/icons/win7), and the one of [key]_down while it is held; [fallback] draws it when the pack has none.
 */
@Composable
private fun PackKey(key: String, onClick: () -> Unit, fallback: @Composable () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val down by src.collectIsPressedAsState()
    val normal = com.umutk.pulse.features.ThemeIcons.bitmap(ctx, "win7", key)
    val pic = (if (down) com.umutk.pulse.features.ThemeIcons.bitmap(ctx, "win7", key + "_down") else null) ?: normal
    Box(Modifier.size(width = 34.dp, height = 34.dp).clickable(interactionSource = src, indication = null) { onClick() }, contentAlignment = Alignment.Center) {
        if (pic != null) androidx.compose.foundation.Image(pic, null, Modifier.size(30.dp)) else fallback()
    }
}

/** The little list mark (three lines in a frame) beside "Show list". */
@Composable
private fun ListMark() {
    Column(Modifier.size(width = 15.dp, height = 16.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF3B8FE0)).padding(horizontal = 3.dp, vertical = 3.dp), verticalArrangement = Arrangement.SpaceEvenly) {
        repeat(3) { Box(Modifier.fillMaxWidth().height(1.5.dp).background(Color.White)) }
    }
}

private fun mmss(ms: Int) = "%d:%02d".format(ms / 60000, ms / 1000 % 60)
private fun len(sec: Int) = "%d:%02d".format(sec / 60, sec % 60)


/** The ground of the Windows 11 player: the window's own blurred desktop shows through a dark tint (Mica), and the cover glows softly behind it; Windows 10 is flat dark. */
@Composable
private fun FluentBackdrop(mica: Boolean, cover: ImageBitmap?) {
    Box(Modifier.fillMaxSize().background(if (mica) Color(0x8C101826) else Color(0xFF1B1B1F))) {
        if (cover != null) com.umutk.pulse.features.SoftArt(cover, 60.dp, Modifier.fillMaxSize(), alpha = if (mica) .28f else .18f)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x22FFFFFF), Color.Transparent, Color(0x55000000)))))
    }
}

/** The controls of the Windows 11 player: no glass pill, a thin progress line and flat Fluent buttons around one round play button in the system blue. */
@Composable
private fun FluentTransport(
    pos: Int, dur: Int, playing: Boolean, onPrev: () -> Unit, onPlayPause: () -> Unit, onNext: () -> Unit, onSeek: (Int) -> Unit,
    shuffleOn: Boolean, repeat: Int, onShuffle: () -> Unit, onRepeat: () -> Unit, lib: Boolean, toggleLib: () -> Unit, hasLib: Boolean,
) {
    val vctx = androidx.compose.ui.platform.LocalContext.current
    val am = remember { vctx.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager }
    val vmax = remember { am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableFloatStateOf(am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC).toFloat() / vmax) }
    var drag by remember { mutableFloatStateOf(-1f) }
    val frac = if (drag >= 0f) drag else if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
    val blue = acc()
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(mmss(pos), color = W_SUB, fontSize = 11.sp, modifier = Modifier.width(38.dp))
            Box(
                Modifier.weight(1f).height(20.dp)
                    .pointerInput(dur) { detectTapGestures { o -> if (dur > 0) onSeek((o.x / size.width * dur).toInt().coerceIn(0, dur)) } }
                    .pointerInput(dur) {
                        detectHorizontalDragGestures(onDragStart = { o -> drag = (o.x / size.width).coerceIn(0f, 1f) },
                            onDragEnd = { if (dur > 0 && drag >= 0f) onSeek((drag * dur).toInt()); drag = -1f }, onDragCancel = { drag = -1f }) { c, _ -> drag = (c.position.x / size.width).coerceIn(0f, 1f) }
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x40FFFFFF)))
                Box(Modifier.fillMaxWidth(frac.coerceAtLeast(0.001f)).height(3.dp).clip(RoundedCornerShape(2.dp)).background(blue))
                BoxWithConstraints(Modifier.fillMaxWidth()) { Box(Modifier.padding(start = (maxWidth - 12.dp).coerceAtLeast(0.dp) * (if (frac.isNaN()) 0f else frac.coerceIn(0f, 1f))).size(12.dp).clip(CircleShape).background(Color.White)) }
            }
            Text(mmss(dur), color = W_SUB, fontSize = 11.sp, modifier = Modifier.width(38.dp), textAlign = TextAlign.End)
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            // the volume at the left
            Row(Modifier.width(92.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VolumeUp, null, tint = W_SUB, modifier = Modifier.size(18.dp))
                Box(
                    Modifier.weight(1f).height(24.dp).padding(start = 4.dp)
                        .pointerInput(Unit) { detectTapGestures { o -> vol = (o.x / size.width).coerceIn(0f, 1f); am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (vol * vmax).toInt(), 0) } }
                        .pointerInput(Unit) { detectHorizontalDragGestures { c, _ -> vol = (c.position.x / size.width).coerceIn(0f, 1f); am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (vol * vmax).toInt(), 0) } },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x40FFFFFF)))
                    Box(Modifier.fillMaxWidth(vol.coerceAtLeast(0.001f)).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFE6E6E6)))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FluentBtn(Icons.Rounded.Shuffle, if (shuffleOn) blue else Color(0xFFE6E6E6), onShuffle)
                FluentBtn(Icons.Rounded.SkipPrevious, Color.White, onPrev)
                Box(Modifier.size(46.dp).clip(CircleShape).background(blue).clickable { onPlayPause() }, contentAlignment = Alignment.Center) {
                    Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color(0xFF0B1220), modifier = Modifier.size(28.dp))
                }
                FluentBtn(Icons.Rounded.SkipNext, Color.White, onNext)
                FluentBtn(if (repeat == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, if (repeat != 0) blue else Color(0xFFE6E6E6), onRepeat)
            }
            // the switch between Now playing and the Library
            Box(Modifier.width(92.dp), contentAlignment = Alignment.CenterEnd) {
                if (hasLib) Box(Modifier.size(34.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x22FFFFFF)).clickable { toggleLib() }, contentAlignment = Alignment.Center) {
                    com.umutk.pulse.extras.gamehub.FluentIcon(if (lib) "play" else "music", Color(0xFFE6E6E6), 18.dp)
                }
            }
        }
    }
}

@Composable
private fun FluentBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, onClick: () -> Unit) {
    Box(Modifier.size(36.dp).clip(CircleShape).clickable { onClick() }, contentAlignment = Alignment.Center) { Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp)) }
}
