package com.umutk.pulse.extras.music.looks

import com.umutk.pulse.extras.music.songClick
import com.umutk.pulse.extras.music.FOLDER_ALBUMS
import com.umutk.pulse.extras.music.foldHas
import com.umutk.pulse.extras.music.shownArtist
import com.umutk.pulse.extras.music.MusicLevels

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.IntOffset
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import com.umutk.pulse.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PSlider
import com.umutk.pulse.T
import com.umutk.pulse.extras.music.CoverCarousel
import com.umutk.pulse.extras.music.RecommendationHome
import com.umutk.pulse.extras.music.MusicPlayerEngine
import com.umutk.pulse.extras.music.Track
import com.umutk.pulse.extras.music.neighbourCovers
import com.umutk.pulse.extras.music.rememberTrackArt
import com.umutk.pulse.extras.music.trackArt
import com.umutk.pulse.onAccent
import com.umutk.pulse.tr
import kotlinx.coroutines.delay

private val PBG = Color(0xFF0B0B0F)
private val PANEL = Color(0xFF1A1A22)
private val TXT = Color(0xFFF2F2F7)
private val SUB = Color(0xFFA0A0B0)
private fun Track.name() = title?.takeIf { it.isNotBlank() } ?: path.substringAfterLast('/').substringBeforeLast('.')
private fun Track.shown() = com.umutk.pulse.extras.music.shownTitle(name())
private fun Track.artistName() = shownArtist()
private fun Track.folder() = path.substringBeforeLast('/', "")
// a song with no album tag: its folder's name, unless that is a general folder ("Audio", "Music", "Download" ...), which is no album
private fun Track.albumName() = com.umutk.pulse.extras.music.AlbumIndex.label(this)
    ?: folder().substringAfterLast('/').takeIf { it.isNotEmpty() && it.trim().lowercase() !in FOLDER_ALBUMS } ?: tr("Unknown album", "Bilinmeyen albüm")
private fun fmt(ms: Int): String { val s = ms / 1000; return "%d:%02d".format(s / 60, s % 60) }

/** Cover colour: 4-means on a 24x24 copy, the biggest reasonably saturated, not too dark or bright cluster wins. */
internal fun coverColor(bm: ImageBitmap, fallback: Color): Color = runCatching {
    var src = bm.asAndroidBitmap()
    if (android.os.Build.VERSION.SDK_INT >= 26 && src.config == Bitmap.Config.HARDWARE) src = src.copy(Bitmap.Config.ARGB_8888, false)
    val px = IntArray(24 * 24).also { Bitmap.createScaledBitmap(src, 24, 24, true).getPixels(it, 0, 24, 0, 0, 24, 24) }
    val k = 4
    val cen = Array(k) { px[it * px.size / k].let { c -> floatArrayOf(android.graphics.Color.red(c).toFloat(), android.graphics.Color.green(c).toFloat(), android.graphics.Color.blue(c).toFloat()) } }
    val owner = IntArray(px.size)
    repeat(6) {
        px.forEachIndexed { i, c ->
            owner[i] = (0 until k).minByOrNull { j ->
                val dr = android.graphics.Color.red(c) - cen[j][0]; val dg = android.graphics.Color.green(c) - cen[j][1]; val db = android.graphics.Color.blue(c) - cen[j][2]
                dr * dr + dg * dg + db * db
            }!!
        }
        for (j in 0 until k) {
            val m = px.indices.filter { owner[it] == j }; if (m.isEmpty()) continue
            cen[j][0] = m.map { android.graphics.Color.red(px[it]) }.average().toFloat()
            cen[j][1] = m.map { android.graphics.Color.green(px[it]) }.average().toFloat()
            cen[j][2] = m.map { android.graphics.Color.blue(px[it]) }.average().toFloat()
        }
    }
    val hsv = FloatArray(3)
    val best = (0 until k).maxByOrNull { j ->
        val n = owner.count { it == j }
        android.graphics.Color.RGBToHSV(cen[j][0].toInt(), cen[j][1].toInt(), cen[j][2].toInt(), hsv)
        if (hsv[2] < .2f || hsv[2] > .95f) 0f else n * (.25f + hsv[1])
    }!!
    Color(cen[best][0].toInt(), cen[best][1].toInt(), cen[best][2].toInt())
}.getOrDefault(fallback)

@Composable
private fun Art(t: Track?, size: androidx.compose.ui.unit.Dp?, tint: Color, modifier: Modifier = Modifier) {
    val bm = rememberTrackArt(t)
    val m = (if (size != null) modifier.size(size) else modifier).clip(RoundedCornerShape(if (size != null && size < 80.dp) 12.dp else 32.dp))
    if (bm != null) Image(bm, null, m, contentScale = ContentScale.Crop)
    else Box(m.background(tint.copy(alpha = .18f)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.MusicNote, null, tint = tint, modifier = Modifier.fillMaxSize(.45f)) }
}

