package com.umutk.pulse.extras.music.stats

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Calendar

/** One year of listening, read from the play log (only what really played; play counts are the songs heard for 30 seconds or more). */
class YearRecap(
    val year: Int, val minutes: Long, val plays: Int, val songsHeard: Int,
    val artists: List<Pair<String, Long>>, val songs: List<Triple<String, String, Int>>, val songPaths: List<String>,
    val album: Triple<String, String, Long>?, val albumPath: String?, val genres: List<Pair<String, Long>>, val years: List<Int>,
)

/** The years the log has notes for, newest first. */
private fun yearsOf(e: List<PlayLog.Entry>): List<Int> {
    val cal = Calendar.getInstance()
    return e.map { cal.timeInMillis = it.t; cal.get(Calendar.YEAR) }.distinct().sortedDescending()
}

/** Builds the recap of [year] (null: this year, or the last year with notes when this one has none). */
fun makeYearRecap(c: Context, year: Int?): YearRecap {
    val all = PlayLog.all(c)
    val years = yearsOf(all)
    val now = Calendar.getInstance().get(Calendar.YEAR)
    val y = year ?: (if (now in years || years.isEmpty()) now else years.first())
    val cal = Calendar.getInstance()
    val e = all.filter { cal.timeInMillis = it.t; cal.get(Calendar.YEAR) == y }
    val counted = e.filter { it.counted }
    val byPath = com.umutk.pulse.extras.music.MusicLibrary.tracks.value.associateBy { it.path }
    val artists = e.filter { it.artist.isNotBlank() && !it.artist.equals("<unknown>", true) }.groupBy { it.artist }
        .mapValues { it.value.sumOf { x -> x.ms } }.toList().sortedByDescending { it.second }.take(5)
    val songGroups = counted.groupBy { it.path }.entries.sortedByDescending { it.value.size }.take(5)
    val songs = songGroups.map { (_, l) -> Triple(l.first().title, l.first().artist, l.size) }
    // the album comes from the song's tags in the library (the log keeps title and artist only); a song no longer in the library is left out of it
    val albums = HashMap<String, Long>(); val albumArtist = HashMap<String, String>(); val albumPath = HashMap<String, String>()
    val genres = HashMap<String, Long>()
    e.forEach { x ->
        val t = byPath[x.path] ?: return@forEach
        t.album?.trim()?.takeIf { it.isNotEmpty() && !it.equals("<unknown>", true) && it.lowercase() !in com.umutk.pulse.extras.music.FOLDER_ALBUMS }?.let { a ->
            albums[a] = (albums[a] ?: 0L) + x.ms
            if (a !in albumArtist) albumArtist[a] = t.artist.orEmpty()
            if (a !in albumPath) albumPath[a] = t.path
        }
        // a genre that says nothing ("Music", "Other") is left out; the real one is looked up online
        t.genre?.trim()?.takeIf { it.isNotEmpty() && !com.umutk.pulse.extras.music.isVagueGenre(it) }?.let { g -> genres[g] = (genres[g] ?: 0L) + x.ms }
    }
    val topAlbum = albums.maxByOrNull { it.value }?.let { Triple(it.key, albumArtist[it.key].orEmpty(), it.value) }
    return YearRecap(y, e.sumOf { it.ms } / 60_000L, counted.size, counted.map { it.path }.distinct().size, artists, songs, songGroups.map { it.key },
        topAlbum, topAlbum?.let { albumPath[it.first] }, genres.toList().sortedByDescending { it.second }.take(3), years.ifEmpty { listOf(y) })
}

/** The colours of the story pages: each look has its own set (Windows 10 stays flat, AMOLED keeps a pure black ground with lit shapes). */
private class StoryPalette(val pages: List<List<Color>>, val flat: Boolean, val black: Boolean, val ink: Color = Color.White)

