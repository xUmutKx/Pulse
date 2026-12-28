package com.umutk.pulse.extras.music.poweramp

import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import com.umutk.pulse.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.umutk.pulse.extras.music.MusicPlayerEngine
import com.umutk.pulse.extras.music.Track
import com.umutk.pulse.extras.music.neighbourCovers
import com.umutk.pulse.tr
import com.umutk.pulse.extras.music.stats.MusicStats
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The whole Poweramp-style player. The caller owns [engine] (hold it in a foreground service) and the
 * [library]. [art] returns the cover for a track, or null. Pass a [style] to theme it.
 */
@Composable
fun PowerampApp(
    engine: MusicPlayerEngine,
    library: List<Track>,
    skinStyle: PowerampStyle,
    art: (Track) -> ImageBitmap?,
    modifier: Modifier = Modifier,
    onSettings: (() -> Unit)? = null,
) {
    val st by engine.state.collectAsState()
    // the player's copy has no genre or year, so the page and the song menu use the library's copy of the same file
    val libTracks by com.umutk.pulse.extras.music.MusicLibrary.tracks.collectAsState()
    val track = remember(st.current, libTracks) { st.current?.inLibrary(libTracks) }
    // Null means the now-playing screen. A tab opens its list, and the mini bar or a second tap goes back.
    var tab by remember { mutableStateOf<PowerampTab?>(null) }
    // the page the user was on last: a downward swipe on the cover goes back to it
    var lastTab by remember { mutableStateOf<PowerampTab?>(null) }
    LaunchedEffect(tab) { tab?.let { lastTab = it } }
    // an artist asked from the player: the library page shows that artist
    LaunchedEffect(com.umutk.pulse.extras.music.MusicNav.artist) {
        if (com.umutk.pulse.extras.music.MusicNav.artist != null) tab = PowerampTab.LIBRARY
    }
    LaunchedEffect(com.umutk.pulse.extras.music.MusicNav.genre) {
        if (com.umutk.pulse.extras.music.MusicNav.genre != null) tab = PowerampTab.LIBRARY
    }
    LaunchedEffect(com.umutk.pulse.extras.music.MusicNav.album) {
        if (com.umutk.pulse.extras.music.MusicNav.album != null) tab = PowerampTab.LIBRARY
    }
    LaunchedEffect(tab) { if (tab != PowerampTab.LIBRARY) com.umutk.pulse.extras.music.MusicNav.fromSearch = false }
    // Back from an artist or album page opened from the search returns to the search, with its text
    LaunchedEffect(com.umutk.pulse.extras.music.MusicNav.returnSearch) {
        if (com.umutk.pulse.extras.music.MusicNav.returnSearch) { com.umutk.pulse.extras.music.MusicNav.returnSearch = false; tab = PowerampTab.SEARCH }
    }
    var pos by remember { mutableIntStateOf(0) }
    var dur by remember { mutableIntStateOf(0) }
    var shuffle by remember { mutableStateOf(engine.player.shuffleModeEnabled) }
    var repeat by remember { mutableIntStateOf(engine.player.repeatMode) }
    val eqUi = remember { EqState() }
    val ctx = LocalContext.current
    var ratings by remember { mutableStateOf(MusicStats.ratings(ctx)) }
    var favourites by remember { mutableStateOf(MusicStats.favourites(ctx)) }
    val sleepLeft by engine.sleepLeftMs.collectAsState()
    var lyricsOpen by remember { mutableStateOf(false) }
    // one number moves the page, its cover, the sheet's edge and the page under it: each had its own copy, told a frame later, so in a fast throw the cover
    // trailed behind the title and an empty strip opened between them
    val pull = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    // read here only as "pulled or not": the whole player was built again at every frame of the pull
    val pulled by remember { androidx.compose.runtime.derivedStateOf { pull.floatValue > 0f } }
    // the height of the tab row under the page, so the page below the sheet leaves the same room
    var tabsH by remember { mutableIntStateOf(0) }
    // the blended cover's slide while the cover is swiped to change the track (reported by the carousel), and the cover in front
    var blendSlide by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var blendW by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var blendShown by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    // the sheet has left: the next time the page opens it starts at its place (a few frames later, when the old page is gone)
    LaunchedEffect(tab) { if (tab != null) kotlin.repeat(5) { androidx.compose.runtime.withFrameNanos { } }; pull.floatValue = 0f }
    var tagEdit by remember { mutableStateOf(false) }
    var artOpen by remember { mutableStateOf(false) }
    var coverRev by remember { mutableIntStateOf(0) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // the song as just edited: the album art search uses its new tags at once (the library catches up after the media scan)
    var edited by remember { mutableStateOf<Track?>(null) }
    if (tagEdit && track != null) com.umutk.pulse.extras.music.TagEditDialog(edited?.takeIf { it.path == track.path } ?: track, onDone = { t -> edited = t; scope.launch { kotlinx.coroutines.delay(1500); com.umutk.pulse.extras.music.MusicLibrary.refresh(ctx) } }, onClose = { tagEdit = false }, panel = skinStyle.panel, ink = skinStyle.onBackdrop, accent = skinStyle.accent)
    // a tap on the lyrics notification: the player with its own lyrics on the cover, not the full lyrics page
    androidx.compose.runtime.LaunchedEffect(com.umutk.pulse.extras.music.MusicNav.request) { if (com.umutk.pulse.extras.music.MusicNav.request == "lyrics") { tab = null; lyricsOpen = true; com.umutk.pulse.extras.music.MusicNav.request = null } }
    BackHandler(enabled = lyricsOpen) { lyricsOpen = false }
    BackHandler(enabled = tab != null && !lyricsOpen) { tab = null }
    DisposableEffect(engine) {
        val l = object : Player.Listener {
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) { shuffle = shuffleModeEnabled }
            override fun onRepeatModeChanged(repeatMode: Int) { repeat = repeatMode }
            override fun onAudioSessionIdChanged(audioSessionId: Int) { PowerampReverb.attach(ctx, audioSessionId) }
        }
        engine.player.addListener(l)
        PowerampReverb.attach(ctx, engine.player.audioSessionId)
        onDispose { engine.player.removeListener(l) }
    }

    // The engine has no position flow, so poll it. Slower while paused.
    LaunchedEffect(track, st.isPlaying) {
        while (true) {
            pos = engine.positionMs
            dur = engine.durationMs
            delay(if (st.isPlaying) 120L else 1000L)
        }
    }

    // a cover picked online (saved under files/covers) wins over the embedded one; coverRev reloads it after a pick
    // read off the main thread: a cover missing here is looked up online once and saved, so it stays after a restart
    val cover by produceState<ImageBitmap?>(null, track?.path, coverRev) {
        value = track?.let { t -> withContext(Dispatchers.IO) { runCatching { PowerampCovers.saved(ctx, t.path) ?: art(t) }.getOrNull() } }
    }
    // the neighbours follow the player's own order, so a shuffled queue slides in the song that really plays next
    val prevIdx = remember(st.index, st.queue, shuffle, repeat) { engine.player.previousMediaItemIndex }
    val nextIdx = remember(st.index, st.queue, shuffle, repeat) { engine.player.nextMediaItemIndex }
    val (artPrev, artNext) = neighbourCovers(st.queue, prevIdx, nextIdx) { t -> PowerampCovers.saved(ctx, t.path) ?: art(t) }

    // every page is pure black, edges included; the skin's colours stay as accents and text
    val style = remember(skinStyle) { skinStyle.copy(backdrop = PowerampBackdrop.BLACK, solid = Color.Black, gradientTo = null) }
    if (artOpen && track != null) CoverArtDialog(edited?.takeIf { it.path == track.path } ?: track, style, onSaved = { coverRev++ }, onClose = { artOpen = false })
    val artBg = PowerampPrefs.playerArt(ctx)
    // the list pages; also drawn under the now playing page while it is pulled down, so the page it lands on is already there (no jump at the hand-over)
    val tabBody: @Composable (PowerampTab) -> Unit = { t ->
        when (t) {
            PowerampTab.LIBRARY -> if (com.umutk.pulse.extras.music.MusicSettings.spotiLibrary(ctx) && com.umutk.pulse.extras.music.MusicNav.artist == null && com.umutk.pulse.extras.music.MusicNav.album == null && com.umutk.pulse.extras.music.MusicNav.genre == null) com.umutk.pulse.extras.music.SpotiMusicHome(library, onPlayTracks = { l, i -> engine.playQueue(l, i); tab = null }, current = track) else LibraryScreen(library, track, style, onPlay = { engine.playQueue(library, it); tab = null }, queue = st.queue, onPlayTracks = { l, i -> engine.playQueue(l, i); tab = null })
            PowerampTab.SEARCH -> SearchGated(library, track, style, under = tab == null, onPlay = { engine.playQueue(library, it); tab = null }, onPlayList = { l, i -> engine.playQueue(l, i); tab = null })
            PowerampTab.EFFECTS -> EffectsScreen(engine.equalizer, style, engine = engine, ui = eqUi)
            PowerampTab.QUEUE -> QueueScreen(
                tracks = st.queue,
                currentIndex = st.index,
                style = style,
                onPlay = engine::playAt,
                onRemove = engine::removeFromQueue,
                onMove = engine::moveInQueue,
            )
        }
    }
    val pillTabs = style.tabs == PowerampTabs.PILL
    val underBar: @Composable () -> Unit = {
        if (track != null) Box(Modifier.fillMaxWidth().offset(y = if (pillTabs) 8.dp else 0.dp).padding(horizontal = if (pillTabs) 8.dp else 0.dp)) {
            PowerampMiniBar(track = track, art = cover, playing = st.isPlaying, style = style, pill = false, onOpen = {}, onPlayPause = {})
        }
    }
    Box(modifier.fillMaxSize().background(Color.Black)) {
        // only the now-playing page takes the blurred cover as its backdrop, when the player setting allows it
        // one layer only: the blurred cover at full strength, edge to edge outside the safe-area inset; black when off
        // each page can keep or drop the blurred cover (Settings > Art background); a page left out is plain black
        val pageKey = tab?.name?.lowercase() ?: "now"
        // "Blended" (Settings > Look): the cover edge to edge at the top, fading into its own blurred copy that fills the screen (the now-playing page only)
        // blended page pulled down: the screen it came from lies UNDER the sheet (it was drawn over the cover before, so the rows ran across the cover),
        // blurred and dim while the sheet still covers most of it, clearing as the sheet is pulled further
        val blendedPull = PowerampPrefs.blended(ctx) && cover != null && tab == null && pulled
        // the page under the sheet has the blurred cover of the lists behind it (the same picture it shows at rest, no sharp cover on top); it was plain black while the sheet was pulled
        if (blendedPull) cover?.let { cv -> Box(Modifier.fillMaxSize().graphicsLayer { alpha = (pull.floatValue / 36f).coerceIn(0f, 1f) }) { BlendedCover(cv, PowerampPrefs.blendBlur(ctx), sharp = false) } }
        if (blendedPull) Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).graphicsLayer { alpha = (pull.floatValue / 36f).coerceIn(0f, 1f) }
            .graphicsLayer {
                val r = (1f - pull.floatValue / 600f).coerceIn(0f, 1f) * 16.dp.toPx()
                renderEffect = if (r > .5f && android.os.Build.VERSION.SDK_INT >= 31) androidx.compose.ui.graphics.BlurEffect(r, r, androidx.compose.ui.graphics.TileMode.Decal) else null
            }) {
            Box(Modifier.weight(1f)) { tabBody(lastTab ?: PowerampTab.LIBRARY) }
            // the small player bar waits under the sheet too, at its own place: it popped in, and pushed the list up, after the sheet had gone
            underBar()
            Spacer(Modifier.height(with(androidx.compose.ui.platform.LocalDensity.current) { tabsH.toDp() }))
        }
        if (PowerampPrefs.blended(ctx)) cover?.let { cv ->
            val now = tab == null
            // the cover layers move with the page when it is pulled (the cover is part of the page, not a fixed wallpaper behind it)
            // while the page is slid down it is a sheet: rounded at the top, with a small pill bar over its edge (neither shows when it is at rest)
            val sheet = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            // the covers (the one in front and the neighbour being swiped toward) slide with the finger, backdrop and all: each is a whole blended page
            Box(Modifier.fillMaxSize().graphicsLayer { translationY = if (now) pull.floatValue else 0f; shape = sheet; clip = now && pull.floatValue > 1f }) {
                val page: @Composable (ImageBitmap, Int) -> Unit = { art, i ->
                    Box(Modifier.fillMaxSize().graphicsLayer {
                        translationX = blendSlide + i * blendW * 1.04f
                        val k = if (blendW > 0f) (1f - kotlin.math.abs(translationX) / blendW * .06f).coerceIn(.9f, 1f) else 1f
                        scaleX = k; scaleY = k
                    }) { BlendedCover(art, PowerampPrefs.blendBlur(ctx), sharp = now, foot = with(androidx.compose.ui.platform.LocalDensity.current) { tabsH.toDp() }) }
                }
                if (now && blendW > 0f && blendSlide > .5f) artPrev?.let { page(it, -1) }
                if (now && blendW > 0f && blendSlide < -.5f) artNext?.let { page(it, 1) }
                page(if (now) blendShown ?: cv else cv, 0)
            }
            if (now) Box(Modifier.fillMaxWidth().graphicsLayer { translationY = pull.floatValue + 8.dp.toPx(); alpha = (pull.floatValue / 60f).coerceIn(0f, 1f) }, contentAlignment = Alignment.TopCenter) {
                Box(Modifier.size(width = 44.dp, height = 5.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color.White.copy(alpha = .65f)))
            }
        } else if (artBg && PowerampPrefs.artPage(ctx, pageKey)) cover?.let { com.umutk.pulse.features.SoftArt(it, 40.dp, Modifier.fillMaxSize()) }
        // the video of an online song behind the now-playing page (its canvas), in step with the music
        val videoFront = com.umutk.pulse.extras.music.VideoView
        val onlineNow = st.current?.path?.let { com.umutk.pulse.extras.music.OnlineMusic.ofUrl(it) } != null
        // a song whose video was removed in the ⋮ Canvas pane, or that has its own picked canvas, keeps the cover
        val videoGone = com.umutk.pulse.extras.music.VideoCanvas.version.intValue.let { com.umutk.pulse.extras.music.VideoCanvas.removed(ctx, st.current?.path) } ||
            com.umutk.pulse.extras.music.TrackCanvas.version.intValue.let { st.current?.path?.let { p -> com.umutk.pulse.extras.music.TrackCanvas.get(ctx, p) } != null }
        // Apple Music motion art (then Spotify Canvas) before the YouTube video: the video is the canvas only when the song has neither
        val artVideo = if (tab == null && com.umutk.pulse.extras.music.MusicSettings.videoCanvas(ctx)) com.umutk.pulse.extras.music.rememberArtCanvas(st.current?.title, st.current?.artist, st.current?.album, st.current?.path) else null
        val videoBehind = tab == null && onlineNow && artVideo == null && !videoGone && !videoFront.off && com.umutk.pulse.extras.music.MusicSettings.videoCanvas(ctx) && !videoFront.front
        androidx.compose.runtime.SideEffect { videoFront.live = videoBehind || (artVideo != null && !videoFront.off) }
        androidx.compose.runtime.DisposableEffect(Unit) { onDispose { videoFront.live = false } }
        if (videoBehind)
            com.umutk.pulse.extras.music.VideoCanvasLayer(st.current?.path, st.isPlaying, { engine.positionMs }, front = false,
                modifier = Modifier.graphicsLayer { translationY = pull.floatValue; shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp); clip = pull.floatValue > 1f; canvasSlide(blendSlide, blendW) })
        // any song without a video: its Spotify Canvas or Apple Music motion art behind the page, when it has one
        // as the cover: a sheet with rounded top corners and the pill bar while it is pulled down, and in Blended it fades into the blurred cover below
        val canvasSheet = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        val canvasShown = artVideo != null && !videoFront.front && !videoFront.off && !videoGone
        if (canvasShown && artVideo != null)
            // a swipe to the next or previous song carries the whole canvas page with the finger (it slides out, shrinks a little and fades), like the covers
            com.umutk.pulse.extras.music.ArtCanvasLayer(artVideo, st.isPlaying, modifier = Modifier.graphicsLayer { translationY = pull.floatValue; shape = canvasSheet; clip = pull.floatValue > 1f
                    canvasSlide(blendSlide, blendW) },
                dim = !PowerampPrefs.blended(ctx), fade = PowerampPrefs.blended(ctx) && cover != null && tab == null)
        if ((canvasShown || videoBehind) && tab == null) Box(Modifier.fillMaxWidth().graphicsLayer { translationY = pull.floatValue + 8.dp.toPx(); alpha = (pull.floatValue / 60f).coerceIn(0f, 1f) }, contentAlignment = Alignment.TopCenter) {
            Box(Modifier.size(width = 44.dp, height = 5.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color.White.copy(alpha = .65f)))
        }
        // a bright canvas (a white wall, a light sky) left the title, the round buttons, the chips and the tabs at the bottom grey on grey:
        // a soft dark shade at the top and a deeper one over the lower half keeps them readable on any canvas, the canvas itself stays clear in the middle
        if ((canvasShown || videoBehind) && tab == null) Box(Modifier.fillMaxSize().graphicsLayer { translationY = pull.floatValue }.background(
            androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.Black.copy(alpha = .38f), .16f to Color.Transparent, .38f to Color.Transparent,
                .62f to Color.Black.copy(alpha = .42f), 1f to Color.Black.copy(alpha = .72f))))
        // the video whole, in the middle (a tap anywhere puts it back behind the page)
        if (tab == null && onlineNow && videoFront.front)
            com.umutk.pulse.extras.music.VideoCanvasLayer(st.current?.path, st.isPlaying, { engine.positionMs }, front = true,
                modifier = Modifier.zIndex(60f), onClose = { videoFront.front = false })
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Box(Modifier.weight(1f)) {
                // while the now playing page is pulled down, the screen it came from shows underneath
                // it fades in as the page is pulled (no pop), and the hand-over after the pull needs no second fade of the same screen
                if (tab == null && pulled && !blendedPull) Column(Modifier.fillMaxSize().graphicsLayer { alpha = (pull.floatValue / 36f).coerceIn(0f, 1f) }) {
                    Box(Modifier.weight(1f)) { tabBody(lastTab ?: PowerampTab.LIBRARY) }
                    // this page has no sheet behind its buttons: the bar comes in as they leave
                    Box(Modifier.graphicsLayer { alpha = (pull.floatValue / size.width.coerceAtLeast(1f) - .5f).coerceIn(0f, 1f) }) { underBar() }
                }
                Crossfade(tab, animationSpec = androidx.compose.animation.core.tween(if (pulled) 0 else 300), label = "poweramp-tab") { t ->
                    when (t) {
                        null -> NowPlayingScreen(
                            onQueue = { tab = PowerampTab.QUEUE },
                            track = track,
                            // a song from YouTube counts among the online songs of the queue (its mix), not among the songs of the phone
                            index = if (track != null && com.umutk.pulse.extras.music.OnlineArt.isOnline(track.path)) st.queue.take(st.index).count { com.umutk.pulse.extras.music.OnlineArt.isOnline(it.path) } else st.index,
                            total = if (track != null && com.umutk.pulse.extras.music.OnlineArt.isOnline(track.path)) st.queue.count { com.umutk.pulse.extras.music.OnlineArt.isOnline(it.path) } else st.queue.size,
                            art = cover,
                            artPrev = artPrev,
                            artNext = artNext,
                            onCoverSlide = { sl, w, a -> blendSlide = sl; blendW = w; blendShown = a },
                            hasPrev = prevIdx >= 0,
                            hasNext = nextIdx >= 0,
                            playing = st.isPlaying,
                            positionMs = { pos },
                            durationMs = dur,
                            style = style,
                            onSeek = { engine.seekTo(it); pos = it },
                            onPrev = engine::previous,
                            onSwipePrev = engine::previousTrack,
                            onPlayPause = engine::togglePlayPause,
                            onNext = engine::next,
                            shuffle = shuffle,
                            repeatMode = repeat,
                            onShuffle = { engine.player.shuffleModeEnabled = !engine.player.shuffleModeEnabled },
                            onRepeat = {
                                engine.player.repeatMode = when (engine.player.repeatMode) {
                                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                    else -> Player.REPEAT_MODE_OFF
                                }
                            },
                            onRepeatMode = { engine.player.repeatMode = it },
                            // a new order for this queue only, every press (the shuffle setting is not switched); Play all goes in order
                            onPlayAll = { shuffled ->
                                if (shuffled) { com.umutk.pulse.extras.music.PlayModes.shuffleListNext(); engine.playQueue(library.shuffled(), 0) }
                                else { com.umutk.pulse.extras.music.PlayModes.inOrderNext(); engine.playQueue(library, 0) }
                            },
                            onOpenEffects = { tab = PowerampTab.EFFECTS },
                            rating = track?.let { ratings[it.path] } ?: 0,
                            onRate = { r -> engine.state.value.current?.let { c -> MusicStats.setRating(ctx, c.inLibrary(libTracks).path, r); ratings = MusicStats.ratings(ctx) } },
                            favourite = track != null && track.path in favourites,
                            onFavourite = { track?.let { MusicStats.toggleFavourite(ctx, it.path); favourites = MusicStats.favourites(ctx) } },
                            sleepMinutes = if (sleepLeft < 0) -1 else ((sleepLeft + 59_999L) / 60_000L).toInt(),
                            onSleepSet = { m, end -> engine.setSleep(m, end) },
                            onLyrics = { lyricsOpen = true },
                            onLyricsDismiss = { lyricsOpen = false },
                            pageOffset = pull,
                            onPullDown = { com.umutk.pulse.extras.music.MusicNav.pulledBackAt = android.os.SystemClock.uptimeMillis(); tab = lastTab ?: PowerampTab.LIBRARY },
                            // no suggestions under the player: the now playing page is one screen and does not scroll
                            lyricsOpen = lyricsOpen,
                            onEditTags = { tagEdit = true },
                            onFindArt = { artOpen = true },
                        )
                        else -> tabBody(t!!)
                    }
                }
            }
            // one panel for the whole bottom: while a track plays its bar sits on top of the tabs and the menu button.
            // The now-playing page has its own controls, so there the panel holds only the tab row.
            val pill = style.tabs == PowerampTabs.PILL
            Column(
                Modifier.fillMaxWidth().onSizeChanged { if (tab == null) tabsH = it.height }.padding(horizontal = if (pill) 8.dp else 0.dp, vertical = if (pill) 8.dp else 0.dp)
                    .let { if (pill) it.clip(RoundedCornerShape(24.dp)) else it },
                // no solid plate here: the bottom area shows the blurred cover, or the black page when the art background is off
            ) {
                if (tab != null && track != null) {
                    PowerampMiniBar(
                        track = track,
                        art = cover,
                        playing = st.isPlaying,
                        style = style,
                        pill = false,
                        onOpen = { tab = null },
                        onPlayPause = engine::togglePlayPause,
                    )
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        PowerampTabBar(
                            selected = tab,
                            style = style,
                            onSelect = { /* the search was asked for: its keyboard comes up, however short ago the page was pulled down */ com.umutk.pulse.extras.music.MusicNav.pulledBackAt = 0L; tab = if (tab == it) null else it },
                            plate = false,
                        )
                    }
                    if (onSettings != null) {
                        Box(
                            Modifier.size(48.dp).semantics { role = Role.Button }.clickable(onClick = onSettings),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.Menu, tr("Settings", "Ayarlar"), tint = style.textDim, modifier = Modifier.size(24.dp)) }
                    }
                }
            }
        }
    }
}