/** Three bars that bounce while the current track plays and rest low when it is paused. */
@Composable
private fun PlayingBars(color: Color, playing: Boolean) {
    // the bars only move while playing, and their height is set while drawing (a layer's scale): the list row does not lay out again every frame
    val inf = if (playing) rememberInfiniteTransition(label = "bars") else null
    Row(Modifier.padding(horizontal = 6.dp).size(width = 18.dp, height = 16.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        listOf(380, 520, 450).forEachIndexed { i, ms ->
            val h = inf?.animateFloat(.25f, 1f, infiniteRepeatable(tween(ms, easing = LinearEasing), RepeatMode.Reverse), label = "bar$i")
            Box(Modifier.width(4.dp).fillMaxHeight().graphicsLayer { scaleY = h?.value ?: .25f; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 1f) }.background(color, RoundedCornerShape(1.dp)))
        }
    }
}

private class Lists(val ctx: android.content.Context) {
    private val sp = ctx.getSharedPreferences("pulse_mp_playlists", 0)
    fun all(): Map<String, List<String>> = sp.all.mapValues { (it.value as? String).orEmpty().split('\n').filter { p -> p.isNotEmpty() } }
    fun save(name: String, paths: List<String>) = sp.edit().putString(name, paths.joinToString("\n")).apply()
    fun delete(name: String) = sp.edit().remove(name).apply()
}

/** The songs to come: a song is taken by its lines at the right and put anywhere else, the list running on under it at the edges. */
@Composable
private fun QueuePanel(queue: List<Track>, current: Int, accent: Color, modifier: Modifier, play: (Int) -> Unit, move: (Int, Int) -> Unit, remove: (Int) -> Unit) {
    var rows by remember(queue) { mutableStateOf(queue.mapIndexed { i, t -> i to t }) }
    val ls = rememberLazyListState((current - 2).coerceAtLeast(0))
    var held by remember { mutableIntStateOf(-1) }; var from by remember { mutableIntStateOf(-1) }; var off by remember { mutableFloatStateOf(0f) }
    val put by androidx.compose.runtime.rememberUpdatedState(move)
    Box(modifier) {
        LazyColumn(Modifier.fillMaxSize(), ls) {
            itemsIndexed(rows, key = { _, r -> "${r.first}${r.second.path}" }) { i, (n, t) ->
                val up = i == held
                Row(Modifier.fillMaxWidth().then(if (up) Modifier.zIndex(1f).graphicsLayer { translationY = off }.clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = .22f)) else Modifier).songClick(t) { play(n) }.padding(start = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(t.shown(), color = if (n == current) accent else TXT, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.Close, null, tint = SUB, modifier = Modifier.clickable { remove(n) }.padding(6.dp))
                    Icon(Icons.Rounded.DragHandle, null, tint = SUB, modifier = Modifier.padding(6.dp))
                }
            }
        }
        // the strip over the lines: the finger that takes a song stays the same one while the rows change places under it
        fun drop() { val a = from; val b = held; held = -1; from = -1; off = 0f; if (a >= 0 && b >= 0 && a != b) put(a, b) }
        Box(Modifier.align(Alignment.CenterEnd).width(42.dp).fillMaxHeight().pointerInput(queue) {
            detectVerticalDragGestures(onDragStart = { p -> held = ls.layoutInfo.visibleItemsInfo.firstOrNull { p.y.toInt() in it.offset..(it.offset + it.size) }?.index ?: -1; from = held; off = 0f }, onDragEnd = { drop() }, onDragCancel = { drop() }) { c, d ->
                c.consume(); val h = ls.layoutInfo.visibleItemsInfo.firstOrNull { it.index == held }?.size ?: return@detectVerticalDragGestures
                off += d; if (c.position.y < h && d <= 0f) off += ls.dispatchRawDelta(-h * .25f) else if (c.position.y > size.height - h && d >= 0f) off += ls.dispatchRawDelta(h * .25f)
                while (off > h / 2 && held < rows.lastIndex) { rows = rows.toMutableList().apply { add(held + 1, removeAt(held)) }; held++; off -= h }
                while (off < -h / 2 && held > 0) { rows = rows.toMutableList().apply { add(held - 1, removeAt(held)) }; held--; off += h }
            }
        })
    }
}

