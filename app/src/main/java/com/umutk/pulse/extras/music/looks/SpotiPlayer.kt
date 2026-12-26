package com.umutk.pulse.extras.music.looks

import com.umutk.pulse.extras.music.songClick
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.extras.music.MusicPlayerEngine
import com.umutk.pulse.extras.music.MusicSettings
import com.umutk.pulse.extras.music.MusicNav
import com.umutk.pulse.extras.music.SpotiGreen
import com.umutk.pulse.extras.music.Track
import com.umutk.pulse.extras.music.rememberTrackArt
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput

/**
 * The Spotify look: Now Playing as Spotify draws it. The song's canvas (or its cover) fills the screen; "Playing from" and the source at the
 * top with a chevron (the library) and a ⋮ that holds everything else; the title and artist at the bottom left with +, a thin white seek line,
 * shuffle, previous, the big white play, next and repeat; devices, share and the queue under them. The ground is the blended cover by default,
 * or smoked black, or the cover's own colour like Spotify (Music settings > Look).
 */
@Composable
fun SpotiPlayer(engine: MusicPlayerEngine, library: List<Track>, modifier: Modifier = Modifier, onSettings: () -> Unit = {}, onRecap: () -> Unit = {}) {
    val ctx = LocalContext.current
    val st by engine.state.collectAsState()
    val cur = st.current
    val cover = rememberTrackArt(cur)
    val title = cur?.title ?: cur?.path?.substringAfterLast('/')?.substringBeforeLast('.') ?: tr("Nothing playing", "Çalan yok")
    val artist = cur?.artist.orEmpty()
    val canvas = com.umutk.pulse.extras.music.rememberArtCanvas(cur?.title, cur?.artist, cur?.album, cur?.path)
    var pos by remember { mutableIntStateOf(0) }
    var dur by remember { mutableIntStateOf(0) }
    var shuffle by remember { mutableStateOf(engine.player.shuffleModeEnabled) }
    var repeat by remember { mutableIntStateOf(engine.player.repeatMode) }
    LaunchedEffect(cur, st.isPlaying) {
        while (true) {
            pos = engine.positionMs; dur = engine.durationMs
            shuffle = engine.player.shuffleModeEnabled; repeat = engine.player.repeatMode
            delay(if (st.isPlaying) 250L else 1000L)
        }
    }
    var fav by remember(cur?.path) { mutableStateOf(cur?.path?.let { com.umutk.pulse.extras.music.stats.MusicStats.isFavourite(ctx, it) } ?: false) }
    var page by remember { mutableIntStateOf(0) } // 0 player, 1 lyrics, 2 queue (the library is the page under the player)
    var menu by remember { mutableStateOf(false) }
    // the player is a sheet over the full-screen library, as in Spotify: pulled down it follows the finger and leaves the library with the mini bar;
    // the chevron does the same, a tap (or a pull up) on the mini bar brings it back
    val scope = rememberCoroutineScope()
    val sheet = remember { androidx.compose.animation.core.Animatable(0f) }
    var sheetH by remember { mutableFloatStateOf(1f) }
    var libOpen by remember { mutableStateOf(false) }
    fun openLib() { scope.launch { libOpen = true; sheet.animateTo(sheetH, androidx.compose.animation.core.tween(320, easing = androidx.compose.animation.core.CubicBezierEasing(.2f, 0f, 0f, 1f))) } }
    fun openPlayer() { scope.launch { sheet.animateTo(0f, androidx.compose.animation.core.tween(340, easing = androidx.compose.animation.core.CubicBezierEasing(.2f, 0f, 0f, 1f))); libOpen = false } }
    fun dragBy(d: Float) { libOpen = true; scope.launch { sheet.snapTo((sheet.value + d).coerceIn(0f, sheetH)) } }
    fun release(v: Float) { if (sheet.value > sheetH * .22f || v > 1800f) openLib() else openPlayer() }
    // a tap on the lyrics notification: the player with its own lyrics on the cover, not the full lyrics page
    androidx.compose.runtime.LaunchedEffect(com.umutk.pulse.extras.music.MusicNav.request) { if (com.umutk.pulse.extras.music.MusicNav.request == "lyrics") { page = 1; openPlayer(); com.umutk.pulse.extras.music.MusicNav.request = null } }
    androidx.activity.compose.BackHandler(enabled = page != 0) { page = 0 }
    androidx.activity.compose.BackHandler(enabled = page == 0 && libOpen && sheet.value >= sheetH - 1f) { openPlayer() }
    // pulled down: the library; pulled up on the open player: the lyrics (as before)
    val dragMod = Modifier.pointerInput(Unit) {
        val vt = androidx.compose.ui.input.pointer.util.VelocityTracker()
        var up = 0f
        detectVerticalDragGestures(
            onDragStart = { vt.resetTracking(); up = 0f },
            onDragEnd = {
                val v = vt.calculateVelocity().y
                if (up < -90f || (up < 0f && v < -1200f)) { page = 1; up = 0f } else release(v)
            },
            onDragCancel = { up = 0f; release(0f) },
        ) { c, d ->
            vt.addPosition(c.uptimeMillis, c.position); c.consume()
            if (sheet.value <= 0f && !libOpen && (d < 0f || up < 0f)) up += d else dragBy(d)
        }
    }
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val white = Color.White
    val tone = MusicSettings.spotiTone(ctx)

    Box(modifier.fillMaxSize().background(Color(0xFF121212)).onSizeChanged { sheetH = it.height.toFloat().coerceAtLeast(1f) }) {
    // the library: the whole screen, edge to edge, with the mini player at the bottom
    if (libOpen) Box(Modifier.fillMaxSize()) {
        com.umutk.pulse.extras.music.SpotiMusicHome(library, onPlayTracks = { l, i -> engine.playQueue(l, i) }, Modifier.fillMaxSize(), current = cur, header = { Column {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(SpotiGreen), contentAlignment = Alignment.Center) { PIcon("music", Color.Black, 18.dp) }
                Text(tr("Your Library", "Kitaplığın"), color = white, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 12.dp))
                Box(Modifier.size(44.dp).clip(CircleShape).clickable { onSettings() }, contentAlignment = Alignment.Center) { PIcon("settings", white, 22.dp) }
            }
            // most of the player's ⋮ menu, here too: round Spotify pills in one row
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                @Composable fun pill(ic: String, en: String, trk: String, go: () -> Unit) = Row(
                    Modifier.clip(CircleShape).background(Color(0xFF2A2A2A)).clickable { go() }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon(ic, white, 18.dp); Text(tr(en, trk), color = white, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
                }
                if (cur != null) {
                    pill("notes", "Lyrics", "Sözler") { page = 1; openPlayer() }
                    pill("listView", "Queue", "Sıra") { page = 2; openPlayer() }
                    pill("heart", if (fav) "Liked" else "Like", if (fav) "Beğenildi" else "Beğen") { cur?.path?.let { com.umutk.pulse.extras.music.stats.MusicStats.toggleFavourite(ctx, it); fav = !fav } }
                    pill("share", "Share", "Paylaş") { spotiShare(ctx, title, artist) }
                    pill("open", "Open in Spotify", "Spotify'da aç") { Thread { com.umutk.pulse.extras.music.ArtCanvas.playOnSpotify(ctx.applicationContext, title, artist) }.start() }
                }
                pill("timer", "Sleep 30 min", "Uyku 30 dk") { engine.setSleep(30) }
                pill("star", "Wrapped", "Wrapped") { onRecap() }
            }
        } })
        if (cur != null) SpotiMiniBar(title, artist, cover, st.isPlaying, if (dur > 0) pos.toFloat() / dur else 0f,
            onPlay = { engine.togglePlayPause() }, onOpen = { openPlayer() },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp).then(dragMod))
    }
    if (!libOpen || sheet.value < sheetH - 1f) Box(Modifier.fillMaxSize().graphicsLayer { translationY = sheet.value }) {
        SpotiPlayerGround(cover, tone, Modifier.fillMaxSize())
        // the canvas fills the whole screen behind everything, darkened towards the bottom so the words read
        if (page == 0 && canvas != null) {
            com.umutk.pulse.extras.music.ArtCanvasLayer(canvas, st.isPlaying, Modifier.fillMaxSize(), dim = false)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = .35f), .25f to Color.Transparent, .55f to Color.Transparent, 1f to Color.Black.copy(alpha = .85f))))
        }

        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp)) {
            // top: the chevron (down to the library), what plays from, the ⋮ with every function
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).then(dragMod), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).clickable { page = 0; openLib() }, contentAlignment = Alignment.Center) { PIcon("down", white, 24.dp) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(tr("PLAYING FROM", "ÇALINAN YER").let { if (page == 1) tr("LYRICS", "SÖZLER") else if (page == 2) tr("QUEUE", "SIRA") else it },
                        color = white.copy(alpha = .75f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(cur?.album?.takeIf { it.isNotBlank() && !it.equals("<unknown>", true) } ?: tr("Your library", "Kitaplığın"), color = white, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box {
                    Box(Modifier.size(40.dp).clip(CircleShape).clickable { menu = true }, contentAlignment = Alignment.Center) { PIcon("more", white, 22.dp) }
                    DropdownMenu(menu, { menu = false }, Modifier.background(Color(0xFF282828))) {
                        @Composable fun item(ic: String, en: String, trk: String, go: () -> Unit) = DropdownMenuItem(
                            text = { Text(tr(en, trk), color = white, fontSize = 15.sp) }, leadingIcon = { PIcon(ic, white, 20.dp) }, onClick = { menu = false; go() })
                        cur?.let { t -> item("more", "Song menu", "Şarkı menüsü") { com.umutk.pulse.extras.music.SongMenus.open(t) } }
                        item("notes", "Lyrics", "Sözler") { page = if (page == 1) 0 else 1 }
                        item("listView", "Queue", "Sıra") { page = if (page == 2) 0 else 2 }
                        item("music", "Your library", "Kitaplığın") { page = 0; openLib() }
                        item("heart", if (fav) "Remove from Liked Songs" else "Add to Liked Songs", if (fav) "Beğenilenlerden çıkar" else "Beğenilen şarkılara ekle") {
                            cur?.path?.let { com.umutk.pulse.extras.music.stats.MusicStats.toggleFavourite(ctx, it); fav = !fav }
                        }
                        item("open", "Open in Spotify", "Spotify'da aç") { Thread { com.umutk.pulse.extras.music.ArtCanvas.playOnSpotify(ctx.applicationContext, title, artist) }.start() }
                        item("share", "Share", "Paylaş") { spotiShare(ctx, title, artist) }
                        cur?.takeIf { com.umutk.pulse.extras.music.OnlineArt.isOnline(it.path) }?.let { t -> item("download", "Download", "İndir") { com.umutk.pulse.extras.music.poweramp.downloadOnlineTrack(ctx, t) } }
                        item("timer", "Sleep timer: 30 min", "Uyku zamanlayıcı: 30 dk") { engine.setSleep(30) }
                        item("star", "Wrapped", "Wrapped") { onRecap() }
                        item("settings", "Settings", "Ayarlar") { onSettings() }
                    }
                }
            }

            // the middle: the cover (none when the canvas plays), else the page asked for
            Box(Modifier.weight(1f).fillMaxWidth().then(if (page == 0) dragMod else Modifier)) {
                when (page) {
                    1 -> androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
                        com.umutk.pulse.extras.lyrics.LyricsPanel(cur, pos, Modifier.weight(1f).fillMaxWidth(), onSeek = { engine.seekTo(it) })
                        com.umutk.pulse.extras.music.KaraokeBar(white, com.umutk.pulse.Look.accent)
                    }
                    2 -> LazyColumn(Modifier.fillMaxSize()) { itemsIndexed(st.queue) { i, t -> SpotiRow(t, i == st.index) { engine.playAt(i) } } }
                    else -> if (canvas == null && !land) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(white.copy(alpha = .08f)), contentAlignment = Alignment.Center) {
                            if (cover != null) Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else PIcon("music", white.copy(alpha = .5f), 72.dp)
                        }
                    }
                }
            }

            // the title and the artist at the bottom left, + on the right (green tick once liked)
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(com.umutk.pulse.extras.music.shownTitle(title), color = white, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (artist.isNotEmpty()) Text(artist, color = white.copy(alpha = .7f), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { MusicNav.artist = artist; page = 0; openLib() })
                }
                Box(Modifier.size(40.dp).clip(CircleShape).clickable { cur?.path?.let { com.umutk.pulse.extras.music.stats.MusicStats.toggleFavourite(ctx, it); fav = !fav } }, contentAlignment = Alignment.Center) {
                    if (fav) Box(Modifier.size(26.dp).clip(CircleShape).background(SpotiGreen), contentAlignment = Alignment.Center) { PIcon("check", Color.Black, 16.dp) }
                    else Box(Modifier.size(26.dp).border(1.5.dp, white.copy(alpha = .8f), CircleShape), contentAlignment = Alignment.Center) { PIcon("add", white, 16.dp) }
                }
            }
            // the thin white seek line, its times under it
            Slider(if (dur > 0) pos.toFloat() / dur else 0f, { pos = (it * dur).toInt() }, onValueChangeFinished = { engine.seekTo(pos) },
                colors = SliderDefaults.colors(thumbColor = white, activeTrackColor = white, inactiveTrackColor = white.copy(alpha = .3f)), modifier = Modifier.padding(top = 4.dp).height(22.dp))
            Row(Modifier.fillMaxWidth()) {
                Text(spMmss(pos), color = white.copy(alpha = .7f), fontSize = 11.sp)
                Spacer(Modifier.weight(1f))
                Text(spMmss(dur), color = white.copy(alpha = .7f), fontSize = 11.sp)
            }
            // shuffle, previous, the big white play, next, repeat
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).clickable { engine.player.shuffleModeEnabled = !shuffle; shuffle = !shuffle }, contentAlignment = Alignment.Center) {
                    ShuffleGlyph(if (shuffle) SpotiGreen else white, 24.dp)
                    if (shuffle) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).size(4.dp).clip(CircleShape).background(SpotiGreen))
                }
                Box(Modifier.size(52.dp).clip(CircleShape).clickable { engine.previous() }, contentAlignment = Alignment.Center) { SpEndGlyph(false, white, 30.dp) }
                Box(Modifier.size(68.dp).clip(CircleShape).background(white).clickable { engine.togglePlayPause() }, contentAlignment = Alignment.Center) {
                    PIcon(if (st.isPlaying) "pause" else "play", Color.Black, 32.dp)
                }
                Box(Modifier.size(52.dp).clip(CircleShape).clickable { engine.next() }, contentAlignment = Alignment.Center) { SpEndGlyph(true, white, 30.dp) }
                Box(Modifier.size(44.dp).clip(CircleShape).clickable {
                    // off → all → one → off
                    val n = when (repeat) { androidx.media3.common.Player.REPEAT_MODE_OFF -> androidx.media3.common.Player.REPEAT_MODE_ALL; androidx.media3.common.Player.REPEAT_MODE_ALL -> androidx.media3.common.Player.REPEAT_MODE_ONE; else -> androidx.media3.common.Player.REPEAT_MODE_OFF }
                    engine.player.repeatMode = n; repeat = n
                }, contentAlignment = Alignment.Center) {
                    val on = repeat != androidx.media3.common.Player.REPEAT_MODE_OFF
                    RepeatGlyph(if (on) SpotiGreen else white, 24.dp, one = repeat == androidx.media3.common.Player.REPEAT_MODE_ONE)
                    if (on) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).size(4.dp).clip(CircleShape).background(SpotiGreen))
                }
            }
            // devices, share, the queue
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).clickable { spotiOutputPicker(ctx) }, contentAlignment = Alignment.Center) { DevicesGlyph(white.copy(alpha = .85f), 22.dp) }
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(40.dp).clip(CircleShape).clickable { spotiShare(ctx, title, artist) }, contentAlignment = Alignment.Center) { PIcon("share", white.copy(alpha = .85f), 20.dp) }
                Box(Modifier.size(40.dp).clip(CircleShape).clickable { page = if (page == 2) 0 else 2 }, contentAlignment = Alignment.Center) { PIcon("listView", if (page == 2) SpotiGreen else white.copy(alpha = .85f), 20.dp) }
            }
        }
    }
    }
}