/** Search is an ad-gated feature in the play build: one short ad opens it for 30 minutes. The foss build and Premium open it at once. */
@Composable
private fun SearchGated(library: List<Track>, current: Track?, style: PowerampStyle, under: Boolean = false, onPlay: (Int) -> Unit, onPlayList: (List<Track>, Int) -> Unit) {
    val ctx = LocalContext.current
    val free = !com.umutk.pulse.ads.PulseAds.ENABLED || com.umutk.pulse.ads.Premium.on(ctx)
    var unlocked by remember { mutableStateOf(free || com.umutk.pulse.ads.AdUnlocks.isOpen(ctx, com.umutk.pulse.ads.AdUnlocks.PASS) || com.umutk.pulse.ads.AdUnlocks.isOpen(ctx, "search")) }
    val gate = com.umutk.pulse.ads.rememberAdGate(tr("Search", "Arama"), tr("Watch a short ad to search your music.", "Müziğinde arama yapmak için kısa bir reklam izle."), key = "search", minutes = 30)
    if (unlocked) {
        SearchScreen(library, current, style, onPlay = onPlay, onPlayList = onPlayList, autoKeyboard = !under)
    } else {
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            com.umutk.pulse.PButton(tr("Watch an ad to search", "Aramak için reklam izle"), onClick = { gate { unlocked = true } })
        }
    }
}