private fun paletteOf(id: String): StoryPalette = when (id) {
    "win95" -> StoryPalette(listOf(listOf(Color(0xFF000080), Color(0xFF1084D0)), listOf(Color(0xFF008080), Color(0xFF004040)), listOf(Color(0xFF800080), Color(0xFF000080)),
        listOf(Color(0xFF008000), Color(0xFF004000)), listOf(Color(0xFF808000), Color(0xFF404000)), listOf(Color(0xFF800000), Color(0xFF400000)), listOf(Color(0xFF000080), Color(0xFF008080))), false, false)
    "xp" -> StoryPalette(listOf(listOf(Color(0xFF0A246A), Color(0xFF3A6EA5)), listOf(Color(0xFF2B9348), Color(0xFF0B5D1E)), listOf(Color(0xFF245EDC), Color(0xFF0B2E86)),
        listOf(Color(0xFFE07A1F), Color(0xFF8C3A00)), listOf(Color(0xFF3D95FF), Color(0xFF1046A8)), listOf(Color(0xFF6CA62C), Color(0xFF2E5E0E)), listOf(Color(0xFF0A246A), Color(0xFF6CA62C))), false, false)
    "win7" -> StoryPalette(listOf(listOf(Color(0xFF1C4E80), Color(0xFF5FA8D3)), listOf(Color(0xFF0F3057), Color(0xFF00587A)), listOf(Color(0xFF2E1A47), Color(0xFF4A6FA5)),
        listOf(Color(0xFF00587A), Color(0xFF008891)), listOf(Color(0xFF1B262C), Color(0xFF0F4C75)), listOf(Color(0xFF3282B8), Color(0xFF1B262C)), listOf(Color(0xFF1C4E80), Color(0xFF00A8CC))), false, false)
    "win10" -> StoryPalette(listOf(listOf(Color(0xFF0078D7)), listOf(Color(0xFF881798)), listOf(Color(0xFFE81123)), listOf(Color(0xFF107C10)), listOf(Color(0xFFCA5010)),
        listOf(Color(0xFF004E8C)), listOf(Color(0xFF0078D7))), true, false)
    "amoled" -> StoryPalette(listOf(listOf(Color(0xFF7C4DFF), Color(0xFF00E5FF)), listOf(Color(0xFFFF4081), Color(0xFFFFAB40)), listOf(Color(0xFF00E676), Color(0xFF00B0FF)),
        listOf(Color(0xFFFFD740), Color(0xFFFF6E40)), listOf(Color(0xFFE040FB), Color(0xFF536DFE)), listOf(Color(0xFF64FFDA), Color(0xFF69F0AE)), listOf(Color(0xFF7C4DFF), Color(0xFFFF4081))), false, true)
    else -> StoryPalette(listOf(listOf(Color(0xFF3A1C71), Color(0xFFD76D77), Color(0xFFFFAF7B)), listOf(Color(0xFF0F2027), Color(0xFF2C5364), Color(0xFF00B4DB)),
        listOf(Color(0xFF42275A), Color(0xFF734B6D), Color(0xFFE96443)), listOf(Color(0xFF134E5E), Color(0xFF71B280)), listOf(Color(0xFF1A2A6C), Color(0xFFB21F1F), Color(0xFFFDBB2D)),
        listOf(Color(0xFF200122), Color(0xFF6F0000), Color(0xFFDA4453)), listOf(Color(0xFF0F0C29), Color(0xFF302B63), Color(0xFF24243E))), false, false)
}

private const val PAGES = 7
private const val PAGE_MS = 6500

/**
 * The year in music as a set of story pages that play one after the other: the year, the minutes, the top artists, the top songs, the top album, the top genre
 * and a closing card. A bar per page fills at the top; a touch on the left or right part goes back or on, holding pauses. Every page comes in with its own motion.
 */
