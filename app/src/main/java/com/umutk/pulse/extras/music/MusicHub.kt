package com.umutk.pulse.extras.music

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import com.umutk.pulse.Look
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PChip
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.extras.lyrics.LyricsPanel
import com.umutk.pulse.extras.music.looks.MaterialPlayer
import com.umutk.pulse.extras.music.poweramp.PowerampApp
import com.umutk.pulse.extras.music.poweramp.PowerampBackdrop
import com.umutk.pulse.extras.music.poweramp.PowerampStyle
import com.umutk.pulse.extras.music.poweramp.displayName
import com.umutk.pulse.extras.music.skin.DefaultWinampSkin
import com.umutk.pulse.extras.music.winamp.WinampClassic
import com.umutk.pulse.extras.music.winamp.WinampEqWindow
import com.umutk.pulse.extras.music.winamp.WinampPlaylistWindow
import com.umutk.pulse.extras.music.imgskin.ImgSkinPlayer
import com.umutk.pulse.extras.music.imgskin.ImgSkins
import com.umutk.pulse.extras.music.imgskin.SkinState
import androidx.compose.ui.graphics.asAndroidBitmap
import com.umutk.pulse.extras.music.wmp7.Wmp7Actions
import com.umutk.pulse.extras.music.wmp7.Wmp7Mode
import com.umutk.pulse.extras.music.wmp7.Wmp7Now
import com.umutk.pulse.extras.music.wmp7.Wmp7Player
import com.umutk.pulse.extras.music.wmp7.Wmp7Skin
import com.umutk.pulse.extras.ui.ThemeGrid
import com.umutk.pulse.extras.ui.ThemeItem
import com.umutk.pulse.tr
import kotlinx.coroutines.delay

/** The four looks, in switcher order. Material is the default. */
private enum class MusicLook(val label: String) { MATERIAL("Material"), POWERAMP("Poweramp"), WINAMP("Winamp"), WMP("Windows Media Player"), SKINS("Media skins"), BITCHORD("BitChord"), SPOTIFY("Spotify"), LYRICS("Lyrics"), CASSETTE("Cassette"), IPOD("iPod"), TURNTABLE("Turntable"), SONIC("Sonic") }

private fun prefs(c: Context) = c.getSharedPreferences("music_hub", Context.MODE_PRIVATE)

/** The cassette, iPod and turntable players have no bar of their own: this frame gives each a settings button at the top right, over the player. */
@Composable
private fun ExtraPlayerFrame(onSettings: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        content()
        Row(Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // the year in music (the recap stories), then the settings
            Box(Modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = .38f)).clickable { MusicNav.yearRecap = true }, contentAlignment = Alignment.Center) { PIcon("star", Color.White, 22.dp) }
            Box(Modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = .38f)).clickable(onClick = onSettings), contentAlignment = Alignment.Center) { PIcon("settings", Color.White, 22.dp) }
        }
    }
}

/**
 * Music host page: look switcher, library from MediaStore (permission asked once, picker as fallback), playlists with
 * M3U import/export, resume of the last queue. Playback lives in [MusicPlayerEngine] / [MusicPlaybackService].
 */
/** What a notification asks the open music page to show: "player" (the full player) or "lyrics". The page takes it and clears it. */
object MusicNav {
    var request by androidx.compose.runtime.mutableStateOf<String?>(null)
    /** An artist whose page the library opens (the player's artist line asks for it). The library takes it and clears it. */
    var artist by androidx.compose.runtime.mutableStateOf<String?>(null)
    /** An album whose page the library opens (the search page asks for it). */
    var album by androidx.compose.runtime.mutableStateOf<String?>(null)
    /** A genre whose page the library opens (the song menu asks for it). */
    var genre by androidx.compose.runtime.mutableStateOf<String?>(null)
    /** The year in music stories are asked for (from a player's menu or the settings); the music screen opens them. */
    var yearRecap by androidx.compose.runtime.mutableStateOf(false)
    /** The search text, kept while the search page is left for an artist or album page. */
    var searchQuery by androidx.compose.runtime.mutableStateOf("")
    /** When the now playing page was last pulled down to go back to a list: the search drawn under the pull (and the one it hands over to) keeps the keyboard down. */
    @Volatile var pulledBackAt = 0L
    /** True while the artist or album page was opened from the search: Back returns to the search. */
    var fromSearch = false
    /** The library asks the music screen to show the search page again. */
    var returnSearch by androidx.compose.runtime.mutableStateOf(false)
}

@Composable
fun MusicHub(onBack: () -> Unit) = com.umutk.pulse.WithPlayerFont { MusicHubBody(onBack) }