/**
 * The blended page of one cover: the cover edge to edge at the top and, under it, its own mirror image, both blurred together as one picture, so the bottom edge of the cover goes
 * on as the same colours (no seam, no second picture to match). The sharp cover fades out over that; the foot gets darker slowly, so the text lies on it, with no step at the cover's edge.
 */
@Composable
private fun BlendedCover(cv: androidx.compose.ui.graphics.ImageBitmap, blurDp: Int, sharp: Boolean = true, /** The height of the tabs under the page. */ foot: androidx.compose.ui.unit.Dp = 0.dp) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        // a wide window or an upright tablet: the player keeps its cover square smaller (left, or centred on top); the blurred picture fills the screen
        // and the sharp cover sits where the player's square is, instead of one screen-wide square that hid the buttons
        val side = playerCoverSide(maxWidth, maxHeight)
        if (maxWidth > maxHeight * 1.05f || side < maxWidth - 27.dp) {
            val wide = maxWidth > maxHeight * 1.05f
            Image(cv, null, Modifier.fillMaxSize().blur(blurDp.dp), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (sharp) .45f else .6f)))
            // measured in the very space the player's page has (inside the system bars, above the tabs), so the cover lies exactly under its star, lyrics and menu buttons
            if (sharp) androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(bottom = foot)) {
                val own = playerCoverSide(maxWidth, maxHeight)
                Image(cv, null, (if (maxWidth > maxHeight * 1.05f) Modifier.align(Alignment.CenterStart).padding(start = 13.dp) else Modifier.align(Alignment.TopCenter).padding(top = 13.dp))
                    .size(own + 16.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp)), contentScale = ContentScale.Crop)
            }
            return@BoxWithConstraints
        }
        val coverBottom = (maxWidth / maxHeight).coerceIn(0.05f, 1f)
        // the mirror takes the rest of the screen (a tall phone is taller than two covers: no black strip under it)
        Column(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }.blur(blurDp.dp)) {
            Image(cv, null, Modifier.fillMaxWidth().aspectRatio(1f), contentScale = ContentScale.Crop)
            Image(cv, null, Modifier.fillMaxWidth().weight(1f).graphicsLayer { scaleY = -1f }, contentScale = ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(
            0f to Color.Transparent, coverBottom to Color.Transparent, (coverBottom + .22f).coerceAtMost(.98f) to Color.Black.copy(alpha = if (sharp) .60f else .72f), 1f to Color.Black.copy(alpha = if (sharp) .82f else .86f))))
        // the lists have no sharp cover on top: the blurred picture alone, dark all over, so the rows read well
        if (!sharp) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .35f)))
        if (sharp) Image(cv, null,
            Modifier.fillMaxWidth().aspectRatio(1f).graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.Black, .5f to Color.Black, .72f to Color.Black.copy(alpha = .62f), .88f to Color.Black.copy(alpha = .22f), 1f to Color.Transparent), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
                },
            contentScale = ContentScale.Crop)
    }
}


/** The canvas page follows a song swipe: moved by the finger's slide, a little smaller and fainter the further it goes. */
private fun androidx.compose.ui.graphics.GraphicsLayerScope.canvasSlide(slide: Float, w: Float) {
    if (w <= 0f || slide == 0f) return
    val f = (kotlin.math.abs(slide) / w).coerceIn(0f, 1f)
    translationX = slide * 1.04f
    scaleX = 1f - .08f * f; scaleY = scaleX
    alpha = 1f - .6f * f
    clip = true; shape = androidx.compose.foundation.shape.RoundedCornerShape((28f * f).coerceAtLeast(0f).let { androidx.compose.ui.unit.Dp(it) })
}