/** A round top-bar button; [label] shows beside it (minutes left on the sleep timer). */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun TopAction(icon: androidx.compose.ui.graphics.vector.ImageVector, on: Boolean, accent: Color, label: String? = null, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    Row(Modifier.padding(start = 4.dp).clip(RoundedCornerShape(50)).background(if (on) accent.copy(alpha = .22f) else Color.Transparent).combinedClickable(onLongClick = onLong, onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (on) accent else TXT, modifier = Modifier.size(22.dp))
        if (label != null) { Spacer(Modifier.width(4.dp)); Text(label, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
    }
}

/** Live level bars from the audio that is playing; they fall flat when it pauses. */
@Composable
private fun LevelBars(playing: Boolean, color: Color, modifier: Modifier = Modifier) {
    var levels by remember { mutableStateOf(List(MusicLevels.BANDS) { 0f }) }
    // the bars jump up with the sound and slide back down by themselves: after the sound stops they sink for a moment (they do not fall flat at once)
    LaunchedEffect(playing) {
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { t ->
                if (t - last >= 16_000_000L) {
                    last = t
                    val src = if (playing) MusicLevels.snapshot() else List(MusicLevels.BANDS) { 0f }
                    levels = List(MusicLevels.BANDS) { i -> val o = levels.getOrElse(i) { 0f }; val v = src[i]; if (v > o) o + (v - o) * .6f else o * .93f }
                }
            }
            if (!playing && levels.all { it < .01f }) { levels = List(MusicLevels.BANDS) { 0f }; break }
        }
    }
    androidx.compose.foundation.Canvas(modifier) {
        val n = levels.size
        val gap = 3.dp.toPx()
        val w = (size.width - gap * (n - 1)) / n
        levels.forEachIndexed { i, v ->
            val h = (size.height * v.coerceIn(0f, 1f)).coerceAtLeast(3.dp.toPx())
            drawRoundRect(color.copy(alpha = .85f), androidx.compose.ui.geometry.Offset(i * (w + gap), size.height - h), androidx.compose.ui.geometry.Size(w, h), androidx.compose.ui.geometry.CornerRadius(w / 2))
        }
    }
}

@Composable
fun MaterialPlayer(engine: MusicPlayerEngine, library: List<Track>, modifier: Modifier = Modifier, artBackground: Boolean = false, onNowPlaying: (Boolean) -> Unit = {},
                   onNoise: () -> Unit = {}, onRadio: () -> Unit = {}, onRecap: () -> Unit = {}, onSettings: () -> Unit = {}, onShelf: () -> Unit = {}) {
    val ctx = LocalContext.current
    val st by engine.state.collectAsState()
    val cur = st.current
    var openLyricsNow by remember { mutableStateOf(false) }
    var artRev by remember { mutableIntStateOf(0) }
    var artOpen by remember { mutableStateOf(false) }
    val art = rememberTrackArt(cur, artRev)
    val prevIdx = remember(st.index, st.queue, engine.player.shuffleModeEnabled, engine.player.repeatMode) { engine.player.previousMediaItemIndex }
    val nextIdx = remember(st.index, st.queue, engine.player.shuffleModeEnabled, engine.player.repeatMode) { engine.player.nextMediaItemIndex }
    val (artPrev, artNext) = neighbourCovers(st.queue, prevIdx, nextIdx) { trackArt(ctx, it) }
    // AMOLED is pure black; the other Material looks keep the deep blue-grey
    val pbg = if (T.id == "amoled") Color.Black else PBG
    val base = Look.accent.let { if (it.luminance() < .35f) Color(0xFFB9C3FF) else it }
    // always a dark player, whatever the look or light mode; the cover colour is the accent
    val accent = remember(art, base) { art?.let { coverColor(it, base) }?.let { c -> if (c.luminance() < .3f) androidx.compose.ui.graphics.lerp(c, Color.White, .45f) else c } ?: base }
    // the cover colour flows into the next one instead of jumping
    val dyn by androidx.compose.animation.animateColorAsState(accent, tween(700), label = "dyn")
    val tabs = listOf(tr("All songs", "Tüm şarkılar"),tr("Albums", "Albümler"), tr("Artists", "Sanatçılar"), tr("Playlists", "Listeler"), tr("Folders", "Klasörler"), tr("Recent", "Son eklenenler"), tr("Map", "Harita"))
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var group by remember { mutableStateOf<String?>(null) }
    var showNow by remember { mutableStateOf(false) }
    // a tap on the media notification opens the full player, a tap on the lyrics notification the full player with the lyrics
    androidx.compose.runtime.LaunchedEffect(com.umutk.pulse.extras.music.MusicNav.request) {
        val r = com.umutk.pulse.extras.music.MusicNav.request
        if (r == "player" || r == "lyrics") { showNow = true; if (r == "lyrics") openLyricsNow = true; com.umutk.pulse.extras.music.MusicNav.request = null }
    }
    var showQueue by remember { mutableStateOf(false) }
    val lists = remember { Lists(ctx) }
    var playlists by remember { mutableStateOf(lists.all()) }

    var pos by remember { mutableIntStateOf(0) }
    var dur by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    val modesPrefs = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("music_modes", android.content.Context.MODE_PRIVATE)
    // "shuffled" also covers a queue that was shuffled once into a fixed order, which the player itself does not know
    var shuffle by remember { mutableStateOf(engine.player.shuffleModeEnabled || modesPrefs.getBoolean("queue_shuffled", false)) }
    // a list the person picked (a search, an artist, an album, a folder) plays as that list: Play goes through it in order, Shuffle mixes only its songs. The shuffle kinds that
    // reach for the whole library (ALL, ALBUMS) are switched off first: they used to replace the picked list with songs from everywhere
    fun playPicked(list: List<Track>, index: Int, shuffled: Boolean) {
        // only this queue changes: the shuffle setting stays as it was (Play and Shuffle are no switches)
        modesPrefs.edit().putBoolean("queue_shuffled", shuffled).apply(); shuffle = shuffled
        if (shuffled) { com.umutk.pulse.extras.music.PlayModes.shuffleListNext(); engine.playQueue(list.shuffled()) } else { com.umutk.pulse.extras.music.PlayModes.inOrderNext(); engine.playQueue(list, index) }
    }
    var repeat by remember { mutableIntStateOf(engine.player.repeatMode) }
    LaunchedEffect(st.isPlaying, st.current) {
        while (true) { if (!dragging) pos = engine.positionMs; dur = engine.durationMs; if (!st.isPlaying) break; delay(400) }
    }

    // sleep timer: minutes left, 0 = off
    var sleepLeft by remember { mutableIntStateOf(0) }
    LaunchedEffect(sleepLeft > 0) {
        while (sleepLeft > 0) { delay(60_000); sleepLeft--; if (sleepLeft == 0) engine.pause() }
    }

    val scope = rememberCoroutineScope()
    val sheetY = remember { Animatable(0f) }
    var rootH by remember { mutableFloatStateOf(0f) }
    var sheetOn by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var askForget by remember { mutableStateOf(false) }
    if (askForget && cur != null) com.umutk.pulse.extras.lyrics.ForgetLyricsDialog(cur.path.takeIf { !it.contains("://") }, cur.name(), cur.artistName()) { askForget = false }
    if (artOpen && cur != null) com.umutk.pulse.extras.music.poweramp.CoverArtDialog(cur, com.umutk.pulse.extras.music.poweramp.PowerampStyle(), onSaved = { com.umutk.pulse.extras.music.dropArt(cur.path); artRev++ }, onClose = { artOpen = false })
    LaunchedEffect(cur?.path) { showLyrics = false }
    // (after the line above, which closes the lyrics when the song changes: a tap on the lyrics notification showed the cover, as the song arrives in the same moment)
    LaunchedEffect(openLyricsNow, cur?.path) { if (openLyricsNow && cur != null) { showQueue = false; showLyrics = true; openLyricsNow = false } }
    // a drag down moves the whole player and closes it past a fifth of the screen; a drag up opens the lyrics instead (the player stays put)
    var upAcc by remember { mutableFloatStateOf(0f) }
    var lyricsPull by remember { mutableFloatStateOf(0f) }
    fun pageDrag(dy: Float) {
        if (dy < 0f) upAcc += -dy else upAcc = (upAcc - dy).coerceAtLeast(0f)
        scope.launch { sheetY.snapTo((sheetY.value + dy).coerceAtLeast(0f)) }
    }
    fun pageRelease() {
        val up = upAcc; upAcc = 0f
        scope.launch {
            if (sheetY.value > rootH * .22f) {
                sheetY.animateTo(rootH, tween(330, easing = androidx.compose.animation.core.CubicBezierEasing(.2f, 0f, 0f, 1f)))
                showQueue = false; showNow = false
            } else {
                if (up > rootH * .06f && sheetY.value < 1f) { showQueue = false; showLyrics = true }
                sheetY.animateTo(0f, spring(dampingRatio = .8f, stiffness = Spring.StiffnessLow))
            }
        }
    }
    // the lyrics of this song and the next two are looked up in the background, so the sheet opens with them in place
    val prefetchCtx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(cur?.path, st.queue.size) {
        val i = st.index
        listOfNotNull(cur, st.queue.getOrNull(i + 1), st.queue.getOrNull(i + 2)).forEach { t ->
            runCatching {
                com.umutk.pulse.extras.lyrics.Lyrics.forTrack(prefetchCtx, t.name(), t.artistName(), t.album, t.durationSec * 1000L, t.path.takeIf { !it.contains("://") })
                    ?: t.name().takeIf { " - " in it }?.let { n -> com.umutk.pulse.extras.lyrics.Lyrics.forTrack(prefetchCtx, n.substringAfter(" - "), n.substringBefore(" - "), t.album, t.durationSec * 1000L, t.path.takeIf { !it.contains("://") }) }
            }
        }
    }

    BackHandler(showNow || group != null) { if (showQueue) showQueue = false else if (showNow) showNow = false else group = null }

    val q = query.trim().lowercase()
    val songs = remember(library, q) { if (q.isEmpty()) library else library.filter { it.name().foldHas(q) || it.folder().foldHas(q) || it.artist.foldHas(q) || it.album.foldHas(q) } }

    DisposableEffect(showNow) { onNowPlaying(showNow); onDispose { onNowPlaying(false) } }

    Box(modifier.fillMaxSize().background(pbg).onSizeChanged { rootH = it.height.toFloat() }) {
        // the cover's blurred picture is always behind the library (with the art switch on): the library under a half-pulled player is the one that stays, no dark flash
        if (artBackground) Crossfade(art, animationSpec = tween(600), label = "libBg") { a -> if (a != null) com.umutk.pulse.features.SoftArt(a, 48.dp, Modifier.fillMaxSize().alpha(.55f)) }
        Column(Modifier.fillMaxSize()) {
            // search
            val keys = com.umutk.pulse.extras.music.rememberSearchKeys()
            Row(Modifier.fillMaxWidth().padding(12.dp, 8.dp).clip(RoundedCornerShape(28.dp)).background(PANEL).then(keys.box).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, null, tint = SUB, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text(tr("Search", "Ara"), color = SUB, fontSize = 15.sp)
                    BasicTextField(query, { query = it }, singleLine = true, textStyle = TextStyle(color = TXT, fontSize = 15.sp), cursorBrush = SolidColor(accent), modifier = Modifier.fillMaxWidth().then(keys.field))
                }
                if (query.isNotEmpty()) Icon(Icons.Rounded.Close, null, tint = SUB, modifier = Modifier.size(20.dp).clickable { query = "" })
            }
            // the white noise, the radio and the music recap (they were in the top bar)
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Album, null, tint = SUB, modifier = Modifier.size(24.dp).clickable { onShelf() })
                Spacer(Modifier.width(14.dp))
                Icon(Icons.Rounded.VolumeUp, null, tint = SUB, modifier = Modifier.size(24.dp).clickable { onNoise() })
                Spacer(Modifier.width(14.dp))
                Icon(Icons.Rounded.Radio, null, tint = SUB, modifier = Modifier.size(24.dp).clickable { onRadio() })
                Spacer(Modifier.width(14.dp))
                Icon(Icons.Rounded.FavoriteBorder, null, tint = SUB, modifier = Modifier.size(24.dp).clickable { onRecap() })
                Spacer(Modifier.width(14.dp))
                Icon(Icons.Rounded.Settings, null, tint = SUB, modifier = Modifier.size(24.dp).clickable { onSettings() })
            }
            // tabs
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
                tabs.forEachIndexed { i, s ->
                    Text(s, color = if (tab == i) onAccent(accent) else TXT, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 4.dp).clip(RoundedCornerShape(50)).background(if (tab == i) accent else Color.Transparent)
                            .clickable { tab = i; group = null }.padding(horizontal = 14.dp, vertical = 8.dp))
                }
            }
            // content
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val groups: Map<String, List<Track>> = when (tab) {
                    1 -> songs.groupBy { it.albumName() }
                    2 -> songs.groupBy { it.artistName() }
                    4 -> songs.groupBy { it.folder() }
                    3 -> { val byPath = library.associateBy { it.path }; playlists.mapValues { (_, ps) -> ps.mapNotNull { byPath[it] } } }
                    else -> emptyMap()
                }
                val g = group
                // the map of the library (regions of a kind of music, four lenses)
                if (tab == 6) { com.umutk.pulse.extras.music.LibraryMapPage(library, pbg, TXT, SUB, accent, onPlay = { l, sh -> playPicked(l, 0, sh) }); return@Box }
                // the recent tab: the songs with a date of being added, the last added first
                val recents = songs.filter { it.dateAdded > 0 }.sortedByDescending { it.dateAdded }
                if (tab == 0 || tab == 5 || g != null) {
                    val shown = if (tab == 0) songs else if (tab == 5) recents else groups[g ?: ""].orEmpty()
                    Column {
                        if (g != null) Row(Modifier.fillMaxWidth().clickable { group = null }.padding(16.dp, 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (tab == 4) g.substringAfterLast('/') else g, color = TXT, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Icon(Icons.Rounded.Shuffle, null, tint = accent, modifier = Modifier.clickable { if (shown.isNotEmpty()) playPicked(shown, 0, true) })
                        }
                        LazyColumn(Modifier.fillMaxSize()) {
                            if (tab == 0 && g == null && q.isEmpty()) item { RecommendationHome(library, cur, TXT, SUB, PANEL, accent, round = false, onPlay = { engine.playQueue(library, it) }, onQueue = { l, i -> engine.playQueue(l, i) }) }
                            itemsIndexed(shown, key = { i, t -> "$i${t.path}" }) { i, t ->
                                val on = cur?.path == t.path
                                Row(Modifier.fillMaxWidth().songClick(t) { playPicked(shown, i, false); showNow = true }.padding(16.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Art(t, 44.dp, accent)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(t.shown(), color = if (on) accent else TXT, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(t.albumName(), color = SUB, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (on) PlayingBars(accent, st.isPlaying)
                                    Box(Modifier.clickable { com.umutk.pulse.extras.music.SongMenus.open(t) }.padding(6.dp)) { com.umutk.pulse.PIcon("more", SUB, 20.dp) }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize()) {
                        if (tab == 3) item {
                            Row(Modifier.fillMaxWidth().clickable {
                                val qs = engine.queue(); if (qs.isNotEmpty()) { lists.save("Mix ${playlists.size + 1}", qs.map { it.path }); playlists = lists.all() }
                            }.padding(16.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Add, null, tint = accent); Spacer(Modifier.width(12.dp))
                                Text(tr("Save queue", "Kuyruğu kaydet"), color = accent, fontSize = 15.sp)
                            }
                        }
                        itemsIndexed(groups.keys.toList().sorted()) { _, k ->
                            val ts = groups[k].orEmpty()
                            Row(Modifier.fillMaxWidth().clickable { group = k }.padding(16.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Art(ts.firstOrNull(), 52.dp, accent)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(if (tab == 4) k.substringAfterLast('/') else k, color = TXT, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${ts.size}", color = SUB, fontSize = 12.sp)
                                }
                                if (tab == 3) Icon(Icons.Rounded.Delete, null, tint = SUB, modifier = Modifier.clickable { lists.delete(k); playlists = lists.all() }.padding(6.dp))
                            }
                        }
                    }
                }
            }
            // mini player
            if (cur != null) Row(Modifier.fillMaxWidth().padding(8.dp).clip(RoundedCornerShape(24.dp)).background(dyn.copy(alpha = .28f)).clickable { showNow = true }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Art(cur, 44.dp, dyn)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(cur.shown(), color = TXT, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(cur.artistName(), color = SUB, fontSize = 12.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, modifier = com.umutk.pulse.nameMarquee())
                }
                // shuffle and repeat with their state (a lit icon, "1" for repeat one), previous, a round play button on the cover colour, next
                ShuffleButton(engine, shuffle, dyn, SUB, 34.dp, 7.dp) { shuffle = it; modesPrefs.edit().putBoolean("queue_shuffled", it).apply() }
                Icon(Icons.Rounded.SkipPrevious, null, tint = TXT, modifier = Modifier.size(36.dp).clickable { engine.previous() }.padding(5.dp))
                Box(Modifier.padding(horizontal = 2.dp).size(42.dp).clip(CircleShape).background(dyn).clickable { engine.togglePlayPause() }, contentAlignment = Alignment.Center) {
                    Crossfade(st.isPlaying, animationSpec = tween(260), label = "miniPlay") { p -> Icon(if (p) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = onAccent(dyn), modifier = Modifier.size(26.dp)) }
                }
                Icon(Icons.Rounded.SkipNext, null, tint = TXT, modifier = Modifier.size(36.dp).clickable { engine.next() }.padding(5.dp))
                RepeatButton(engine, repeat, dyn, SUB, 34.dp, 7.dp) { repeat = it }
            }
        }

        // the player is a sheet over the library: it rises from the bottom, follows the finger on any vertical drag and the library shows underneath
        val visible = showNow && cur != null
        LaunchedEffect(visible) {
            if (visible) { sheetY.snapTo(if (rootH > 0f) rootH else 3000f); sheetOn = true; sheetY.animateTo(0f, tween(520, easing = androidx.compose.animation.core.CubicBezierEasing(.2f, 0f, 0f, 1f))) }
            else if (sheetOn) { sheetY.animateTo(rootH.coerceAtLeast(1f), tween(380, easing = FastOutSlowInEasing)); sheetOn = false }
        }
        if (sheetOn) {
            val cur = cur ?: return@Box
            // the cover breathes out while playing and settles smaller when paused
            val coverScale by animateFloatAsState(if (st.isPlaying) 1f else .88f, spring(dampingRatio = .55f, stiffness = Spring.StiffnessLow), label = "cover")
            BoxWithConstraints(Modifier.fillMaxSize().offset { IntOffset(0, sheetY.value.roundToInt()) }.background(pbg)
                .pointerInput(Unit) { detectVerticalDragGestures(
                    onDragEnd = { if (showLyrics) { if (lyricsPull > 100f) showLyrics = false; lyricsPull = 0f } else pageRelease() },
                    onDragCancel = { if (showLyrics) lyricsPull = 0f else pageRelease() },
                    // with the lyrics open a pull down that the lyrics list did not take (it is at its top) closes the lyrics only; the player stays
                    onVerticalDrag = { c, d -> if (showLyrics) { c.consume(); lyricsPull += d } else { c.consume(); pageDrag(d) } }) }) {
                // one layer: the blurred cover is the background when the art switch is on, nothing extra is drawn otherwise
                if (artBackground) Crossfade(art, animationSpec = tween(600), label = "bg") { a -> if (a != null) com.umutk.pulse.features.SoftArt(a, 48.dp, Modifier.fillMaxSize().alpha(.55f)) }
                // the keyboard (or anything else) can shrink this sheet's own height without changing its width; the cover's side follows
                // the smaller of the two, so title, slider and the transport row always keep their own room below it instead of being
                // pushed under a cover that stayed full width
                // a phone on its side is lower than all of this together: everything is drawn smaller by one measure, so the buttons and the queue stay on the screen
                val own = androidx.compose.ui.platform.LocalDensity.current
                val fit = (maxHeight / 545.dp).coerceIn(.5f, 1f)
                val coverSide = minOf(maxWidth / fit - 48.dp, (maxHeight / fit - 345.dp).coerceAtLeast(120.dp))
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(own.density * fit, own.fontScale)) { Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = TXT, modifier = Modifier.size(36.dp).clickable { showQueue = false; showNow = false })
                        Spacer(Modifier.weight(1f))
                        TopAction(Icons.Rounded.Image, artOpen, dyn) { artOpen = true }
                        TopAction(Icons.Rounded.Subject, showLyrics, dyn, null, onLong = { askForget = true }) { showQueue = false; showLyrics = !showLyrics }
                        TopAction(Icons.Rounded.Bedtime, sleepLeft > 0, dyn, if (sleepLeft > 0) "$sleepLeft" else null) { sleepLeft = when (sleepLeft) { 0 -> 15; 15 -> 30; 30 -> 60; else -> 0 } }
                        val favCtx = androidx.compose.ui.platform.LocalContext.current; var fav by remember(cur.path) { mutableStateOf(com.umutk.pulse.extras.music.stats.MusicStats.isFavourite(favCtx, cur.path)) }
                        TopAction(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, fav, dyn) { com.umutk.pulse.extras.music.stats.MusicStats.toggleFavourite(favCtx, cur.path); fav = !fav }
                    }
                    if (showQueue) {
                        QueuePanel(st.queue, st.index, dyn, Modifier.weight(1f).fillMaxWidth(), { engine.playAt(it) }, { from, to -> engine.moveInQueue(from, to) }, { engine.removeFromQueue(it) })
                    } else {
                        Spacer(Modifier.weight(1f))
                        // a tenth bigger than its own square: the cover reaches out evenly on both sides, into the page margin
                        Box(Modifier.size(coverSide).layout { m, c ->
                            val w = (c.maxWidth * 1.1f).toInt()
                            val p = m.measure(c.copy(minWidth = w, maxWidth = w, minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
                            layout(c.maxWidth, p.height) { p.place(-(w - c.maxWidth) / 2, 0) }
                        }.graphicsLayer { scaleX = coverScale; scaleY = coverScale }) {
                        CoverCarousel(art, artPrev, artNext, prevIdx >= 0, nextIdx >= 0, { engine.previousTrack() }, { engine.next() },
                            Modifier.fillMaxSize(),
                            // a vertical drag on the cover moves the whole player, like anywhere else on it
                            onPageDrag = { pageDrag(it) }, onPageRelease = { pageRelease() }) { a ->
                            if (a != null) Image(a, null, Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)), contentScale = ContentScale.Crop)
                            else Box(Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(dyn.copy(alpha = .18f)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.MusicNote, null, tint = dyn, modifier = Modifier.fillMaxSize(.45f)) }
                        }
                        // the song's canvas (a short video of the user's choice) plays over the cover
                        com.umutk.pulse.extras.music.CanvasVideo(cur.path, st.isPlaying, Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)))
                        // with a canvas the video is the cover; one small play button sits at its foot, nothing else
                        val canvasCtx = androidx.compose.ui.platform.LocalContext.current
                        val canvasOn = com.umutk.pulse.extras.music.TrackCanvas.version.intValue.let { com.umutk.pulse.extras.music.TrackCanvas.get(canvasCtx, cur.path) != null }
                        if (canvasOn && !showLyrics) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp).size(46.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color.Black.copy(alpha = .38f))
                            .clickable { engine.togglePlayPause() }, contentAlignment = Alignment.Center) {
                            Icon(if (st.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(26.dp))
                        }
                        // the lyrics sit on top of the cover, in its place
                        com.umutk.pulse.extras.lyrics.PlayerLyrics(visible = showLyrics, title = cur.name(), artist = cur.artistName(), album = cur.album, durationMs = dur.toLong(),
                            localPath = cur.path.takeIf { !it.contains("://") }, positionMs = pos.toLong(), onDismiss = { showLyrics = false },
                            onSeek = { ms -> engine.seekTo(ms.toInt()); pos = ms.toInt() }, art = art, modifier = Modifier.clip(RoundedCornerShape(24.dp)),
                            playing = st.isPlaying, onTogglePlay = { engine.togglePlayPause() })
                        }
                        Spacer(Modifier.weight(1f))
                        LevelBars(st.isPlaying, dyn, Modifier.fillMaxWidth().height(28.dp).padding(bottom = 6.dp))
                    }
                    // title and artist slide in from the side the track came from (next from the right, previous from the left), like Poweramp
                    var lastIndex by remember { mutableIntStateOf(st.index) }
                    val forward = st.index >= lastIndex
                    SideEffect { lastIndex = st.index }
                    androidx.compose.animation.AnimatedContent(cur, transitionSpec = {
                        val d = if (forward) 1 else -1
                        (slideInHorizontally(tween(520, easing = androidx.compose.animation.core.CubicBezierEasing(.2f, 0f, 0f, 1f))) { it / 3 * d } + fadeIn(tween(420))) togetherWith
                            (slideOutHorizontally(tween(380, easing = FastOutSlowInEasing)) { -it / 3 * d } + fadeOut(tween(280)))
                    }, contentKey = { it.path }, label = "title") { t ->
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(t.shown(), color = TXT, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(t.artistName(), color = SUB, fontSize = 15.sp, maxLines = 1)
                        }
                    }
                    com.umutk.pulse.extras.lyrics.LiveLyricsLine(cur, pos, Modifier.fillMaxWidth().padding(top = 8.dp))
                    val d = dur.coerceAtLeast(1)
                    // the position arrives every 400 ms: glide between the ticks instead of jumping
                    val glide by androidx.compose.animation.core.animateFloatAsState(pos.toFloat(), tween(420, easing = androidx.compose.animation.core.LinearEasing), label = "seekGlide")
                    // the thumb is pulled along by the finger on a spring: it lags a little, overshoots and settles, so the bar feels elastic and slippery
                    val elastic = remember { androidx.compose.animation.core.Animatable(0f) }
                    // a quick flick carries the bar on with inertia (it slows and stops at the ends); the seek happens once, where it stops
                    PSlider((if (dragging) elastic.value else glide).coerceIn(0f, d.toFloat()), {
                        val first = !dragging
                        dragging = true; pos = it.toInt()
                        scope.launch { if (first) elastic.snapTo(glide); elastic.animateTo(it, spring(dampingRatio = .5f, stiffness = Spring.StiffnessMediumLow)) }
                    }, 0f..d.toFloat(), flick = true, onFlingStep = { v ->
                        dragging = true; pos = v.toInt()
                        scope.launch { elastic.snapTo(v) }
                    }) { engine.seekTo(pos); scope.launch { elastic.animateTo(pos.toFloat(), spring(dampingRatio = .6f, stiffness = Spring.StiffnessLow)); dragging = false } }
                    Row(Modifier.fillMaxWidth()) { Text(fmt(pos), color = SUB, fontSize = 12.sp); Spacer(Modifier.weight(1f)); Text(fmt(dur), color = SUB, fontSize = 12.sp) }
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        ShuffleButton(engine, shuffle, dyn, SUB, 44.dp, 10.dp) { shuffle = it; modesPrefs.edit().putBoolean("queue_shuffled", it).apply() }
                        Icon(Icons.Rounded.SkipPrevious, null, tint = TXT, modifier = Modifier.size(48.dp).clickable { engine.previous() }.padding(8.dp))
                        // the play button squeezes under the finger and springs back
                        val press = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        val pressed by press.collectIsPressedAsState()
                        val squeeze by animateFloatAsState(if (pressed) .88f else 1f, spring(dampingRatio = .45f, stiffness = Spring.StiffnessMedium), label = "squeeze")
                        Box(Modifier.size(68.dp).graphicsLayer { scaleX = squeeze; scaleY = squeeze }.clip(CircleShape).background(dyn)
                            .clickable(press, androidx.compose.material3.ripple()) { engine.togglePlayPause() }, contentAlignment = Alignment.Center) {
                            Crossfade(st.isPlaying, animationSpec = tween(300), label = "playPause") { playing ->
                                Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = onAccent(dyn), modifier = Modifier.size(36.dp))
                            }
                        }
                        Icon(Icons.Rounded.SkipNext, null, tint = TXT, modifier = Modifier.size(48.dp).clickable { engine.next() }.padding(8.dp))
                        RepeatButton(engine, repeat, dyn, SUB, 44.dp, 10.dp) { repeat = it }
                    }
                    // the queue: pulled up by its foot, pushed down again
                    var pull by remember { mutableFloatStateOf(0f) }
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(TXT.copy(alpha = .06f)).clickable { showLyrics = false; showQueue = !showQueue }
                        .pointerInput(Unit) { detectVerticalDragGestures(onDragStart = { pull = 0f }, onVerticalDrag = { c, d -> c.consume(); pull += d; if (pull < -40f) { showLyrics = false; showQueue = true } else if (pull > 40f) showQueue = false }) }
                        .padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.QueueMusic, null, tint = if (showQueue) dyn else SUB, modifier = Modifier.size(20.dp))
                        Text(st.queue.getOrNull(nextIdx)?.shown().orEmpty(), color = SUB, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                        Icon(if (showQueue) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp, null, tint = SUB, modifier = Modifier.size(20.dp))
                    }
                } }
            }
        }
    }
}