@Composable
private fun MusicHubBody(onBack: () -> Unit) {
    val ctx = LocalContext.current
    // the online suggestions are fetched in the background as soon as the player opens, so the online page does not wait
    androidx.compose.runtime.LaunchedEffect(Unit) { OnlineMusic.prefetch(ctx) }
    val engine = remember { MusicPlayerEngine.get(ctx) }
    val openTool = com.umutk.pulse.LocalOpenTool.current
    val st by engine.state.collectAsState()
    val library by MusicLibrary.tracks.collectAsState()
    // songs without a cover get one in the background, whether or not they are played (see CoverFetch.backfill)
    LaunchedEffect(library) { CoverFetch.backfill(ctx, library); OnlineTags.backfill(ctx, library); com.umutk.pulse.extras.lyrics.Lyrics.warmIndex(ctx, library); com.umutk.pulse.extras.lyrics.LyricsAuto.ensure(ctx) }
    androidx.compose.runtime.LaunchedEffect(Unit) { ExtraThemes.load(ctx) }
    // The Lyrics look is gone: a player still set to it opens on Poweramp; the default is Poweramp too.
    var look by remember { mutableStateOf(runCatching { MusicLook.valueOf(prefs(ctx).getString("look", "")!!) }.getOrDefault(MusicLook.POWERAMP).let { if (it == MusicLook.LYRICS) MusicLook.POWERAMP else it }) }
    var artBg by remember { mutableStateOf(prefs(ctx).getBoolean("artBg", false)) }
    var lyrics by remember { mutableStateOf(false) }
    var nowPlaying by remember { mutableStateOf(false) } // Material's full-screen player is open
    var playlistsOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var rev by remember { mutableIntStateOf(0) }
    var noiseOpen by remember { mutableStateOf(false) }
    var radioOpen by remember { mutableStateOf(false) }
    var recapOpen by remember { mutableStateOf(false) }
    var shelfOpen by remember { mutableStateOf(false) }
    val recapGate = com.umutk.pulse.ads.rememberAdGate(tr("Music recap", "Müzik özeti"), tr("Watch a short ad to open the recap.", "Özeti açmak için kısa bir reklam izle."), key = "recap", minutes = 30)
    var onlineOpen by remember { mutableStateOf(false) }
    var spotifyOpen by remember { mutableStateOf(false) }
    var browseOpen by remember { mutableStateOf(false) }
    var floating by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        when ((ctx as? android.app.Activity)?.intent?.getStringExtra(MusicPlaybackService.EXTRA_OPEN)) {
            "lyrics" -> if (look != MusicLook.MATERIAL) lyrics = true
            "noise" -> noiseOpen = true
            "eq" -> settingsOpen = true
        }
    }
    // a tap on the lyrics notification: the players with lyrics of their own (Material, Poweramp, Spotify, BitChord) take the request themselves; the others get the page
    val ownLyrics = look == MusicLook.MATERIAL || look == MusicLook.POWERAMP || look == MusicLook.SPOTIFY || look == MusicLook.BITCHORD
    androidx.compose.runtime.LaunchedEffect(MusicNav.request) {
        if (MusicNav.request == "lyrics" && ownLyrics) lyrics = false
        else if (MusicNav.request == "lyrics") { lyrics = true; MusicNav.request = null }
        else if (MusicNav.request == "player" && look != MusicLook.MATERIAL) MusicNav.request = null
    }
    var granted by remember { mutableStateOf(MusicLibrary.hasPermission(ctx)) }

    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) {
        if (MusicSettings.resume(ctx)) Playlists.restore(ctx, engine)
        if (!granted && !prefs(ctx).getBoolean("asked", false)) {
            prefs(ctx).edit().putBoolean("asked", true).apply()
            askPermission.launch(MusicLibrary.permission)
        }
    }
    LaunchedEffect(granted) { MusicLibrary.refresh(ctx) }
    DisposableEffect(Unit) { onDispose { engine.saveResume(); engine.equalizer.save(ctx) } }
    val hostView = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(rev, settingsOpen) {
        hostView.keepScreenOn = MusicSettings.keepScreenOn(ctx)
        onDispose { hostView.keepScreenOn = false }
    }

    val pick = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) engine.playQueue(uris.map { Track(it.toString()) })
    }
    // registered last so it takes priority: back closes the open lyrics first, and leaves the hub only when they are closed
    BackHandler(onBack = onBack)
    BackHandler(enabled = lyrics) { lyrics = false }

    val cover = rememberTrackArt(st.current)

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        // one layer: the blurred cover itself, dimmed by its alpha
        // Poweramp draws its own backdrop on the now-playing page, so this one is for the other looks only
        // the song's real moving art (Apple Music motion art, Spotify Canvas; as in BitChord) behind every look, else the blurred cover
        val realCanvas = if (artBg && look != MusicLook.POWERAMP && look != MusicLook.BITCHORD && look != MusicLook.SPOTIFY && MusicSettings.videoCanvas(ctx)) rememberArtCanvas(st.current?.title, st.current?.artist, st.current?.album, st.current?.path) else null
        if (realCanvas != null) ArtCanvasLayer(realCanvas, st.isPlaying, Modifier.fillMaxSize())
        else if (artBg && cover != null && look != MusicLook.POWERAMP && look != MusicLook.BITCHORD && look != MusicLook.SPOTIFY) com.umutk.pulse.features.SoftArt(cover, 40.dp, Modifier.fillMaxSize().alpha(.45f))
        // the Material look (its library and its player sheet) and Poweramp take the whole window: no inset, so the library seen under the
        // player while it is pulled down is the same one that stays when it closes (it used to jump in by the inset and lose the cover)
        val fullNow = look == MusicLook.POWERAMP || look == MusicLook.MATERIAL || look == MusicLook.BITCHORD || look == MusicLook.SPOTIFY || (look == MusicLook.WMP && prefs(ctx).getBoolean("wmp12", true))
        // the open player is never squeezed by the keyboard (it closes when the player opens); the lists make room for it
        val keys = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
        val fm = androidx.compose.ui.platform.LocalFocusManager.current
        LaunchedEffect(nowPlaying) { if (nowPlaying) { fm.clearFocus(); keys?.hide() } }
        val lists = look == MusicLook.MATERIAL || look == MusicLook.SPOTIFY || look == MusicLook.BITCHORD || look == MusicLook.POWERAMP
        Column(Modifier.fillMaxSize().then(if (lists && !nowPlaying) Modifier.imePadding() else Modifier).padding(horizontal = if (fullNow) 0.dp else 12.dp, vertical = if (fullNow) 0.dp else 8.dp)) {
            // the Winamp look has no bar: its window starts at the top and its SET button sits in the window
            Box(Modifier.weight(1f).fillMaxWidth()) {
              androidx.compose.runtime.key(rev) {
                when {
                    lyrics && look != MusicLook.WINAMP -> Box(Modifier.fillMaxSize()) {
                      // as Apple Music's lyrics: the cover blurred and blended behind the words, whatever the art-background setting
                      if (cover != null) {
                          com.umutk.pulse.features.SoftArt(cover, 60.dp, Modifier.fillMaxSize().alpha(.75f))
                          Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(com.umutk.pulse.pageBg.copy(alpha = .35f), com.umutk.pulse.pageBg.copy(alpha = .6f), com.umutk.pulse.pageBg.copy(alpha = .8f)))))
                      }
                      androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
                        LyricsPanel(st.current, rememberPosition(engine, st).value.first, Modifier.weight(1f).fillMaxWidth(), onSeek = { engine.seekTo(it) })
                        // Sing: the voice down (or the music down) and the key, under the lyrics
                        KaraokeBar(T.text, com.umutk.pulse.Look.accent, Modifier.navigationBarsPadding())
                      }
                    }
                    look == MusicLook.MATERIAL -> MaterialPlayer(engine, library, Modifier.fillMaxSize(), artBackground = artBg, onNowPlaying = { nowPlaying = it }, onNoise = { noiseOpen = true }, onRadio = { radioOpen = true }, onRecap = { recapGate { recapOpen = true } }, onSettings = { settingsOpen = true }, onShelf = { shelfOpen = true })
                    look == MusicLook.BITCHORD -> com.umutk.pulse.extras.music.looks.BitChordPlayer(engine, library, Modifier.fillMaxSize(), onSettings = { settingsOpen = true })
                    look == MusicLook.SPOTIFY -> com.umutk.pulse.extras.music.looks.SpotiPlayer(engine, library, Modifier.fillMaxSize(), onSettings = { settingsOpen = true }, onRecap = { MusicNav.yearRecap = true })
                    look == MusicLook.POWERAMP -> PowerampPage(engine, library, artBg, ctx, onSettings = { settingsOpen = true })
                    look == MusicLook.WINAMP -> com.umutk.pulse.extras.music.winamp.WinampScreen(engine, st, onAdd = { pick.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxSize(), onGetSkins = { openTool("extrastore") }, startLyrics = lyrics, onSettings = { settingsOpen = true })
                    look == MusicLook.CASSETTE -> ExtraPlayerFrame(onSettings = { settingsOpen = true }) { com.umutk.pulse.extras.music.cassette.CassettePlayer(engine, st, library, onOpen = { pick.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxSize(), variant = ExtraThemes.variant) }
                    look == MusicLook.IPOD -> ExtraPlayerFrame(onSettings = { settingsOpen = true }) { com.umutk.pulse.extras.music.cassette.IpodPlayer(engine, st, library, onOpen = { pick.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxSize(), variant = ExtraThemes.variant) }
                    look == MusicLook.TURNTABLE -> ExtraPlayerFrame(onSettings = { settingsOpen = true }) { com.umutk.pulse.extras.music.cassette.TurntablePlayer(engine, st, library, onOpen = { pick.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxSize(), variant = ExtraThemes.variant) }
                    look == MusicLook.SONIC -> ExtraPlayerFrame(onSettings = { settingsOpen = true }) { com.umutk.pulse.extras.music.cassette.SonicPlayer(engine, st, library, onOpen = { pick.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxSize()) }
                    look == MusicLook.LYRICS -> ExtraPlayerFrame(onSettings = { settingsOpen = true }) { com.umutk.pulse.extras.music.winamp.LyricsLookPage(engine, st, modifier = Modifier.fillMaxSize()) }
                    look == MusicLook.SKINS -> ExtraPlayerFrame(onSettings = { settingsOpen = true }) { SkinsPage(engine, st, onOpen = { pick.launch(arrayOf("audio/*")) }) }
                    // the Windows Media Player look: the new one has a Settings entry beside Show list and Lyrics, the old WMP 7 gets the round settings button of the other looks
                    else -> if (prefs(ctx).getBoolean("wmp12", true))
                        androidx.compose.runtime.CompositionLocalProvider(com.umutk.pulse.extras.music.wmp7.LocalMusicSettings provides { settingsOpen = true }) { WmpPage(engine, st, library, onOpen = { pick.launch(arrayOf("audio/*")) }, onPlaylists = { playlistsOpen = true }) }
                    else ExtraPlayerFrame(onSettings = { settingsOpen = true }) { WmpPage(engine, st, library, onOpen = { pick.launch(arrayOf("audio/*")) }, onPlaylists = { playlistsOpen = true }) }
                }
              }
            }
        }
        if (noiseOpen) Box(Modifier.fillMaxSize().background(com.umutk.pulse.pageBg)) { com.umutk.pulse.extras.whitenoise.WhiteNoiseHub(onBack = { noiseOpen = false }) }
        // radio and the music recap open from the player, in its own dark look
        if (radioOpen) Box(Modifier.fillMaxSize().background(Color.Black)) { com.umutk.pulse.extras.radio.RadioScreen({ radioOpen = false }, ink = Color.White, sub = Color.White.copy(alpha = .6f), accent = Color(0xFFC6FF3D)) }
        if (shelfOpen) AlbumShelf(engine, library) { shelfOpen = false }
        if (recapOpen) Box(Modifier.fillMaxSize()) { com.umutk.pulse.extras.music.stats.RecapScreen { recapOpen = false } }
        // the year in music: story pages over every look of the player
        if (MusicNav.yearRecap) Box(Modifier.fillMaxSize()) { com.umutk.pulse.extras.music.stats.YearRecapStory { MusicNav.yearRecap = false } }
        if (onlineOpen) Box(Modifier.fillMaxSize().background(com.umutk.pulse.pageBg)) { WebMusicHub { onlineOpen = false } }
        if (browseOpen) OnlineBrowse { browseOpen = false }
        if (spotifyOpen) Box(Modifier.fillMaxSize().background(com.umutk.pulse.pageBg)) { com.umutk.pulse.extras.spotify.SpotifyHub.Screen { spotifyOpen = false } }
        if (playlistsOpen) PlaylistsDialog(engine, st.queue) { playlistsOpen = false }
        // the song menu and its pages, over whichever skin is on
        SongMenuHost()
        // the settings are a full-screen page of their own (a dialog without the usual width limit), not a panel inside the player
        if (settingsOpen) androidx.compose.ui.window.Dialog(onDismissRequest = { settingsOpen = false; rev++ },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            var inCat by remember { mutableStateOf(false) }
            // Poweramp with "Blended" on: the settings page sits on the song's blurred cover too (dimmed, so the text reads)
            // BitChord: the settings lie on its cover-coloured mesh, white text, like its own settings sheet
            val bcSet = look == MusicLook.BITCHORD
            val blendSet = (look == MusicLook.POWERAMP && cover != null && com.umutk.pulse.extras.music.poweramp.PowerampPrefs.blended(ctx)) || bcSet
            // Spotify: the settings in Spotify's own dark grey with white text, like its settings page
            // (only over a dark look: the rows keep the look's own text colour, which a light look draws dark)
            val spSet = look == MusicLook.SPOTIFY && (0.299f * T.bg.red + 0.587f * T.bg.green + 0.114f * T.bg.blue) < .3f
            val ink = if (blendSet || spSet) Color.White else T.text
            Box(Modifier.fillMaxSize().background(if (spSet) Color(0xFF121212) else Color.Black)) {
            if (bcSet) com.umutk.pulse.extras.music.looks.BitChordBackdrop(cover, Modifier.fillMaxSize())
            else if (blendSet) cover?.let { com.umutk.pulse.features.SoftArt(it, 48.dp, Modifier.fillMaxSize().alpha(.5f)) }
            // with the art background on, the menu sits on a half-transparent dark layer so its white text reads over the cover
            Column(Modifier.fillMaxSize().background(if (spSet) Color(0xFF121212) else if (blendSet) Color.Black.copy(alpha = .35f) else T.bg).statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 12.dp, vertical = 8.dp).verticalScroll(rememberScrollState())) {
                if (!inCat) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clickable { settingsOpen = false; rev++ }, contentAlignment = Alignment.Center) { PIcon("back", ink, 22.dp) }
                    Text(if (spSet) tr("Settings", "Ayarlar") else tr("Player settings", "Oynatıcı ayarları"), color = ink, fontSize = if (spSet) 22.sp else 18.sp, fontWeight = if (spSet) FontWeight.Bold else null, modifier = Modifier.padding(start = 8.dp))
                }
                }
                // (the year story is no longer at the top of the settings; it opens from the star of the music screen)
                // the playing song's menu (play next, repeat a part, bookmarks, ringtone, TV ...): the way to it that every skin has
                val playingNow = st.current
                if (!inCat && playingNow != null) Row(Modifier.fillMaxWidth().clickable { SongMenus.open(playingNow) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("more", ink, 22.dp); Text(playingNow.title ?: playingNow.path.substringAfterLast('/'), color = ink, fontSize = 16.sp, maxLines = 1, modifier = Modifier.padding(start = 12.dp).weight(1f))
                }
                if (!inCat) Spacer(Modifier.height(8.dp))
                MusicSettingsSections(
                    engine, when (look) { MusicLook.MATERIAL, MusicLook.BITCHORD, MusicLook.SPOTIFY -> SettingsFor.MATERIAL; MusicLook.POWERAMP -> SettingsFor.POWERAMP; MusicLook.WINAMP -> SettingsFor.WINAMP; else -> SettingsFor.WMP },
                    onRescan = { MusicLibrary.refresh(ctx) },
                    onCat = { inCat = it },
                    catContent = { c ->
                        // the page of each category begins with what used to sit loose above the list
                        if (c == "look") {
                MusicThemeGallery(look, ink) { l -> look = l; lyrics = false; prefs(ctx).edit().putString("look", l.name).apply() }
                com.umutk.pulse.ExtraLookRow(ink)
                if (look == MusicLook.BITCHORD) {
                    com.umutk.pulse.extras.music.looks.BitChordPrefs.ver.intValue
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Mesh background", "Mesh arka plan"), color = ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        com.umutk.pulse.PSwitch(com.umutk.pulse.extras.music.looks.BitChordPrefs.mesh(ctx), { com.umutk.pulse.extras.music.looks.BitChordPrefs.setMesh(ctx, it) })
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Blur unfocused lyrics", "Odak dışı sözleri bulanıklaştır"), color = ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        com.umutk.pulse.PSwitch(com.umutk.pulse.extras.music.looks.BitChordPrefs.lyricsBlur(ctx), { com.umutk.pulse.extras.music.looks.BitChordPrefs.setLyricsBlur(ctx, it) })
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Art background", "Kapak arka planı"), color = ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    com.umutk.pulse.PSwitch(artBg, { artBg = it; prefs(ctx).edit().putBoolean("artBg", it).apply() })
                }
                        }
                        if (c == "library") {
                Text(tr("Music", "Müzik"), color = Look.accent, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
                Row(Modifier.fillMaxWidth().clickable { settingsOpen = false; pick.launch(arrayOf("audio/*")) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("folder", ink, 22.dp); Text(tr("Add music", "Müzik ekle"), color = ink, fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp))
                }
                Row(Modifier.fillMaxWidth().clickable { settingsOpen = false; playlistsOpen = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("newfolder", ink, 22.dp); Text(tr("Playlists", "Çalma listeleri"), color = ink, fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp))
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("search", ink, 22.dp); Text(tr("Floating lyrics search", "Yüzen söz araması"), color = ink, fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp).weight(1f))
                    com.umutk.pulse.PSwitch(floating, { floating = it; if (it) com.umutk.pulse.extras.lyrics.FloatingLyricsSearch.show(ctx) else com.umutk.pulse.extras.lyrics.FloatingLyricsSearch.hide(ctx) })
                }
                // YouTube Music and Spotify are rows of the library itself (no second way in from here); Spotify's row shows when it is switched on
                var libSp by remember { mutableStateOf(prefs(ctx).getBoolean("libSpotify", false)) }
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("heart", ink, 22.dp); Text(tr("Spotify in the library", "Kütüphanede Spotify"), color = ink, fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp).weight(1f))
                    com.umutk.pulse.PSwitch(libSp, { libSp = it; prefs(ctx).edit().putBoolean("libSpotify", it).apply() })
                }
                if (!granted) Row(Modifier.fillMaxWidth().clickable { askPermission.launch(MusicLibrary.permission) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("search", ink, 22.dp); Text(tr("Scan the phone's music", "Telefondaki müziği tara"), color = ink, fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp))
                }
                        }
                        if (c == "misc") {
                Text(tr("Background", "Arka plan"), color = Look.accent, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
                com.umutk.pulse.extras.watchdog.BatteryExemptionButton()
                Spacer(Modifier.height(8.dp))
                        }
                    },
                )
                Spacer(Modifier.height(24.dp))
            }
            }
        }
    }
}