/** Spotify's mini player over the library: the cover, the song and the artist, play / pause, a thin progress line under it. */
@Composable
private fun SpotiMiniBar(title: String, artist: String, cover: ImageBitmap?, playing: Boolean, progress: Float, onPlay: () -> Unit, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val col = remember(cover) { spotiCoverColour(cover) }
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(androidx.compose.ui.graphics.lerp(col, Color.Black, .35f)).clickable(onClick = onOpen)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = .1f))) { cover?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(com.umutk.pulse.extras.music.shownTitle(title), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (artist.isNotEmpty()) Text(artist, color = Color.White.copy(alpha = .7f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onPlay), contentAlignment = Alignment.Center) { PIcon(if (playing) "pause" else "play", Color.White, 26.dp) }
        }
        Box(Modifier.padding(horizontal = 8.dp).fillMaxWidth().height(2.dp).clip(RoundedCornerShape(1.dp)).background(Color.White.copy(alpha = .25f))) {
            Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(Color.White))
        }
        Spacer(Modifier.height(2.dp))
    }
}

/** The ground behind the player: the blended cover (default), smoked black (black with a faint haze of the cover), or the cover's own colour fading to black like Spotify. */
@Composable
fun SpotiPlayerGround(cover: ImageBitmap?, tone: String, modifier: Modifier = Modifier) {
    val col = remember(cover) { spotiCoverColour(cover) }
    Box(modifier) {
        when (tone) {
            "black" -> {
                Box(Modifier.fillMaxSize().background(Color.Black))
                if (cover != null) com.umutk.pulse.features.SoftArt(cover, 80.dp, Modifier.fillMaxSize(), alpha = .16f)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .2f), Color.Black.copy(alpha = .75f)))))
            }
            "spotify" -> Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to col, .7f to Color(0xFF121212), 1f to Color(0xFF121212))))
            "gray" -> Box(Modifier.fillMaxSize().background(Color(0xFF121212)))
            else -> {
                Box(Modifier.fillMaxSize().background(Color(0xFF121212)))
                if (cover != null) com.umutk.pulse.features.SoftArt(cover, 48.dp, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .5f)))
            }
        }
    }
}