@Composable
fun YearRecapStory(back: () -> Unit) {
    val ctx = LocalContext.current
    BackHandler { back() }
    var year by remember { mutableStateOf<Int?>(null) }
    var data by remember { mutableStateOf<YearRecap?>(null) }
    LaunchedEffect(year) { data = withContext(Dispatchers.Default) { makeYearRecap(ctx, year) } }
    // a new art style every time the story opens (the look decides what is allowed: Windows 10 flat, AMOLED black)
    val art = remember { pickArt(ctx, T.id) }
    // the songs without a real genre get theirs from the net in the background (the next opening counts them)
    LaunchedEffect(Unit) { com.umutk.pulse.extras.music.OnlineTags.backfill(ctx, com.umutk.pulse.extras.music.MusicLibrary.tracks.value) }
    val ink = art.ink
    val r = data ?: run { Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) { Text("…", color = Color.White, fontSize = 28.sp) }; return }
    var page by remember(r) { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }
    val progress = remember(r, page) { Animatable(0f) }
    LaunchedEffect(r, page, paused) {
        if (paused) return@LaunchedEffect
        progress.animateTo(1f, tween(((1f - progress.value) * PAGE_MS).toInt().coerceAtLeast(1), easing = LinearEasing))
        if (page < PAGES - 1) page++
    }
    // the ground slowly drifts, so a page is never a still picture
    val drift by rememberInfiniteTransition(label = "drift").animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse), label = "d")
    Box(Modifier.fillMaxSize().background(art.ground).pointerInput(r) {
        detectTapGestures(
            onPress = { paused = true; tryAwaitRelease(); paused = false },
            onTap = { o -> if (o.x < size.width * .3f) { if (page > 0) page-- } else if (page < PAGES - 1) page++ else back() },
        )
    }) {
        ArtGround(art, drift)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(PAGES) { i ->
                    Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(ink.copy(alpha = .3f))) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(when { i < page -> 1f; i == page -> progress.value; else -> 0f }).background(ink))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Your year in music", "Müzikle geçen yılın") + " · ${r.year}", color = ink.copy(alpha = .85f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f).padding(start = 8.dp))
                if (r.years.size > 1) r.years.take(4).forEach { y ->
                    Text("$y", color = if (y == r.year) Color.Black else ink, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 4.dp).clip(RoundedCornerShape(10.dp)).background(if (y == r.year) ink else ink.copy(alpha = .15f))
                            .clickable { year = y }.padding(horizontal = 8.dp, vertical = 3.dp))
                }
                Box(Modifier.size(44.dp).clickable { back() }, contentAlignment = Alignment.Center) { PIcon("close", ink, 22.dp) }
            }
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = if (art.style == ArtStyle.POSTER) 30.dp else 24.dp, vertical = 12.dp)) { StoryPage(r, page, art, drift) }
        }
    }
}