@Composable
private fun PowerampPage(engine: MusicPlayerEngine, library: List<Track>, artBg: Boolean, ctx: Context, onSettings: () -> Unit) {
    // skins carry their own backdrop (Album art, Glass...), the page-level art switch does not apply here
    com.umutk.pulse.extras.music.poweramp.PowerampPlayer(engine, library, art = { trackArt(ctx, it) }, modifier = Modifier.fillMaxSize(), onSettings = onSettings)
}

/** Position and duration polled from the engine, which has no position flow. */
@Composable
private fun rememberPosition(engine: MusicPlayerEngine, st: PlaybackState): State<Pair<Int, Int>> {
    val s = remember { mutableStateOf(0 to 0) }
    LaunchedEffect(st.current, st.isPlaying) {
        while (true) {
            s.value = engine.positionMs to engine.durationMs
            delay(if (st.isPlaying) 120L else 1000L)
        }
    }
    return s
}

/** Winamp main window with its playlist and EQ windows stacked under it. */
@Composable
private fun WinampPage(engine: MusicPlayerEngine, st: PlaybackState, onEject: () -> Unit) {
    val (pos, dur) = rememberPosition(engine, st).value
    var showPl by remember { mutableStateOf(true) }
    var showEq by remember { mutableStateOf(false) }
    var volume by remember { mutableStateOf(engine.player.volume) }
    val eq = engine.equalizer
    var eqOn by remember { mutableStateOf(eq.enabled) }
    var levels by remember { mutableStateOf(eq.bandLevels) }
    Column(Modifier.fillMaxSize().horizontalScroll(rememberScrollState()).verticalScroll(rememberScrollState())) {
        WinampClassic(
            skin = DefaultWinampSkin,
            track = st.current,
            playing = st.isPlaying,
            positionMs = pos,
            durationMs = dur,
            levels = List(19) { 0f }, // no visualiser source is wired
            volume = volume,
            onPrev = engine::previous,
            onPlay = { engine.play() },
            onPause = engine::pause,
            onStop = { engine.pause(); engine.seekTo(0) },
            onNext = engine::next,
            onEject = onEject,
            onSeek = { engine.seekTo(it) },
            onVolume = { volume = it; engine.player.volume = it },
            onTogglePlaylist = { showPl = !showPl },
            onToggleEq = { showEq = !showEq; levels = eq.bandLevels },
        )
        if (showEq) WinampEqWindow(
            skin = DefaultWinampSkin,
            enabled = eqOn,
            bandHz = eq.centerFrequenciesHz,
            range = eq.levelRange,
            levels = levels,
            presets = eq.presetNames,
            onEnabled = { eqOn = it; eq.setEnabled(it) },
            onBand = { b, mb -> eq.setBandLevel(b, mb); levels = eq.bandLevels },
            onPreset = { eq.usePreset(it); levels = eq.bandLevels },
            onClose = { showEq = false },
        )
        if (showPl) WinampPlaylistWindow(DefaultWinampSkin, st.queue, st.index, onPick = engine::playAt, onClose = { showPl = false })
    }
}