/** The cover's own colour, as Spotify picks it: the average of its livelier pixels, kept dark enough for white text. */
fun spotiCoverColour(cover: ImageBitmap?): Color {
    val b = cover?.let { runCatching { android.graphics.Bitmap.createScaledBitmap(it.asAndroidBitmap().let { x -> if (x.config == android.graphics.Bitmap.Config.HARDWARE) x.copy(android.graphics.Bitmap.Config.ARGB_8888, false) else x }, 12, 12, true) }.getOrNull() }
        ?: return Color(0xFF535353)
    var r = 0f; var g = 0f; var bl = 0f; var w = 0f
    val hsv = FloatArray(3)
    for (y in 0 until 12) for (x in 0 until 12) {
        val p = b.getPixel(x, y)
        android.graphics.Color.colorToHSV(p, hsv)
        val k = .15f + hsv[1] * hsv[2]
        r += android.graphics.Color.red(p) * k; g += android.graphics.Color.green(p) * k; bl += android.graphics.Color.blue(p) * k; w += k
    }
    val c = android.graphics.Color.rgb((r / w).toInt(), (g / w).toInt(), (bl / w).toInt())
    android.graphics.Color.colorToHSV(c, hsv)
    hsv[2] = hsv[2].coerceAtMost(.55f); hsv[1] = (hsv[1] * 1.1f).coerceAtMost(1f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun spMmss(ms: Int): String { val s = (ms / 1000).coerceAtLeast(0); return "%d:%02d".format(s / 60, s % 60) }

private fun spotiShare(ctx: android.content.Context, title: String, artist: String) {
    val i = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, if (artist.isNotEmpty()) "$title · $artist" else title)
    runCatching { ctx.startActivity(android.content.Intent.createChooser(i, null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** Devices: the system's output picker (Android 11+), else the Bluetooth settings. */
private fun spotiOutputPicker(ctx: android.content.Context) {
    val i = if (android.os.Build.VERSION.SDK_INT >= 30) android.content.Intent("com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG").setPackage("com.android.systemui").putExtra("package_name", ctx.packageName)
    else android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)
    runCatching { if (android.os.Build.VERSION.SDK_INT >= 30) ctx.sendBroadcast(i) else ctx.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
}

@Composable
private fun SpotiRow(t: Track, on: Boolean, onClick: () -> Unit) {
    val art = rememberTrackArt(t)
    Row(Modifier.fillMaxWidth().songClick(t, onClick).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = .08f))) { art?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(com.umutk.pulse.extras.music.shownTitle(t.title ?: t.path.substringAfterLast('/')), color = if (on) SpotiGreen else Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(t.artist.orEmpty(), color = Color.White.copy(alpha = .65f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Previous / next: a filled triangle against a bar, as Spotify draws them. */
@Composable
private fun SpEndGlyph(forward: Boolean, tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val p = Path()
        if (forward) { p.moveTo(w * .18f, h * .18f); p.lineTo(w * .7f, h * .5f); p.lineTo(w * .18f, h * .82f) }
        else { p.moveTo(w * .82f, h * .18f); p.lineTo(w * .3f, h * .5f); p.lineTo(w * .82f, h * .82f) }
        p.close(); drawPath(p, tint)
        val bx = if (forward) w * .74f else w * .14f
        drawRoundRect(tint, Offset(bx, h * .18f), Size(w * .12f, h * .64f), CornerRadius(w * .03f))
    }
}

/** Shuffle: two arrows crossing. */
@Composable
private fun ShuffleGlyph(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * .085f
        val st = Stroke(sw, cap = StrokeCap.Round)
        drawPath(Path().apply { moveTo(w * .1f, h * .28f); cubicTo(w * .45f, h * .28f, w * .5f, h * .72f, w * .82f, h * .72f) }, tint, style = st)
        drawPath(Path().apply { moveTo(w * .1f, h * .72f); cubicTo(w * .45f, h * .72f, w * .5f, h * .28f, w * .82f, h * .28f) }, tint, style = st)
        fun head(y: Float) = drawPath(Path().apply { moveTo(w * .7f, y - h * .12f); lineTo(w * .86f, y); lineTo(w * .7f, y + h * .12f) }, tint, style = st)
        head(h * .28f); head(h * .72f)
    }
}

/** Repeat: a rounded loop with an arrow; [one] adds a small 1. */
@Composable
private fun RepeatGlyph(tint: Color, size: Dp, one: Boolean) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * .085f
        val st = Stroke(sw, cap = StrokeCap.Round)
        drawRoundRect(tint, Offset(w * .12f, h * .26f), Size(w * .76f, h * .48f), CornerRadius(h * .16f), style = st)
        drawPath(Path().apply { moveTo(w * .56f, h * .14f); lineTo(w * .68f, h * .26f); lineTo(w * .56f, h * .38f) }, tint, style = st)
        if (one) {
            drawCircle(Color.Black, w * .16f, Offset(w * .5f, h * .5f))
            drawLine(tint, Offset(w * .5f, h * .4f), Offset(w * .5f, h * .6f), sw * .9f, StrokeCap.Round)
        }
    }
}

/** Devices: a speaker beside a phone, outlined. */
@Composable
private fun DevicesGlyph(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * .08f
        val st = Stroke(sw)
        drawRoundRect(tint, Offset(w * .1f, h * .14f), Size(w * .42f, h * .72f), CornerRadius(w * .06f), style = st)
        drawCircle(tint, w * .1f, Offset(w * .31f, h * .58f), style = st)
        drawCircle(tint, w * .03f, Offset(w * .31f, h * .3f))
        drawRoundRect(tint, Offset(w * .62f, h * .3f), Size(w * .28f, h * .56f), CornerRadius(w * .05f), style = st)
    }
}