/** A line that rises and fades in [delayMs] after its page opens. */
@Composable
private fun Rise(page: Int, delayMs: Int, content: @Composable () -> Unit) {
    val a = remember(page) { Animatable(0f) }
    LaunchedEffect(page) { delay(delayMs.toLong()); a.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
    Box(Modifier.graphicsLayer { alpha = a.value; translationY = (1f - a.value) * 60.dp.toPx(); scaleX = .92f + .08f * a.value; scaleY = scaleX }) { content() }
}

@Composable
private fun Cover(path: String?, size: androidx.compose.ui.unit.Dp, page: Int) {
    val ctx = LocalContext.current
    val t = remember(path) { path?.let { p -> com.umutk.pulse.extras.music.MusicLibrary.tracks.value.firstOrNull { it.path == p } } }
    val img by produceState<ImageBitmap?>(null, t) { value = t?.let { withContext(Dispatchers.IO) { runCatching { com.umutk.pulse.extras.music.trackArt(ctx, it) }.getOrNull() } } }
    val spin = remember(page) { Animatable(-12f) }
    LaunchedEffect(page) { spin.animateTo(0f, tween(900, easing = FastOutSlowInEasing)) }
    Box(Modifier.size(size).graphicsLayer { rotationZ = spin.value }.clip(RoundedCornerShape(size / 10)).background(Color.White.copy(alpha = .15f)), contentAlignment = Alignment.Center) {
        val i = img
        if (i != null) Image(i, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else PIcon("music", Color.White, size / 2)
    }
}

@Composable
private fun StoryPage(r: YearRecap, page: Int, art: Art, drift: Float) {
    val ink = art.ink
    val sub = ink.copy(alpha = .75f)
    // the closing page and the styled pages are drawn in the art's own form
    if (page == PAGES - 1) { ArtSummary(r, art, page, drift); return }
    if (page == 2 && art.style == ArtStyle.CARD) {
        val top = r.artists.firstOrNull()
        val share = if (r.minutes > 0 && top != null) "%${(top.second / 60_000f / r.minutes * 100f).let { if (it < 10f) "%.1f".format(it) else "%.0f".format(it) }}" else "—"
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            ArtTradingCard(art, page, drift, artistPath(r, top?.first), top?.first ?: "—", tr("Your top artist", "En çok dinlediğin sanatçı"), "#1 " + tr("ARTIST", "SANATÇI") + " · ${r.year}",
                listOf(tr("Minutes", "Dakika") to "${(top?.second ?: 0L) / 60_000L}", tr("Of your year", "Yılının") to share))
            ArtFoot(art)
        }
        return
    }
    if (page == 2 && art.style == ArtStyle.POSTER) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ArtCover(artistPath(r, r.artists.firstOrNull()?.first), 220.dp, page, RoundedCornerShape(2.dp)) }
            Spacer(Modifier.height(22.dp))
            ArtNumbered(art, tr("Top artists", "En çok dinlediğin sanatçılar"), r.artists.map { it.first }, big = true)
            ArtFoot(art)
        }
        return
    }
    if (page == 3 && (art.style.gridSummary || art.style == ArtStyle.COLLAGE)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            Text(tr("Your top songs", "En çok dinlediğin şarkılar"), color = art.accent, fontSize = 24.sp, fontWeight = FontWeight.Black)
            ArtCollage(r.songPaths.take(5), page, 260.dp)
            Spacer(Modifier.height(14.dp))
            ArtNumbered(art, tr("Plays", "Çalma"), r.songs.map { "${it.first}  ·  ${it.third}" })
            ArtFoot(art)
        }
        return
    }
    // liquid: the colour runs over the top, so the words sit in the lower half
    Column(Modifier.fillMaxSize(), verticalArrangement = if (art.style == ArtStyle.LIQUID) Arrangement.Bottom else Arrangement.Center) {
        when (page) {
            0 -> {
                Rise(page, 0) { Text("${r.year}", color = ink, fontSize = 96.sp, fontWeight = FontWeight.Black, lineHeight = 96.sp) }
                Rise(page, 250) { Text(tr("Your year in music", "Müzikle geçen yılın"), color = ink, fontSize = 34.sp, fontWeight = FontWeight.Bold, lineHeight = 38.sp) }
                Rise(page, 550) {
                    Text(if (r.minutes == 0L) tr("Nothing noted for this year yet: every song you listen to from now on is counted here.", "Bu yıl için henüz kayıt yok: bundan sonra dinlediğin her şarkı burada sayılır.")
                        else tr("${r.songsHeard} different songs. Here is how it sounded.", "${r.songsHeard} farklı şarkı. İşte yılın sesi."), color = sub, fontSize = 17.sp, modifier = Modifier.padding(top = 14.dp))
                }
            }
            1 -> {
                val count = remember(page) { Animatable(0f) }
                LaunchedEffect(page) { delay(300); count.animateTo(1f, tween(1800, easing = FastOutSlowInEasing)) }
                Rise(page, 0) { Text(tr("You listened for", "Şu kadar dinledin"), color = sub, fontSize = 20.sp) }
                Text("%,d".format((r.minutes * count.value).toLong()), color = ink, fontSize = 92.sp, fontWeight = FontWeight.Black, lineHeight = 96.sp)
                Rise(page, 600) { Text(tr("minutes", "dakika") + if (r.minutes >= 60) "  ·  ${r.minutes / 60} " + tr("hours", "saat") else "", color = ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold) }
                Rise(page, 900) { Text(tr("${r.plays} plays", "${r.plays} dinleme") + (if (r.minutes > 0) "  ·  " + tr("about ${r.minutes / 365} min a day", "günde yaklaşık ${r.minutes / 365} dk") else ""), color = sub, fontSize = 15.sp, modifier = Modifier.padding(top = 10.dp)) }
            }
            2 -> {
                Rise(page, 0) { Text(tr("Top artists", "En çok dinlediğin sanatçılar"), color = sub, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                if (r.artists.isEmpty()) Rise(page, 200) { Text("—", color = ink, fontSize = 40.sp) }
                val top = r.artists.firstOrNull()?.second?.coerceAtLeast(1L) ?: 1L
                r.artists.forEachIndexed { i, (name, ms) ->
                    Rise(page, 200 + i * 180) {
                        Column(Modifier.padding(top = 14.dp)) {
                            Text("${i + 1}. $name", color = ink, fontSize = if (i == 0) 36.sp else 22.sp, fontWeight = if (i == 0) FontWeight.Black else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Box(Modifier.padding(top = 4.dp).fillMaxWidth(ms / top.toFloat()).height(6.dp).clip(RoundedCornerShape(3.dp)).background(ink.copy(alpha = if (i == 0) 1f else .5f)))
                            Text("${ms / 60_000L} " + tr("min", "dk"), color = sub, fontSize = 12.sp)
                        }
                    }
                }
            }
            3 -> {
                Rise(page, 0) { Text(tr("Top songs", "En çok dinlediğin şarkılar"), color = sub, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                if (r.songs.isEmpty()) Rise(page, 200) { Text("—", color = ink, fontSize = 40.sp) }
                r.songs.forEachIndexed { i, (title, artist, n) ->
                    Rise(page, 200 + i * 180) {
                        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Cover(r.songPaths.getOrNull(i), if (i == 0) 72.dp else 48.dp, page)
                            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                                Text(title, color = ink, fontSize = if (i == 0) 24.sp else 18.sp, fontWeight = if (i == 0) FontWeight.Black else FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(listOf(artist, "$n " + tr("plays", "dinleme")).filter { it.isNotBlank() }.joinToString("  ·  "), color = sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            4 -> {
                Rise(page, 0) { Text(tr("Album of the year", "Yılın albümü"), color = sub, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                val a = r.album
                if (a == null) Rise(page, 200) { Text("—", color = ink, fontSize = 40.sp) }
                else {
                    Spacer(Modifier.height(18.dp))
                    Rise(page, 150) { Cover(r.albumPath, 220.dp, page) }
                    Rise(page, 500) { Text(a.first, color = ink, fontSize = 30.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 18.dp)) }
                    Rise(page, 700) { Text(listOf(a.second, "${a.third / 60_000L} " + tr("min", "dk")).filter { it.isNotBlank() }.joinToString("  ·  "), color = sub, fontSize = 15.sp) }
                }
            }
            5 -> {
                Rise(page, 0) { Text(tr("Your sound", "Senin tarzın"), color = sub, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                val g = r.genres.firstOrNull()
                Rise(page, 250) { Text(g?.first?.replaceFirstChar { it.uppercase() } ?: "—", color = ink, fontSize = 60.sp, fontWeight = FontWeight.Black, lineHeight = 64.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                if (g == null) Rise(page, 500) { Text(tr("The songs carry no genre tags yet.", "Şarkılarda henüz tür etiketi yok."), color = sub, fontSize = 15.sp) }
                r.genres.drop(1).forEachIndexed { i, (name, ms) ->
                    Rise(page, 500 + i * 200) { Text("${i + 2}. ${name.replaceFirstChar { it.uppercase() }}  ·  ${ms / 60_000L} " + tr("min", "dk"), color = sub, fontSize = 18.sp, modifier = Modifier.padding(top = 8.dp)) }
                }
            }
            else -> {
                Rise(page, 0) { Text("${r.year}", color = sub, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                Rise(page, 150) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.Black.copy(alpha = .28f)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SummaryRow(tr("Minutes", "Dakika"), "%,d".format(r.minutes), ink)
                        SummaryRow(tr("Top artist", "Bir numaralı sanatçı"), r.artists.firstOrNull()?.first ?: "—", ink)
                        SummaryRow(tr("Top song", "Bir numaralı şarkı"), r.songs.firstOrNull()?.first ?: "—", ink)
                        SummaryRow(tr("Top album", "Bir numaralı albüm"), r.album?.first ?: "—", ink)
                        SummaryRow(tr("Top genre", "Bir numaralı tür"), r.genres.firstOrNull()?.first?.replaceFirstChar { it.uppercase() } ?: "—", ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(name: String, value: String, ink: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, color = ink.copy(alpha = .7f), fontSize = 13.sp, modifier = Modifier.width(130.dp))
        Text(value, color = ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    }
}