/** Windows Media Player 7: the nav tree switches between the visualisation, the library list and the playlists dialog. */
@Composable
private fun WmpPage(engine: MusicPlayerEngine, st: PlaybackState, library: List<Track>, onOpen: () -> Unit, onPlaylists: () -> Unit) {
    val (pos, dur) = rememberPosition(engine, st).value
    // Windows Media Player 12 (the new look, the default): the song, its real artist and cover, the glossy play button; the old WMP 7 below is the other choice (Settings > Look)
    val wctx = LocalContext.current
    if (prefs(wctx).getBoolean("wmp12", true)) {
        val t = st.current
        val cover by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, t?.path) {
            value = t?.let { tr0 -> kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { com.umutk.pulse.extras.music.poweramp.PowerampCovers.saved(wctx, tr0.path) ?: trackArt(wctx, tr0) }.getOrNull() } }
        }
        val artist = remember(t?.path) { t?.artistFor(wctx).orEmpty() }
        // shuffle and repeat as the phone's player has them now (a press goes to the next mode of PlayModes)
        var repeat by remember { mutableIntStateOf(engine.player.repeatMode) }
        val winMax = com.umutk.pulse.extras.launcher.LocalDesktopWin.current?.max == true
        com.umutk.pulse.extras.music.wmp7.Wmp12Player(
            title = t?.displayName().orEmpty(), artist = artist, album = t?.album, cover = cover, playing = st.isPlaying, pos = pos.toInt(), dur = dur.toInt(),
            onPrev = engine::previous, onPlayPause = engine::togglePlayPause, onNext = engine::next, onStop = { engine.pause(); engine.seekTo(0) }, onSeek = { engine.seekTo(it) },
            queue = st.queue, current = st.index, onPick = engine::playAt,
            library = library,
            albumCover = { path -> library.firstOrNull { it.path == path }?.let { tr1 -> kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { com.umutk.pulse.extras.music.poweramp.PowerampCovers.saved(wctx, tr1.path) ?: trackArt(wctx, tr1) }.getOrNull() } } },
            onPlayTracks = { l, at -> if (l.isNotEmpty()) engine.playQueue(l, at) },
            playlists = remember { com.umutk.pulse.extras.music.Playlists.names(wctx) }, loadPlaylist = { n -> com.umutk.pulse.extras.music.Playlists.load(wctx, n) },
            shuffleOn = com.umutk.pulse.extras.music.PlayModes.shuffle != com.umutk.pulse.extras.music.ShuffleKind.OFF, repeat = repeat,
            onShuffle = { com.umutk.pulse.extras.music.PlayModes.cycleShuffle(wctx) }, onRepeat = { repeat = com.umutk.pulse.extras.music.PlayModes.cycleRepeat(wctx) },
            maximized = winMax,
            fluent = false, mica = false,
        )
        return
    }
    var mode by remember { mutableStateOf(Wmp7Mode.FULL) }
    var nav by remember { mutableIntStateOf(0) }
    val navLabels = listOf(tr("Now Playing", "Çalıyor"), tr("Media Library", "Ortam Kitaplığı"), tr("Playlists", "Çalma listeleri"))
    val skin = Wmp7Skin.All.getOrElse(prefs(LocalContext.current).getInt("wmp_skin", 0)) { Wmp7Skin.Default }
    Box(Modifier.fillMaxSize()) {
        Wmp7Player(
            mode = mode,
            skin = skin,
            now = Wmp7Now(st.current?.displayName().orEmpty(), st.current?.shownArtist().orEmpty(), st.isPlaying, pos, dur, rememberLevels(16).value),
            menus = listOf(tr("File", "Dosya"), tr("View", "Görünüm"), tr("Play", "Yürüt")),
            nav = navLabels,
            navSelected = nav,
            actions = Wmp7Actions(
                onPrev = engine::previous, onPlayPause = engine::togglePlayPause,
                onStop = { engine.pause(); engine.seekTo(0) }, onNext = engine::next, onSeek = { engine.seekTo(it) },
                onMode = { mode = it },
                onMenu = { i -> when (i) { 0 -> onOpen(); 1 -> mode = if (mode == Wmp7Mode.FULL) Wmp7Mode.COMPACT else Wmp7Mode.FULL; else -> engine.togglePlayPause() } },
                onNav = { i -> nav = i; if (i == 2) onPlaylists() },
            ),
            modifier = Modifier.fillMaxSize(),
        )
        if (nav == 1 && mode == Wmp7Mode.FULL) {
            LazyColumn(Modifier.padding(start = 160.dp).fillMaxSize().background(skin.treeBg)) {
                item { RecommendationHome(library, st.current, skin.treeText, skin.sub, skin.vizBg, skin.accent, round = false, onPlay = { engine.playQueue(library, it); nav = 0 }, onQueue = { l, i -> engine.playQueue(l, i); nav = 0 }) }
                itemsIndexed(library) { i, t ->
                    val art = rememberTrackArt(t)
                    Row(Modifier.fillMaxWidth().clickable { engine.playQueue(library, i); nav = 0 }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (art != null) Image(art, null, Modifier.size(24.dp), contentScale = ContentScale.Crop)
                        Spacer(Modifier.width(8.dp))
                        Text(t.displayName(), color = skin.treeText, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** Theme families of the music picker, in gallery order. */
private enum class ThemeFamily(val en: String, val turkish: String, val look: MusicLook) {
    MATERIAL("Material", "Material", MusicLook.MATERIAL),
    POWERAMP("Poweramp", "Poweramp", MusicLook.POWERAMP),
    BITCHORD("BitChord", "BitChord", MusicLook.BITCHORD),
    SPOTIFY("Spotify", "Spotify", MusicLook.SPOTIFY),
    WINAMP("Winamp", "Winamp", MusicLook.WINAMP),
    WMP("Windows Media Player 7", "Windows Media Player 7", MusicLook.WMP),
    SKINS("Media Player skins", "Medya oynatıcı kaplamaları", MusicLook.SKINS),
    SONIC("Sonic", "Sonic", MusicLook.SONIC),
    EXTRA("Extra themes", "Ek temalar", MusicLook.CASSETTE),
}

/** Look choice: family titles on top, only the chosen family's themes below. */
@Composable
private fun MusicThemeGallery(look: MusicLook, ink: Color, onLook: (MusicLook) -> Unit) {
    val ctx = LocalContext.current
    var wmp by remember { mutableIntStateOf(prefs(ctx).getInt("wmp_skin", 0)) }
    var skinPick by remember { mutableIntStateOf(prefs(ctx).getInt("img_skin", 0)) }
    var family by remember { mutableStateOf(ThemeFamily.values().firstOrNull { it.look == look } ?: ThemeFamily.EXTRA) }
    val scheme = MaterialTheme.colorScheme
    // the extra themes are three players: the one the saved extra theme names (an iPod chosen before stays an iPod, it does not turn into a cassette)
    fun extraLook() = when (ExtraThemes.kind) { ExtraThemes.Kind.IPOD -> MusicLook.IPOD; ExtraThemes.Kind.TURNTABLE -> MusicLook.TURNTABLE; else -> MusicLook.CASSETTE }
    fun pick(f: ThemeFamily) { family = f; val target = if (f == ThemeFamily.EXTRA) extraLook() else f.look; if (target != look) onLook(target) }
    Text(tr("Look", "Görünüm"), color = Look.accent, fontSize = 12.sp)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Bottom) {
        ThemeFamily.values().forEach { f ->
            val on = f == family
            Column(Modifier.clickable { pick(f) }, horizontalAlignment = Alignment.CenterHorizontally) {
                familyMini(f, scheme)?.let { m ->
                    val shape = RoundedCornerShape(5.dp)
                    MiniLook(m, Modifier.size(44.dp, 30.dp).clip(shape)
                        .border(if (on) BorderStroke(2.dp, Look.accent) else BorderStroke(1.dp, ink.copy(alpha = .3f)), shape))
                }
                // a long name goes on to a second line instead of stretching the one line of the row
                Text(tr(f.en, f.turkish), modifier = Modifier.widthIn(max = 96.dp), minLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = if (on) Look.accent else ink.copy(alpha = .6f), fontSize = 14.sp, maxLines = 2,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
    when (family) {
        ThemeFamily.WINAMP -> com.umutk.pulse.extras.music.winamp.WinampSkinSettings()
        ThemeFamily.WMP -> WmpSkinGrid(wmp) { wmp = it; prefs(ctx).edit().putInt("wmp_skin", it).apply() }
        // Material, Poweramp, BitChord and Sonic: one look each, shown as its own preview like the others
        ThemeFamily.MATERIAL, ThemeFamily.POWERAMP, ThemeFamily.BITCHORD, ThemeFamily.SPOTIFY, ThemeFamily.SONIC -> familyMini(family, scheme)?.let { m ->
            ThemeGrid(listOf(ThemeItem(family.name, tr(family.en, family.turkish)) { MiniLook(m, Modifier.fillMaxSize()) }), family.name, onSelect = { pick(family) })
        }
        ThemeFamily.SKINS -> ImgSkinGrid(skinPick) { skinPick = it; prefs(ctx).edit().putInt("img_skin", it).apply() }
        // the extra themes: cassettes, iPods and turntables in several colours, in one grid
        ThemeFamily.EXTRA -> ThemeGrid(ExtraThemes.items(), ExtraThemes.key, onSelect = { k ->
            ExtraThemes.set(ctx, k)
            onLook(when (ExtraThemes.kind) { ExtraThemes.Kind.IPOD -> MusicLook.IPOD; ExtraThemes.Kind.TURNTABLE -> MusicLook.TURNTABLE; else -> MusicLook.CASSETTE })
        })
    }
}

/** Colours of one miniature look: background, screen panel, accent and dim text. */
private class MiniColors(val bg: Brush, val panel: Color, val accent: Color, val dim: Color)

/** Miniature colours of a family. Poweramp has none here (it shows no sub-content). */
private fun familyMini(f: ThemeFamily, scheme: ColorScheme): MiniColors? = when (f) {
    ThemeFamily.MATERIAL -> MiniColors(SolidColor(scheme.surface), scheme.surfaceVariant, scheme.primary, scheme.onSurfaceVariant)
    ThemeFamily.WINAMP -> MiniColors(SolidColor(Color(0xFF2B2B2B)), Color.Black, Color(0xFF00FF40), Color(0xFF8A8A8A))
    ThemeFamily.WMP -> wmpMini(Wmp7Skin.Default)
    ThemeFamily.SKINS -> MiniColors(SolidColor(Color(0xFFD65DA8)), Color(0xFF2AA89E), Color.White, Color(0xFFFFE0F0))
    // Sonic: black, glowing white lines and its orange
    ThemeFamily.SONIC -> MiniColors(SolidColor(Color.Black), Color(0xFF0B0B0B), Color(0xFFF05A24), Color.White.copy(alpha = .8f))
    // the Poweramp look: black, a dark panel and its blue accent
    ThemeFamily.POWERAMP -> MiniColors(SolidColor(Color.Black), Color(0xFF14161A), Color(0xFF2E8BFF), Color.White.copy(alpha = .5f))
    // BitChord: the cover-coloured mesh, white text
    ThemeFamily.BITCHORD -> MiniColors(Brush.linearGradient(listOf(Color(0xFF5B2A86), Color(0xFFB0306A), Color(0xFF1A3A6B))), Color.White.copy(alpha = .14f), Color.White, Color.White.copy(alpha = .7f))
    // Spotify: its near-black, a grey panel, the green
    ThemeFamily.SPOTIFY -> MiniColors(Brush.verticalGradient(listOf(Color(0xFF3E3E3E), Color(0xFF121212))), Color(0xFF282828), Color(0xFF1DB954), Color.White.copy(alpha = .7f))
    // the cassette look: the yellow deck, the cream label and the dark keys
    ThemeFamily.EXTRA -> MiniColors(SolidColor(Color(0xFFF9C513)), Color(0xFFF4EFDC), Color(0xFF16130A), Color(0xFF3C4147))
}

/** A Windows Media Player 7 skin's own frame, visualisation and seek colours; flat, no gradient. */
private fun wmpMini(sk: Wmp7Skin) = MiniColors(SolidColor(sk.frame), sk.vizBg, sk.seekFill, sk.sub)

/** Miniature of a look: background, screen panel with cover, text lines, seek bar and play dot. No text. */
@Composable
private fun MiniLook(m: MiniColors, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(m.bg)
        drawRoundRect(m.panel, Offset(w * .08f, h * .1f), Size(w * .84f, h * .58f), CornerRadius(h * .06f))
        drawRect(m.accent.copy(alpha = .85f), Offset(w * .14f, h * .18f), Size(h * .3f, h * .3f))
        for (i in 0 until 3) {
            val y = h * (.24f + i * .11f)
            drawLine(if (i == 0) m.accent else m.dim, Offset(w * .52f, y), Offset(w * .84f, y), h * .04f, StrokeCap.Round)
        }
        drawLine(m.dim.copy(alpha = .4f), Offset(w * .14f, h * .8f), Offset(w * .86f, h * .8f), h * .04f, StrokeCap.Round)
        drawLine(m.accent, Offset(w * .14f, h * .8f), Offset(w * .5f, h * .8f), h * .04f, StrokeCap.Round)
        drawCircle(m.accent, h * .07f, Offset(w * .5f, h * .92f))
    }
}

/** The Windows Media Player 7 skins as miniature previews in the shared grid; each skin draws its own colours. */
@Composable
private fun WmpSkinGrid(selected: Int, onPick: (Int) -> Unit) {
    ThemeGrid(Wmp7Skin.All.mapIndexed { i, sk -> ThemeItem("$i", sk.name) { MiniLook(wmpMini(sk), Modifier.fillMaxSize()) } }, "$selected", onSelect = { onPick(it.toInt()) })
}

/** The picture skins as their own pictures in the shared grid. */
@Composable
private fun ImgSkinGrid(selected: Int, onPick: (Int) -> Unit) {
    val ctx = LocalContext.current
    ThemeGrid(ImgSkins.all.mapIndexed { i, sk ->
        ThemeItem("$i", sk.name) {
            val id = ctx.resources.getIdentifier("wms_prev${i + 1}", "drawable", ctx.packageName)
            if (id != 0) Image(androidx.compose.ui.res.painterResource(id), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        }
    }, "$selected", onSelect = { onPick(it.toInt()) })
}

/** A picture skin as the player: the window fitted in the page, the keys of the picture working. A tap on the display shows the visualiser. */
@Composable
private fun SkinsPage(engine: MusicPlayerEngine, st: PlaybackState, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val (pos, dur) = rememberPosition(engine, st).value
    var vis by remember { mutableStateOf(false) }
    val skin = ImgSkins.all.getOrElse(prefs(ctx).getInt("img_skin", 0)) { ImgSkins.all[0] }
    val art = rememberTrackArt(st.current)
    val levels by rememberLevels(16)
    val clock by androidx.compose.runtime.produceState(0f) { while (true) { delay(80); value += .08f } }
    val state = SkinState(st.current?.displayName().orEmpty(), st.current?.shownArtist().orEmpty(), st.isPlaying, pos.toLong(), dur.toLong(), art?.asAndroidBitmap(), clock, if (vis) levels else null)
    ImgSkinPlayer(
        skin, state,
        onHit = { id -> when (id) { "prev" -> engine.previous(); "next" -> engine.next(); "play" -> engine.togglePlayPause(); "stop" -> { engine.pause(); engine.seekTo(0) }; "open" -> onOpen(); "vis" -> vis = !vis } },
        onSeek = { f -> if (dur > 0) engine.seekTo((f * dur).toInt()) },
        modifier = Modifier.fillMaxSize().padding(12.dp),
    )
}

/** Named playlists: save the queue, load or delete one, import and export M3U8 through the picker. */
@Composable
private fun PlaylistsDialog(engine: MusicPlayerEngine, queue: List<Track>, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var names by remember { mutableStateOf(Playlists.names(ctx)) }
    var name by remember { mutableStateOf("") }
    val import = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { uri ->
        if (uri != null) Playlists.import(ctx, uri).takeIf { it.isNotEmpty() }?.let { engine.playQueue(it); onClose() }
    }
    val export = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.CreateDocument("audio/x-mpegurl")) { uri ->
        if (uri != null) runCatching { Playlists.export(ctx, uri, queue) }
    }
    WinAlert(
        onDismissRequest = onClose,
        title = { Text(tr("Playlists", "Çalma listeleri"), color = T.text) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(name, { name = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row {
                    PButton(tr("Save queue", "Kuyruğu kaydet"), compact = true) {
                        if (name.isNotBlank() && queue.isNotEmpty()) { Playlists.save(ctx, name, queue); names = Playlists.names(ctx); name = "" }
                    }
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.size(36.dp).clickable { import.launch(arrayOf("*/*")) }, contentAlignment = Alignment.Center) { PIcon("newfolder", T.text, 20.dp) }
                    Box(Modifier.size(36.dp).clickable { if (queue.isNotEmpty()) export.launch("queue.m3u8") }, contentAlignment = Alignment.Center) { PIcon("download", T.text, 20.dp) }
                }
                names.forEach { n ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(n, color = T.text, fontSize = 14.sp, maxLines = 1,
                            modifier = Modifier.weight(1f).clickable { Playlists.load(ctx, n).takeIf { it.isNotEmpty() }?.let { engine.playQueue(it); onClose() } }.padding(vertical = 8.dp))
                        Box(Modifier.size(36.dp).clickable { Playlists.delete(ctx, n); names = Playlists.names(ctx) }, contentAlignment = Alignment.Center) { PIcon("delete", T.text, 20.dp) }
                    }
                }
            }
        },
        confirmButton = { PButton("OK", onClick = onClose) },
    )
}

