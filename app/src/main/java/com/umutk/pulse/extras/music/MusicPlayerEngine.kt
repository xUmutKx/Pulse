package com.umutk.pulse.extras.music

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Timeline
import androidx.media3.common.Tracks
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.umutk.pulse.extras.watchdog.QuickTileContract
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlaybackState(
    val current: Track? = null,
    val index: Int = -1,
    val isPlaying: Boolean = false,
    val queue: List<Track> = emptyList(),
)

/**
 * Media3 player for the queue. The ExoPlayer's own playlist is the queue. ExoPlayer handles audio focus,
 * headphone unplug and the wake lock. [MusicPlaybackService] shares this player as a MediaSession, so
 * playback continues in the background and shows the media notification.
 * Use [get] from the main thread only: ExoPlayer must be touched from its looper's thread.
 */
class MusicPlayerEngine private constructor(context: Context) {

    private val app = context.applicationContext

    val player: ExoPlayer = ExoPlayer.Builder(app)
        .setRenderersFactory(object : DefaultRenderersFactory(app) {
            override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enableAudioTrackPlaybackParams: Boolean): AudioSink =
                DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf<AudioProcessor>(AudioGain.processor, Karaoke.processor, SoftEq.processor, MusicLevels.processor))
                    .build()
        })
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
            /* handleAudioFocus = */ true,
        )
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_LOCAL)
        .build().also { com.umutk.pulse.extras.buds.AudioOuts.bind(app, "music", it) }

    val equalizer = Equalizer().also { it.restore(app) }

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    // Binding to the service starts it, so the notification and background playback run without the UI open.
    private var binding: com.google.common.util.concurrent.ListenableFuture<MediaController>? = null
    /** The playback service is made (again) for the notification and background play; called at start and whenever play is asked for. */
    private fun bind() {
        if (binding == null) binding = MediaController.Builder(app, SessionToken(app, ComponentName(app, MusicPlaybackService::class.java))).buildAsync()
    }
    /**
     * The idle playback service ended (MusicPlaybackService.idleStop): the link to it goes too, or Android never closes a bound service and it stayed
     * "running" all day with nothing playing. The next play binds it again.
     */
    fun unbind() {
        if (player.playWhenReady) return
        binding?.let { MediaController.releaseFuture(it) }
        binding = null
    }

    // ---- sound settings: pre-amp, ReplayGain, fade between tracks, sleep timer ----
    private var rgTrackDb: Float? = null
    private var rgAlbumDb: Float? = null
    private var xfadeSec = 0
    private var rgMode = 0
    private var rgFallback = -6
    private var preampDb = 0
    private var sleepEndAt = 0L
    private val _sleep = MutableStateFlow(0L)
    /** 0 none, -1 stops after this track, else milliseconds left. */
    val sleepLeftMs: StateFlow<Long> = _sleep.asStateFlow()

    /** Re-reads [MusicSettings]; call after the settings page changed something. */
    fun reloadSettings() {
        xfadeSec = MusicSettings.crossfade(app)
        rgMode = MusicSettings.replayGain(app)
        rgFallback = MusicSettings.rgFallback(app)
        preampDb = MusicSettings.preamp(app)
        player.setHandleAudioBecomingNoisy(MusicSettings.pauseOnUnplug(app))
        player.setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), MusicSettings.audioFocus(app))
        player.skipSilenceEnabled =MusicSettings.skipSilence(app)
        val sp = MusicSettings.speed(app)
        player.playbackParameters = PlaybackParameters(sp, if (MusicSettings.pitchFollows(app)) sp else 1f)
        applyGain()
    }

    private fun applyGain() {
        val rg = when (rgMode) {
            1 -> rgTrackDb ?: rgAlbumDb ?: rgFallback.toFloat()
            2 -> rgAlbumDb ?: rgTrackDb ?: rgFallback.toFloat()
            else -> 0f
        }
        AudioGain.gain = Math.pow(10.0, ((preampDb + rg) / 20.0)).toFloat().coerceAtMost(4f)
    }

    private fun readReplayGain(t: Tracks) {
        var tr: Float? = null; var al: Float? = null
        val re = Regex("(?i)replaygain_(track|album)_gain\\D*?(-?\\d+(?:[.,]\\d+)?)")
        for (g in t.groups) {
            if (g.type != C.TRACK_TYPE_AUDIO) continue
            for (i in 0 until g.length) {
                val m = g.getTrackFormat(i).metadata ?: continue
                for (k in 0 until m.length()) {
                    val hit = re.find(m.get(k).toString()) ?: continue
                    val v = hit.groupValues[2].replace(',', '.').toFloatOrNull() ?: continue
                    if (hit.groupValues[1].equals("track", true)) tr = v else al = v
                }
            }
        }
        rgTrackDb = tr; rgAlbumDb = al
        applyGain()
    }

    /** Stops playback after [minutes] (fading the last 10 s) or after the current track when [endOfTrack]. 0 cancels. */
    fun setSleep(minutes: Int, endOfTrack: Boolean = false) {
        sleepEndAt = if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L
        player.pauseAtEndOfMediaItems = endOfTrack
        AudioGain.sleepFade = 1f
        _sleep.value = if (endOfTrack) -1L else if (minutes > 0) minutes * 60_000L else 0L
    }

    // ---- crossfade: the next track starts on a second player a few seconds before this one ends, and the two swap over ----
    private var xp: ExoPlayer? = null
    private var crossing = false
    private var crossIdx = -1
    private var crossX = 1L
    // once the incoming song is the louder one the screens already show it (art, colours, title move over), so it never looks like the old song is still on
    private var showNext = false
    private val HANDOVER_MS = 150L

    private fun crossPlayer(): ExoPlayer = xp ?: ExoPlayer.Builder(app)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), false)
        .setHandleAudioBecomingNoisy(false)
        .setWakeMode(C.WAKE_MODE_NONE)
        .build().also { xp = it }

    // Automix: the beat grids of the playing song's tail and the next song's head, read in the background while the song plays
    @Volatile private var mixCur: AutoMix.Beat? = null
    @Volatile private var mixNext: AutoMix.Beat? = null
    private var mixFor = ""
    private var mixRate = 1f
    private fun prepareMix() {
        if (!AutoMix.on(app)) return
        val idx = player.nextMediaItemIndex
        val cu = player.currentMediaItem?.localConfiguration?.uri ?: return
        val nu = if (idx == C.INDEX_UNSET) null else player.getMediaItemAt(idx).localConfiguration?.uri
        val d = player.duration
        val tag = "$cu|$nu"
        if (tag == mixFor || d <= 0 || nu == null) return
        mixFor = tag; mixCur = null; mixNext = null
        Thread {
            val a = AutoMix.analyze(app, cu, -20_000L, d)
            val b = AutoMix.analyze(app, nu, 0L, 0L)
            if (mixFor == tag) { mixCur = a; mixNext = b }
        }.apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start()
    }

    private fun startCrossfade(x: Long) {
        val idx = player.nextMediaItemIndex
        if (idx == C.INDEX_UNSET) return
        val ca = mixCur; val cb = mixNext
        if (AutoMix.on(app) && AutoMix.cut(app) && ca != null && cb != null) {
            // DJ cut: on the playing song's next beat the next song starts at its own first beat, no blend
            val pos = player.currentPosition
            val wait = (AutoMix.nextBeat(ca, pos + 120) - pos).coerceIn(0L, 2000L)
            crossing = true
            main2.postDelayed({ if (crossing) { crossing = false; player.volume = 1f; player.seekTo(idx, cb.beatMs.coerceAtLeast(0L)) } }, wait)
            return
        }
        val nx = crossPlayer()
        nx.setMediaItem(player.getMediaItemAt(idx))
        val a = mixCur; val b = mixNext
        val mix = AutoMix.on(app) && a != null && b != null
        mixRate = if (mix) AutoMix.ratio(a!!, b!!) else 1f
        val base = player.playbackParameters
        nx.playbackParameters = PlaybackParameters(base.speed * mixRate, base.pitch * mixRate)
        nx.volume = 0f
        crossing = true; crossIdx = idx; crossX = x
        if (mix) {
            // the next song's first beat lands on the playing song's next beat
            val pos = player.currentPosition
            val wait = (AutoMix.nextBeat(a!!, pos + 120) - pos).coerceIn(0L, 2000L)
            nx.seekTo(b!!.beatMs.coerceAtLeast(0L))
            nx.prepare()
            main2.postDelayed({ if (crossing) nx.play() }, wait)
        } else { nx.prepare(); nx.play() }
        main2.removeCallbacks(xTick)
        main2.post(xTick)
    }

    /** Ramps the two players against each other; at the end of this track the next one takes over at the same place. */
    private val xTick = object : Runnable {
        override fun run() {
            if (!crossing) return
            val d = player.duration
            if (d <= 0 || !player.isPlaying) { cancelCrossfade(); return }
            val left = d - player.currentPosition
            if (left <= HANDOVER_MS) { handover(); return }
            val k = (left.toFloat() / crossX).coerceIn(0f, 1f)
            if (k < .5f && !showNext) { showNext = true; publish() }
            if (mixRate != 1f) {
                // equal-power blend, and the incoming song eases back from the matched tempo to its own as it takes over
                player.volume = kotlin.math.sin(k * Math.PI / 2).toFloat()
                crossPlayer().volume = kotlin.math.cos(k * Math.PI / 2).toFloat()
                val r = 1f + (mixRate - 1f) * k.coerceAtLeast(0f)
                val base = player.playbackParameters
                crossPlayer().playbackParameters = PlaybackParameters(base.speed * r, base.pitch * r)
            } else {
                player.volume = k
                crossPlayer().volume = 1f - k
            }
            main2.postDelayed(this, 40L)
        }
    }

    private fun handover() {
        val at = crossPlayer().currentPosition
        crossing = false
        showNext = false
        main2.removeCallbacks(xTick)
        xp?.stop()
        xp?.clearMediaItems()
        player.volume = 1f
        player.seekTo(crossIdx, at)
    }

    /** Stops a crossfade in progress (pause, skip, a seek): this track carries on alone at full volume. */
    private fun cancelCrossfade() {
        if (!crossing) return
        crossing = false
        if (showNext) { showNext = false; publish() }
        main2.removeCallbacks(xTick)
        xp?.stop()
        xp?.clearMediaItems()
        player.volume = 1f
    }

    private val ticker = object : Runnable {
        override fun run() {
            if (player.isPlaying) {
                // the track's start fades in; its end is the crossfade: the next track starts while this one falls silent
                val d = player.duration
                val p = player.currentPosition
                // Automix takes a longer, DJ-style blend (at least 8 s); the beat grids are read early
                val mixOn = AutoMix.on(app)
                if (mixOn && d > 0 && d - p < 60_000L) prepareMix()
                val x = minOf(if (mixOn) maxOf(xfadeSec, 8) * 1000L else xfadeSec * 1000L, if (d > 0) d / 3 else 0L)
                AudioGain.fade = if (x <= 0 || d <= 0) 1f else minOf(1f, (p + 300L).toFloat() / x).coerceIn(0f, 1f)
                if (!crossing && x > 0 && d > 0 && d - p <= x && d - p > HANDOVER_MS && player.hasNextMediaItem() &&
                    player.repeatMode != Player.REPEAT_MODE_ONE && !player.pauseAtEndOfMediaItems) startCrossfade(x)
                if (sleepEndAt > 0) {
                    val left = sleepEndAt - System.currentTimeMillis()
                    val finish = MusicSettings.sleepFinishTrack(app)
                    _sleep.value = left.coerceAtLeast(0L)
                    // the last ten seconds fade out, unless the timer waits for the track to end (then the music plays on at full volume)
                    AudioGain.sleepFade = if (finish) 1f else (left / 10_000f).coerceIn(0f, 1f)
                    if (left <= 0) {
                        sleepEndAt = 0
                        AudioGain.sleepFade = 1f
                        if (finish) { player.pauseAtEndOfMediaItems = true; _sleep.value = -1L }
                        else { _sleep.value = 0; pause() }
                    }
                }
            } else {
                AudioGain.fade = 1f
                // the track ended and the player paused itself at its end: the sleep timer is done
                if (player.pauseAtEndOfMediaItems && _sleep.value < 0) { player.pauseAtEndOfMediaItems = false; _sleep.value = 0 }
                // nothing plays: the five-times-a-second check stops (it ran all day in the background); a play starts it again (startTicker)
                tickOn = false
                return
            }
            main2.postDelayed(this, 200L)
        }
    }
    private var tickOn = false
    private fun startTicker() { if (!tickOn) { tickOn = true; main2.post(ticker) } }
    private val main2 = android.os.Handler(android.os.Looper.getMainLooper())

    init {
        reloadSettings()
        // shuffle and repeat survive a restart and an update: restored here, saved on every change
        val modes = app.getSharedPreferences("music_modes", Context.MODE_PRIVATE)
        // the player's own random mode is no longer used (PlayModes makes a fixed order); an older saved "on" is dropped
        player.shuffleModeEnabled = false
        player.repeatMode = modes.getInt("repeat", Player.REPEAT_MODE_OFF)
        player.addListener(object : Player.Listener {
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) { modes.edit().putBoolean("shuffle", shuffleModeEnabled).apply(); if (shuffleModeEnabled) applySmartShuffle() }
            override fun onRepeatModeChanged(repeatMode: Int) { modes.edit().putInt("repeat", repeatMode).apply() }
        })
        bind()
        startTicker()
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { if (isPlaying) startTicker() }
            override fun onTracksChanged(tracks: Tracks) = readReplayGain(tracks)
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (playWhenReady) bind()
                if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) { player.pauseAtEndOfMediaItems = false; _sleep.value = 0L }
            }
        })
        if (MusicSettings.countStats(app)) player.addListener(com.umutk.pulse.extras.music.stats.StatsListener(app, player))
        // the listening log: every song that starts is saved (online or on the phone) and how the last one ended teaches the taste (ListenLog)
        player.addListener(object : Player.Listener {
            private var prevKey: String? = null
            private var prevArtist = ""
            private var startedAt = 0L
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val now = android.os.SystemClock.elapsedRealtime()
                prevKey?.let { k -> if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) runCatching { ListenLog.finished(app, k, prevArtist, now - startedAt, reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) } }
                val t = mediaItem?.toTrack()
                if (t == null) { prevKey = null; return }
                val online = OnlineMusic.ofUrl(t.path)
                val key = online?.second ?: t.path
                val artist = t.artist ?: online?.first?.artist.orEmpty()
                val title = t.title?.takeIf { it.isNotBlank() } ?: online?.first?.title ?: t.path.substringAfterLast('/').substringBeforeLast('.')
                runCatching {
                    ListenLog.record(app, key, title, artist, online != null)
                    // an online song also goes to the online history with its picture (the "History" and "For you" of the browse page start from it)
                    online?.let { (hit, id) -> OnlineHistory.record(app, id, hit.title, hit.artist, hit.thumb) }
                }
                prevKey = key; prevArtist = artist; startedAt = now
            }
        })
        if (player.audioSessionId != C.AUDIO_SESSION_ID_UNSET) equalizer.attach(player.audioSessionId)
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { publish(); if (!isPlaying) saveResume(); watch(isPlaying) }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                cancelCrossfade()
                if (MusicSettings.autoEq(app)) mediaItem?.mediaId?.let { id ->
                    // the equalizer follows the genre of the new song; a song without a genre tag is measured while it plays
                    val genre = MusicLibrary.tracks.value.firstOrNull { it.path == id }?.genre
                    runCatching { equalizer.usePresetForGenre(genre) }
                    main.removeCallbacks(soundCheck)
                    specSum.fill(0.0); specN = 0
                    specNoGenre = genre.isNullOrBlank()
                    if (specNoGenre) main.postDelayed(soundCheck, 250L)
                }
                mediaItem?.toTrack()?.let { t ->
                    // the Quick panel "last played" tile and ACTION_RESUME read this
                    QuickTileContract.save(app, QuickTileContract.LastPlayed(QuickTileContract.Kind.TRACK, t.title ?: t.path.substringAfterLast('/'), t.path))
                }
                publish()
            }
            override fun onPlaybackStateChanged(playbackState: Int) = publish()
            override fun onTimelineChanged(timeline: Timeline, reason: Int) = publish()
            override fun onAudioSessionIdChanged(audioSessionId: Int) = equalizer.attach(audioSessionId)

            // One unreadable file must not stop the queue: skip to the next entry.
            override fun onPositionDiscontinuity(o: Player.PositionInfo, n: Player.PositionInfo, reason: Int) = saveResume()
            override fun onPlayerError(error: PlaybackException) {
                if (player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                    player.prepare()
                }
                publish()
            }
        })
    }

    /**
     * A song's tags were edited: the queue's copies of it take the new title, artist and album at once (the playing one too, without a break in the sound),
     * so the player, the notification and the widgets show what was just written.
     */
    fun retag(t: Track) {
        runCatching {
            for (i in 0 until player.mediaItemCount) if (player.getMediaItemAt(i).mediaId == t.path) player.replaceMediaItem(i, t.toMediaItem())
        }
        publish()
    }

    /** Replaces the queue and starts playing [startIndex]. */
    fun playQueue(list: List<Track>, startIndex: Int = 0) {
        cancelCrossfade()
        // shuffle on and a song picked in a list (an album, a playlist, a folder): that list plays first (shuffled, the picked song first),
        // then the whole library goes on shuffled, so the music does not stop when the list ends
        val all = MusicLibrary.tracks.value
        val listPaths = list.mapTo(HashSet()) { it.path }
        val rest = if (player.shuffleModeEnabled && list.size in 1 until all.size && list.none { it.path.startsWith("http") }) all.filter { it.path !in listPaths && !it.path.startsWith("http") } else emptyList()
        val full = list + rest
        val start = startIndex.coerceIn(0, maxOf(list.lastIndex, 0))
        player.setMediaItems(full.map { it.toMediaItem() }, start, C.TIME_UNSET)
        PlayModes.onQueueSet(app)
        if (rest.isNotEmpty()) runCatching {
            val firstPart = (list.indices - start).shuffled()
            val secondPart = (list.size until full.size).shuffled()
            val order = (listOf(start) + firstPart + secondPart).toIntArray()
            player.setShuffleOrder(androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder(order, System.nanoTime()))
        }
        player.prepare()
        player.play()
    }

    /** With the smart shuffle on (Settings > Misc) the shuffled order follows mood, energy and your ratings instead of pure chance. */
    fun applySmartShuffle(list: List<Track> = queue(), start: Int = player.currentMediaItemIndex) {
        if (!player.shuffleModeEnabled || !MusicSettings.smartShuffle(app) || list.size < 3 || list.size != player.mediaItemCount) return
        runCatching {
            val order = SmartShuffle.order(app, list, start.coerceIn(0, list.lastIndex), MusicSettings.shuffleRandomness(app) / 100f)
            player.setShuffleOrder(androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder(order, System.nanoTime()))
        }
    }

    /** Loads a queue without playing (resume after a restart). */
    fun loadQueue(list: List<Track>, index: Int, positionMs: Long) {
        if (list.isEmpty() || player.mediaItemCount > 0) return
        player.setMediaItems(list.map { it.toMediaItem() }, index.coerceIn(0, list.lastIndex), positionMs)
        player.prepare()
    }

    fun play() {
        // Play with nothing loaded: the whole library starts at once in a shuffled order, nothing is asked first
        if (player.mediaItemCount == 0) {
            val lib = MusicLibrary.tracks.value
            if (lib.isEmpty()) return
            PlayModes.shuffleListNext(); playQueue(lib.shuffled(), 0); return
        }
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
        if (player.playbackState == Player.STATE_ENDED) player.seekToDefaultPosition()
        // a soft start: the volume rises over a third of a second instead of a hard cut in
        if (!crossing && MusicSettings.softFade(app)) { fadeJob++; player.volume = 0f; player.play(); rampVolume(0f, 1f, 320L) {} }
        else player.play()
    }

    /** The running volume ramp's number; a newer ramp (or a crossfade) makes an older one stop. */
    private var fadeJob = 0
    private fun rampVolume(from: Float, to: Float, ms: Long, end: () -> Unit) {
        val id = fadeJob
        val start = android.os.SystemClock.uptimeMillis()
        val tick = object : Runnable {
            override fun run() {
                if (id != fadeJob) return
                val k = ((android.os.SystemClock.uptimeMillis() - start).toFloat() / ms).coerceIn(0f, 1f)
                player.volume = from + (to - from) * k
                if (k < 1f) main2.postDelayed(this, 16) else end()
            }
        }
        main2.post(tick)
    }

    fun pause() {
        cancelCrossfade()
        // a soft stop: the music fades out, then pauses
        if (MusicSettings.softFade(app) && player.isPlaying) { fadeJob++; rampVolume(player.volume, 0f, 260L) { player.pause(); player.volume = 1f } }
        else player.pause()
    }

    fun togglePlayPause() = if (player.playWhenReady) pause() else play()

    fun next() {
        cancelCrossfade()
        if (player.hasNextMediaItem()) player.seekToNextMediaItem()
    }

    /** Restarts the track when more than 3 seconds in, otherwise goes to the previous one. */
    fun previous() { cancelCrossfade(); player.seekToPrevious() }
    /** The song before this one, always (a swipe that shows the previous cover must land on it, not restart the song playing). */
    fun previousTrack() { cancelCrossfade(); if (player.hasPreviousMediaItem()) player.seekToPreviousMediaItem() else player.seekTo(0) }

    fun seekTo(ms: Int) { cancelCrossfade(); player.seekTo(ms.toLong()) }

    fun playAt(index: Int) {
        cancelCrossfade()
        if (index !in 0 until player.mediaItemCount) return
        player.seekToDefaultPosition(index)
        play()
    }

    fun addToQueue(track: Track) = player.addMediaItem(track.toMediaItem())

    fun moveInQueue(from: Int, to: Int) = player.moveMediaItem(from, to)

    fun removeFromQueue(index: Int) = player.removeMediaItem(index)

    /** Replaces everything after the playing song; the playing song is not touched, so nothing stops or jumps. */
    fun replaceUpcoming(items: List<MediaItem>) {
        val cur = player.currentMediaItemIndex
        if (cur < 0 || player.mediaItemCount == 0) return
        if (player.mediaItemCount > cur + 1) player.removeMediaItems(cur + 1, player.mediaItemCount)
        player.addMediaItems(items)
    }

    fun replaceUpcomingTracks(tracks: List<Track>) = replaceUpcoming(tracks.map { it.toMediaItem() })

    fun queue(): List<Track> = List(player.mediaItemCount) { player.getMediaItemAt(it).toTrack() }

    val positionMs: Int get() = player.currentPosition.toInt()
    val durationMs: Int get() = player.duration.coerceAtLeast(0L).toInt()

    /** Saves queue, index and position; MusicHub restores them on the next start. */
    fun saveResume() = Playlists.saveResume(app, queue(), player.currentMediaItemIndex, player.currentPosition)

    fun release() {
        equalizer.save(app)
        binding?.let { MediaController.releaseFuture(it) }; binding = null
        player.release()
        xp?.release()
        equalizer.release()
    }

    // Watchdog: while music plays this process beats for the keep-alive service; if Android kills the process the beat
    // stops, the 15-minute check restarts it and its onResume loads the last track again (see extras/watchdog).
    private val anchor = com.umutk.pulse.extras.watchdog.MusicPlaybackService::class.java
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    private val beat = object : Runnable {
        override fun run() {
            com.umutk.pulse.extras.watchdog.ServiceHealth.beat(app, anchor)
            main.postDelayed(this, 60_000L)
        }
    }

    // the sound of a song without a genre tag: the band levels are added up for its first 25 seconds, then the preset is chosen
    private val specSum = DoubleArray(3)
    private var specN = 0
    private var specNoGenre = false
    private val soundCheck = object : Runnable {
        override fun run() {
            if (!specNoGenre || !MusicSettings.autoEq(app)) return
            if (player.isPlaying) {
                val b = MusicLevels.snapshot()
                if (b.any { it > 0f }) {
                    for (i in 0 until 8) specSum[0] += b[i]
                    for (i in 8 until 17) specSum[1] += b[i]
                    for (i in 17 until 24) specSum[2] += b[i]
                    specN++
                }
            }
            if (specN >= 100) {
                val n = specN.toDouble()
                val low = specSum[0] / (n * 8); val mid = specSum[1] / (n * 9); val high = specSum[2] / (n * 7)
                specNoGenre = false
                runCatching { equalizer.usePresetForSound(low, mid, high) }
            } else main.postDelayed(this, 250L)
        }
    }

    private fun watch(playing: Boolean) {
        main.removeCallbacks(beat)
        com.umutk.pulse.extras.watchdog.ServiceWatchdog.setWanted(app, anchor, playing)
        Playlists.setPlaying(app, playing)
        if (playing) beat.run()
    }

    private fun publish() {
        val empty = player.mediaItemCount == 0
        _state.value = PlaybackState(
            current = (if (crossing && showNext && crossIdx in 0 until player.mediaItemCount) player.getMediaItemAt(crossIdx) else player.currentMediaItem)?.toTrack(),
            index = if (empty) -1 else if (crossing && showNext && crossIdx in 0 until player.mediaItemCount) crossIdx else player.currentMediaItemIndex,
            isPlaying = player.isPlaying,
            queue = queue(),
        )
    }

    companion object {
        @Volatile private var instance: MusicPlayerEngine? = null

        /** The one engine of the process, created on first use. */
        fun get(context: Context): MusicPlayerEngine =
            instance ?: synchronized(this) { instance ?: MusicPlayerEngine(context).also { instance = it } }

        /** The engine with the last queue loaded when the process was started by a widget or tile, so their buttons and title work without opening the app. */
        fun ready(context: Context): MusicPlayerEngine = get(context).also { Playlists.restore(context.applicationContext, it) }

        private fun uriOf(path: String): Uri =
            if (path.contains("://")) Uri.parse(path) else Uri.fromFile(File(path))
    }

    private fun Track.toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(path)
        .setUri(uriOf(path))
        .setMediaMetadata(MediaMetadata.Builder().setTitle(title?.let { shownTitle(it) }).setArtist(artist).setAlbumTitle(album)
            .setExtras(android.os.Bundle().apply { putString(com.umutk.pulse.extras.music.notif.NotifArt.KEY_PATH, path); putString(com.umutk.pulse.extras.music.notif.NotifArt.KEY_TITLE, title) })
            .also { b -> if (albumId > 0 && MusicSettings.notificationArt(app)) b.setArtworkUri(Uri.parse("content://media/external/audio/albumart/$albumId")) }.build())
        .build()

    /** The whole name of the song: the media card shows it without its brackets (see [TitleStyle]), everything else works with this one. */
    private fun MediaItem.rawTitle(): String? = mediaMetadata.extras?.getString(com.umutk.pulse.extras.music.notif.NotifArt.KEY_TITLE) ?: mediaMetadata.title?.toString()

    /** The names of the songs in the queue are written again after the bracket setting changed (the playing song goes on). */
    fun retitle() {
        val n = player.mediaItemCount
        if (n == 0) return
        val items = List(n) { i ->
            val m = player.getMediaItemAt(i)
            m.buildUpon().setMediaMetadata(m.mediaMetadata.buildUpon().setTitle(m.rawTitle()?.let { shownTitle(it) }).build()).build()
        }
        runCatching { player.replaceMediaItems(0, n, items) }
    }

    private fun MediaItem.toTrack(): Track = Track(mediaId, rawTitle(), artist = mediaMetadata.artist?.toString(), album = mediaMetadata.albumTitle?.toString())
}
