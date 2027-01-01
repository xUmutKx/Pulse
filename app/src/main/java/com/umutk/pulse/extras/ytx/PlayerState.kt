package com.umutk.pulse.extras.ytx

import android.content.ComponentName
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.session.MediaController
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.media3.session.SessionToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext





@Stable
class PlayerState(private val scope: CoroutineScope) {
    companion object {
        private fun sp() = runCatching { YTXTubeApplication.appContext.getSharedPreferences("ytx_play", android.content.Context.MODE_PRIVATE) }.getOrNull()
        /** The video playing goes on until the newly picked one can start (a setting, off by default). */
        var keepUntilReady: Boolean
            get() = sp()?.getBoolean("keepUntilReady", false) ?: false
            set(v) { sp()?.edit()?.putBoolean("keepUntilReady", v)?.apply() }
    }
    /** The old video is still playing while the new one loads; it fades out right before the new one starts. */
    private var holdOld = false
    var controller by mutableStateOf<MediaController?>(null)
    /** The part of the volume between two of the phone's volume steps (the volume swipe is continuous): the player's own level. */
    var fineVolume = 1f
        internal set


    var current by mutableStateOf<VideoItem?>(null)
        private set
    var details by mutableStateOf<VideoDetails?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    var isPlaying by mutableStateOf(false)
        private set
    var isBuffering by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var bufferedMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set

    var speed by mutableFloatStateOf(1f)
        private set
    var loopEnabled by mutableStateOf(false)
    /** The whole list plays again from its start when it ends. */
    var loopAll by mutableStateOf(false)
        private set
    var shuffleEnabled by mutableStateOf(false)
        private set
    var isMusicMode by mutableStateOf(false)

    /** The music player shows the video in place of the cover (the Song / Video switch at its top, as in YouTube Music). */
    var musicVideo by mutableStateOf(false)
        private set

    /** Song / Video: the video is only decoded while it is shown (a song with the cover needs no picture, and decoding it made the music player lag). */
    fun switchMusicVideo(on: Boolean) { musicVideo = on; applyVideoTrack() }

    private var musicDislikeTick by mutableStateOf(0)

    /** The playing song is marked "not for me". */
    val isMusicDisliked: Boolean get() = current?.id?.let { musicDislikeTick; MusicDislikes.has(it) } == true

    /** "Not for me" (the thumb down of YouTube Music): the song is not suggested again and the next one plays; a second tap takes it back. */
    fun dislikeMusic() {
        val id = current?.id ?: return
        val now = MusicDislikes.toggle(id)
        musicDislikeTick++
        if (!now) { actionMessage = "Taken back"; return }
        actionMessage = "Not for me: it will not be suggested again"
        musicQueue = MusicDislikes.clean(musicQueue)
        if (Account.signedIn && currentLike != LikeStatus.Dislike) setLike(LikeStatus.Dislike)
        skipNext()
    }
    var autoPlayEnabled by mutableStateOf(true)
        private set
    var videoZoom by mutableFloatStateOf(1f)
    var zoomToFill by mutableStateOf(false)

    var videoPanX by mutableFloatStateOf(0f)
    var videoPanY by mutableFloatStateOf(0f)
    fun resetZoom() { videoZoom = 1f; videoPanX = 0f; videoPanY = 0f; zoomToFill = false }

    fun toggleZoomToFill() {
        zoomToFill = !zoomToFill
        actionMessage = if (zoomToFill) "Zoomed to fill screen" else "Fit to screen"
    }

    fun toggleAutoPlay() {
        autoPlayEnabled = !autoPlayEnabled
        actionMessage = if (autoPlayEnabled) "Autoplay on" else "Autoplay off"
    }

    fun toggleShuffle() {
        val player = controller ?: return
        val next = !player.shuffleModeEnabled
        player.shuffleModeEnabled = next
        shuffleEnabled = next
        actionMessage = if (shuffleEnabled) "Shuffle on" else "Shuffle off"
    }

    fun skipNext() {

        if (isMusicMode && musicQueue.isNotEmpty()) {
            openMusicQueue(musicQueue, 0, expanded)
            return
        }
        if (!isMusicMode && queue.isNotEmpty()) {
            playFromQueue(0)
        } else {
            autoPlayNext()
        }
    }

    /** The next video from the picture-in-picture window: the queue, then the related list. It never opens a song of the music queue. */
    fun skipNextVideo() {
        isMusicMode = false
        if (queue.isNotEmpty()) playFromQueue(0) else autoPlayNext()
    }

    fun skipPrevious() {
        val player = controller ?: return
        if (player.currentPosition > 3000 || history.isEmpty()) {
            player.seekTo(0)
        } else {
            val prev = history.removeAt(history.size - 1)
            goingBack = true
            try { open(prev) } finally { goingBack = false }
        }
    }

    fun toggleLoop() {
        val player = controller ?: return
        // off -> the whole list -> this one song -> off
        val next = when (player.repeatMode) { Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL; Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE; else -> Player.REPEAT_MODE_OFF }
        player.repeatMode = next
        loopEnabled = next == Player.REPEAT_MODE_ONE
        loopAll = next == Player.REPEAT_MODE_ALL
        actionMessage = when (next) { Player.REPEAT_MODE_ALL -> "Loop the list"; Player.REPEAT_MODE_ONE -> "Loop this one"; else -> "Loop off" }
    }
    var speedPanelOpen by mutableStateOf(false)

    var holdSpeedActive by mutableStateOf(false)
        internal set

    var scrubPreviewMs by mutableStateOf<Long?>(null)
        internal set
    var scrubDragging by mutableStateOf(false)
        internal set
    private var resumePlayAfterScrub = false
    private var speedBeforeHold: Float? = null
    var videoControlsVisible by mutableStateOf(false)
        internal set

    init {

        scope.launch {
            snapshotFlow { StreamRecovery.recovering to StreamRecovery.failed }.collect { (_, failed) ->
                syncFromPlayer()
                if (failed != null && failed.first == current?.id) {
                    // the stream was refused again: another source before the error (handled once: the next change of the pair must not count it again)
                    StreamRecovery.failed = null
                    if (!trySwitchSource("stream refused after re-extraction")) {
                        error = failed.second
                        isBuffering = false
                    }
                }
            }
        }
    }
    var videoAspect by mutableFloatStateOf(16f / 9f)
        private set

    private var aspectFromFrames = false

    



    val stageAspect: Float get() = if (AudioOnly.enabled) AudioStageAspect else {
        min(videoAspect.coerceIn(StageMinAspect, StageMaxAspect), StageFrameAspect)
    }
    var firstFrameRendered by mutableStateOf(false)
        private set

    var playingFormat by mutableStateOf<String?>(null)
        private set

    var decodedHeight by mutableStateOf<Int?>(null)
        private set

    var expanded by mutableStateOf(false)

    var fullscreen by mutableStateOf(false)

    var cinemaMode by mutableStateOf(false)

    /** Portrait videos go edge-to-edge without rotating the device, exactly like YouTube. */
    var portraitFullscreen by mutableStateOf(false)

    val portraitVideo get() = videoAspect < 1.02f

    var sheet by mutableStateOf<PlayerSheet?>(null)

    var downloadFor by mutableStateOf<VideoItem?>(null)

    val comments = CommentsState(scope)

    /** Polled only while a live stream's chat sheet is open. */
    val liveChat = LiveChatState(scope)



    var accountState by mutableStateOf<VideoAccountState?>(null)
        private set
    private var originalLike = LikeStatus.None
    var inWatchLater by mutableStateOf(false)
        private set

    /** Audio tracks offered by the current video, Original first. */
    var audioOptions by mutableStateOf<List<AudioTrackOption>>(emptyList())
        private set

    /** The cue text Media3's text renderer is currently showing, or null when captions are off. */
    var captionText by mutableStateOf<String?>(null)
        private set

    private var likeOverrides by mutableStateOf<Map<String, LikeStatus>>(emptyMap())
    private var likeDeltas by mutableStateOf<Map<String, Long>>(emptyMap())
    private var dislikeDeltas by mutableStateOf<Map<String, Long>>(emptyMap())

    val currentLike: LikeStatus
        get() = current?.id?.let { likeOverrides[it] } ?: accountState?.like ?: LikeStatus.None

    var actionMessage by mutableStateOf<String?>(null)

    private var loadJob: Job? = null

    private var pendingStart: VideoItem? = null
    /** A seek the person made while the video was still loading (video id, place): it wins over the saved resume place, so pulling the bar
     *  back to the start before the video appears starts it from the beginning; with no such seek the video still opens where it was left. */
    private var earlySeek: Pair<String, Long>? = null





    private val known = HashMap<String, VideoItem>()

    var queue by mutableStateOf<List<VideoItem>>(emptyList())
        private set

    var musicQueue by mutableStateOf<List<VideoItem>>(emptyList())
        private set

    fun open(item: VideoItem, expand: Boolean = true) {
        runCatching { Taste.watched(item) }
        isMusicMode = false
        AudioOnly.set(false)
        runCatching { applyVideoTrack() }
        if (expand) expanded = true
        if (current?.id == item.id && error == null) return
        known[item.id] = item
        show(item, startPlayback = true)
    }

    fun openMusic(item: VideoItem, expand: Boolean = true) {
        openMusicQueue(listOf(item), 0, expand)
    }

    



    /** A whole playlist: the first one opens, the others follow in the queue (in a shuffled order when [shuffle]). */
    fun playAll(items: List<VideoItem>, shuffle: Boolean, music: Boolean = false) {
        val list = if (shuffle) items.shuffled() else items
        val first = list.firstOrNull() ?: return
        if (music) { openMusicQueue(list, 0); return }
        open(first)
        scope.launch {
            // the rest join the queue once the first one is in the player
            var waited = 0
            while ((controller?.mediaItemCount ?: 0) == 0 && waited < 15000) { kotlinx.coroutines.delay(250); waited += 250 }
            list.drop(1).forEach { addToQueue(it) }
        }
    }

    fun openMusicQueue(items: List<VideoItem>, index: Int, expand: Boolean = true, useLocalDownloads: Boolean = true) {
        val requested = items.getOrNull(index) ?: return
        val downloaded = if (useLocalDownloads) Downloads.musicDownloads.firstOrNull {
            it.videoId == requested.id && it.played
        } else null
        val item = if (requested.localUri == null && downloaded != null) {
            requested.copy(localUri = downloaded.localUri)
        } else {
            requested
        }
        isMusicMode = true
        applyVideoTrack()
        musicQueue = MusicDislikes.clean(items.drop(index + 1).filter { it.id != item.id })
        topUpRadio(item)
        if (expand) expanded = true
        if (current?.id == item.id && current?.localUri == item.localUri && error == null) return
        known[item.id] = item
        show(item, startPlayback = true)
    }

    /** Next in the music queue, without a message (the queue button shows it): the song goes to the front of what plays after this one. */
    fun playNextMusic(item: VideoItem) {
        known[item.id] = item
        if (current == null || !isMusicMode) { openMusic(item, expand = false); return }
        musicQueue = listOf(item) + musicQueue.filter { it.id != item.id }
    }

    /** At the end of the music queue, without a message. */
    fun addToMusicQueue(item: VideoItem) {
        known[item.id] = item
        if (current == null || !isMusicMode) { openMusic(item, expand = false); return }
        musicQueue = musicQueue.filter { it.id != item.id } + item
    }

    /** What is queued after the playing one: the music queue in the music player, the video queue otherwise. */
    val queueItems: List<VideoItem> get() = if (isMusicMode) musicQueue else queue

    fun playQueued(index: Int) { if (isMusicMode) openMusicQueue(musicQueue, index, expanded) else playFromQueue(index) }

    fun removeQueued(index: Int) { if (isMusicMode) musicQueue = musicQueue.filterIndexed { i, _ -> i != index } else removeFromQueue(index) }

    fun clearQueued() { if (isMusicMode) musicQueue = emptyList() else clearQueue() }

    




    private var openedAt = 0L

    /** The videos played before this one (the previous button goes back through them). */
    private val history = ArrayList<VideoItem>()
    private var goingBack = false
    private var fadeInNext = false
    private val fadeHandler = android.os.Handler(android.os.Looper.getMainLooper())
    /** The delayed pause of the old song and the delayed start of the new one: apart from the fades, so a fade never drops a start (many quick skips left a song that never began). */
    private val stepHandler = android.os.Handler(android.os.Looper.getMainLooper())

    /** The player's volume moves from [from] to [to] over [ms] (a fade out when a video is changed, a fade in when the next one starts). */
    private fun fadeVolume(from: Float, to: Float, ms: Long) {
        fadeHandler.removeCallbacksAndMessages(null)
        val start = android.os.SystemClock.uptimeMillis()
        val step = object : Runnable {
            override fun run() {
                val p = controller ?: return
                val t = ((android.os.SystemClock.uptimeMillis() - start).toFloat() / ms).coerceIn(0f, 1f)
                p.volume = (from + (to - from) * t) * (if (to >= from) fineVolume else 1f).coerceIn(0f, 1f)
                if (t < 1f) fadeHandler.postDelayed(this, 16)
            }
        }
        fadeHandler.post(step)
    }

    private fun show(item: VideoItem, startPlayback: Boolean) {
        endHoldSpeed()
        openedAt = android.os.SystemClock.elapsedRealtime()
        Log.i("YTXTubeTime", "open ${item.id}")
        if (startPlayback) Net.prewarmMediaConnection()
        // another video was picked: the one playing fades out quickly and stops (it went on playing until the new one had loaded); the new one fades in when it starts
        val old = current
        if (old != null && old.id != item.id && !goingBack) { history.add(old); while (history.size > 50) history.removeAt(0) }
        // a song of YouTube Music that was listened to goes into the music player's statistics and recap too (how far it was heard)
        if (old != null && old.id != item.id) noteMusicListen(old)
        if (current?.id != item.id) runCatching {
            val p = controller
            holdOld = false
            // a start or a pause left from a skip a moment ago no longer stands
            stepHandler.removeCallbacksAndMessages(null)
            if (p != null && p.isPlaying && keepUntilReady) holdOld = true
            // the old one is paused after its fade, unless the new one is in the player by then (a quick skip): that one must not be stopped
            else if (p != null && p.isPlaying) { fadeVolume(p.volume, 0f, 180); stepHandler.postDelayed({ runCatching { controller?.let { c -> if (c.currentMediaItem?.mediaId != current?.id) c.pause() } } }, 190) } else { p?.volume = 0f; p?.pause() }
            fadeInNext = true
        }
        current = item
        cinemaMode = false
        if (isMusicMode) RecentMusic.record(item) else WatchedLog.record(item)
        details = null
        error = null
        firstFrameRendered = false
        videoAspect = 16f / 9f
        aspectFromFrames = false
        decodedHeight = null
        playingFormat = null
        loading = true
        earlySeek = null
        sheet = null
        comments.clearFor(item.id)
        liveChat.stop()
        accountState = null
        inWatchLater = false
        audioOptions = emptyList()
        captionText = null
        speedPanelOpen = false
        videoZoom = 1f; videoPanX = 0f; videoPanY = 0f
        portraitFullscreen = false
        if (item.localUri != null) {

            details = VideoDetails(
                item = item,
                description = "",
                likes = 0,
                dislikes = -1,
                subscribers = 0,
                related = emptyList(),
                playable = true,
                quality = null,
                qualities = emptyList(),
                aspect = null,
            )
            loading = false
            if (startPlayback) startPlayback(item)
            return
        }
        if (Account.signedIn) {
            scope.launch {
                runCatching { InnerTube.videoState(item.id) }
                    .onSuccess { if (current?.id == item.id) { accountState = it; originalLike = it.like } }
                    .onFailure { Log.w(TAG, "account state for ${item.id}", it) }
            }
        }
        loadJob?.cancel()
        sourceJob?.cancel(); stallWatch?.cancel()
        SourceFallback.reset(item.id)
        loadJob = scope.launch {
            // a slow or failed extraction is tried again by itself before an error shows: fresh, then through YouTube's other clients (SourceFallback)
            var attempt = runCatching { YouTube.details(item.id) }
            while (attempt.isFailure && current?.id == item.id) {
                val why = attempt.exceptionOrNull()!!
                if (why is kotlinx.coroutines.CancellationException || SourceFallback.isPermanent(why)) break
                val next = SourceFallback.step(item.id) + 1
                if (next > SourceFallback.OTHER_CLIENTS) break
                Log.w(TAG, "details for ${item.id} failed (${why.javaClass.simpleName}); fallback step $next")
                SourceFallback.moveTo(item.id, next)
                StreamCache.invalidate(item.id)
                attempt = runCatching { YouTube.details(item.id) }
            }
            attempt
                .onSuccess { loaded ->
                    val d = if (isMusicMode) loaded else loaded.copy(
                        related = freshRecommendations(loaded.item.id, loaded.related, WatchedLog.recentIds()),
                    )
                    Log.i("YTXTubeTime", "details +${android.os.SystemClock.elapsedRealtime() - openedAt}ms")
                    details = d
                    refreshTracks()

                    if (!aspectFromFrames) d.aspect?.let { videoAspect = it }


                    comments.load(item.id)
                    known[item.id] = d.item
                    d.related.forEach { known[it.id] = it }
                    if (!d.playable) error = "No playable stream was found for this video."
                    else if (startPlayback) startPlayback(d.item)
                    // while this one loads, the one most likely to come next is found and its first seconds are cached, so it starts at once
                    prefetchNext(d)

                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        val dislikes = fetchDislikeCount(item.id)
                        if (current?.id == item.id && dislikes >= 0) {
                            details = details?.copy(dislikes = dislikes)
                        }
                    }
                }
                .onFailure {
                    Log.w(TAG, "details failed for ${item.id}", it)
                    error = YouTube.friendlyError(it)

                    comments.load(item.id)
                }
            loading = false
        }
    }

    private fun mediaItemFor(item: VideoItem): MediaItem {
        val localUri = item.localUri
        val metadata = MediaMetadata.Builder()
            .setTitle(item.title)
            .setArtist(item.channel)
            // a song or video with no picture of its own: YouTube's still of it (the id is an 11-character video id)
            .setArtworkUri((item.thumbnail?.takeIf { it.isNotBlank() } ?: item.id.takeIf { it.length == 11 && item.localUri == null }?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" })?.toUri())
            .apply {
                if (localUri != null) {
                    setExtras(android.os.Bundle().apply { putString("local_uri", localUri) })
                }
            }
            .build()
        return MediaItem.Builder()
            .setMediaId(item.id)
            .setMediaMetadata(metadata)
            .apply {
                if (localUri != null) {


                    setRequestMetadata(
                        MediaItem.RequestMetadata.Builder().setMediaUri(localUri.toUri()).build(),
                    )
                }
            }
            .build()
    }

    private fun startPlayback(item: VideoItem) {
        val player = controller ?: run { pendingStart = item; return }
        // the old video went on while this one loaded: it fades out now, then this one starts (and fades in)
        if (holdOld && player.isPlaying) {
            holdOld = false
            fadeVolume(player.volume, 0f, 220)
            stepHandler.postDelayed({ if (current?.id == item.id) startPlayback(item) }, 240)
            return
        }
        holdOld = false

        val early = earlySeek?.takeIf { it.first == item.id }?.second
        earlySeek = null
        val startAt = early ?: ResumeStore.startPosition(item.id)
        replaceCurrent(player, item, positionMs = startAt)
        player.play()
        if (selectedSubtitleLanguage != null) setSubtitleLanguage(selectedSubtitleLanguage)
        refreshTracks()
        if (item.localUri == null) watchStart(item.id, startAt)
    }

    private var sourceJob: Job? = null
    private var stallWatch: Job? = null

    /**
     * The video must start within a while: if the player still sits on the spinner (not ready, the place not moving) while it is meant to play,
     * the next source is tried. A pause by the viewer only waits.
     */
    private fun watchStart(id: String, startAt: Long) {
        stallWatch?.cancel()
        stallWatch = scope.launch {
            delay(START_TIMEOUT_MS)
            while (isActive) {
                val p = controller ?: return@launch
                if (current?.id != id || p.currentMediaItem?.mediaId != id || error != null) return@launch
                val st = p.playbackState
                if (st == Player.STATE_READY || st == Player.STATE_ENDED || p.currentPosition > startAt + 1500) return@launch
                if (!p.playWhenReady || StreamRecovery.recovering == id || p.playerError != null) { delay(2_000); continue }
                trySwitchSource("not started in ${START_TIMEOUT_MS / 1000} s")
                return@launch
            }
        }
    }

    /**
     * Plays the current video from the next source (SourceFallback): a fresh extraction, YouTube's other clients, a plain stream, HLS.
     * False when every source was tried (the caller shows the error) or the video is a downloaded file.
     */
    private fun trySwitchSource(reason: String): Boolean {
        val item = current ?: return false
        if (item.localUri != null) return false
        val next = SourceFallback.advance(item.id) ?: return false
        Log.w(TAG, "source fallback for ${item.id}: step $next ($reason)")
        val p0 = controller
        val pos = p0?.takeIf { it.currentMediaItem?.mediaId == item.id }?.currentPosition?.takeIf { it > 0 } ?: ResumeStore.startPosition(item.id)
        error = null
        isBuffering = true
        actionMessage = I18n.t("trying_other_source", "Trying another source")
        stallWatch?.cancel()
        sourceJob?.cancel()
        sourceJob = scope.launch {
            if (next <= SourceFallback.OTHER_CLIENTS) StreamCache.invalidate(item.id)
            val loaded = runCatching { withContext(Dispatchers.IO) { StreamCache.getOrLoad(item.id) } }
            if (current?.id != item.id) return@launch
            loaded.onFailure { t ->
                if (t is kotlinx.coroutines.CancellationException) return@launch
                Log.w(TAG, "source fallback step $next for ${item.id} failed", t)
                if (!trySwitchSource("extraction failed")) { error = YouTube.friendlyError(t); isBuffering = false }
                return@launch
            }
            val p = controller ?: return@launch
            replaceCurrent(p, item, positionMs = pos)
            p.play()
            watchStart(item.id, pos)
        }
        return true
    }

    




    private fun replaceCurrent(player: MediaController, item: VideoItem, positionMs: Long) {
        if (player.mediaItemCount == 0) {
            player.setMediaItem(mediaItemFor(item), positionMs)
        } else {


            swapping = true
            try {
                val index = player.currentMediaItemIndex
                player.addMediaItem(index + 1, mediaItemFor(item))
                player.seekTo(index + 1, positionMs)
                player.removeMediaItem(index)
            } finally {
                swapping = false
            }
        }
        player.prepare()
    }


    fun playNext(item: VideoItem) {
        val player = controller ?: return
        known[item.id] = item
        if (current == null || player.mediaItemCount == 0) { open(item, expand = false); return }
        player.addMediaItem(player.currentMediaItemIndex + 1, mediaItemFor(item))
        continueIfEnded(player)
    }


    private fun continueIfEnded(player: MediaController) {
        if (player.playbackState == Player.STATE_ENDED && player.currentMediaItemIndex + 1 < player.mediaItemCount) {
            player.seekTo(player.currentMediaItemIndex + 1, 0L)
            player.play()
        }
    }

    fun addToQueue(item: VideoItem) {
        val player = controller ?: return
        known[item.id] = item
        if (current == null || player.mediaItemCount == 0) { open(item, expand = false); return }
        player.addMediaItem(mediaItemFor(item))
        continueIfEnded(player)
    }


    fun playFromQueue(index: Int) {
        val player = controller ?: return
        player.seekTo(player.currentMediaItemIndex + 1 + index, 0L)
        player.play()
    }

    fun removeFromQueue(index: Int) {
        val player = controller ?: return
        player.removeMediaItem(player.currentMediaItemIndex + 1 + index)
    }

    fun clearQueue() {
        val player = controller ?: return
        val from = player.currentMediaItemIndex + 1
        if (from < player.mediaItemCount) player.removeMediaItems(from, player.mediaItemCount)
    }

    private fun rebuildQueue() {
        val player = controller ?: return
        val from = player.currentMediaItemIndex + 1
        queue = (from until player.mediaItemCount).map { i -> itemFor(player.getMediaItemAt(i)) }
    }

    private fun itemFor(media: MediaItem): VideoItem = known[media.mediaId] ?: VideoItem(
        id = media.mediaId,
        title = media.mediaMetadata.title?.toString().orEmpty(),
        channel = media.mediaMetadata.artist?.toString().orEmpty(),
        channelUrl = null,
        thumbnail = media.mediaMetadata.artworkUri?.toString(),
        avatar = null,
        durationSec = 0,
        views = -1,
        uploaded = null,
    ).also { known[media.mediaId] = it }

    // YouTube Music's own continuation of a song (its automix), fetched as soon as the song opens: the queue shows what follows at once,
    // not one song and then one or two a while later. Kept per song, so going back to it is instant.
    private var radioJob: kotlinx.coroutines.Job? = null
    private var radioSeed = ""
    private val radioCache = object : LinkedHashMap<String, List<VideoItem>>(16, .75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<String, List<VideoItem>>?) = size > 30
    }

    private fun topUpRadio(seed: VideoItem) {
        if (musicQueue.size >= 5 || seed.id.length != 11) return
        radioJob?.cancel()
        radioSeed = seed.id
        fun apply(list: List<VideoItem>) {
            if (radioSeed != seed.id) return
            val have = musicQueue.map { it.id }.toHashSet() + seed.id
            val add = list.filter { it.id !in have && notRecent(it.id) && !MusicDislikes.has(it.id) }
            if (add.isNotEmpty()) { musicQueue = musicQueue + add; add.forEach { known[it.id] = it } }
        }
        radioCache[seed.id]?.let { apply(it); return }
        radioJob = scope.launch {
            val list = runCatching { MusicRadio.after(seed.id) }.getOrDefault(emptyList())
            if (list.isNotEmpty()) { radioCache[seed.id] = list; apply(list) }
        }
    }

    // the songs played lately: the next song after the end is never one of them (A, B, A, B ... over and over before)
    private val musicPlayed = ArrayDeque<String>()
    private fun notRecent(id: String) = id !in musicPlayed

    /** The part of [old] heard (the player's place in it) is added to the music statistics, as a song of the phone is; 30 s or more counts as a play. */
    private fun noteMusicListen(old: VideoItem) {
        if (!isMusicMode || old.id.length != 11) return
        val heard = runCatching { controller?.currentPosition ?: 0L }.getOrDefault(0L).coerceAtLeast(0L)
        if (heard < 5_000L) return
        runCatching {
            com.umutk.pulse.extras.music.stats.MusicStats.add(YTXTubeApplication.appContext, "yt:" + old.id, old.title, old.channel.replace(" - Topic", "", true).trim(), null, heard, heard >= 30_000L)
        }
    }

    /** The video (or song) that will most likely play after [d]: its stream is looked up and its start written to the cache. */
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun prefetchNext(d: VideoDetails) {
        val currId = d.item.id
        val next = (if (isMusicMode) musicQueue.firstOrNull() else queue.firstOrNull())
            ?: d.related.filter { it.id != currId && !(isMusicMode && MusicDislikes.has(it.id)) }.let { l ->
                if (isMusicMode) l.firstOrNull { isMusicTrack(it) && notRecent(it.id) } ?: l.firstOrNull()
                else l.firstOrNull { it.channel.equals(d.item.channel, ignoreCase = true) } ?: l.firstOrNull()
            } ?: return
        // a slow line keeps all of itself for the video being watched: the next one is not fetched ahead
        val slow = runCatching {
            val cm = YTXTubeApplication.appContext.getSystemService(android.net.ConnectivityManager::class.java)
            val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            caps == null || caps.linkDownstreamBandwidthKbps in 1..4000
        }.getOrDefault(false)
        if (slow) return
        scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            kotlinx.coroutines.delay(1500) // the opened one goes first
            val info = runCatching { StreamCache.getOrLoad(next.id) }.getOrNull() ?: return@launch
            val p = StreamSelection.pick(info)
            val ctx = YTXTubeApplication.appContext
            listOfNotNull(p.video?.content, p.audio?.content, p.muxed?.content).filter { it.isNotBlank() && it.startsWith("http") }.take(2).forEach { MediaCache.warm(ctx, it) }
        }
    }

    private fun autoPlayNext() {
        val curr = current ?: return
        val currId = curr.id
        if (isMusicMode) { musicPlayed.remove(currId); musicPlayed.addLast(currId); while (musicPlayed.size > 40) musicPlayed.removeFirst() }

        if (isMusicMode && musicQueue.isNotEmpty()) {
            skipNext()
            return
        }
        val source = details?.related.orEmpty()
        val relList = (if (isMusicMode) source else freshRecommendations(currId, source, WatchedLog.recentIds()))
            .filter { it.id != currId && !(isMusicMode && MusicDislikes.has(it.id)) }

        val next = if (isMusicMode) {
            relList.firstOrNull { isMusicTrack(it) && notRecent(it.id) } ?: relList.firstOrNull { notRecent(it.id) } ?: relList.firstOrNull()
        } else {
            relList.firstOrNull { it.channel.equals(curr.channel, ignoreCase = true) } ?: relList.firstOrNull()
        }
        if (next != null) {
            if (isMusicMode) openMusic(next, expand = expanded) else open(next, expand = expanded)
        } else {
            scope.launch {
                runCatching { YouTube.details(currId) }
                    .onSuccess { d ->
                        val source = if (isMusicMode) d.related else freshRecommendations(currId, d.related, WatchedLog.recentIds())
                        val list = source.filter { it.id != currId && !(isMusicMode && MusicDislikes.has(it.id)) }
                        val rel = if (isMusicMode) {
                            list.firstOrNull { isMusicTrack(it) && notRecent(it.id) } ?: list.firstOrNull { notRecent(it.id) } ?: list.firstOrNull()
                        } else {
                            list.firstOrNull { it.channel.equals(curr.channel, ignoreCase = true) } ?: list.firstOrNull()
                        }
                        if (rel != null) {
                            if (isMusicMode) openMusic(rel, expand = expanded) else open(rel, expand = expanded)
                        }
                    }
            }
        }
    }


    private var swapping = false

    private fun onPlayerMovedTo(media: MediaItem) {
        val player = controller ?: return
        if (swapping || media.mediaId.isBlank()) return

        if (player.currentMediaItemIndex > 0) player.removeMediaItems(0, player.currentMediaItemIndex)
        if (media.mediaId != current?.id) show(itemFor(media), startPlayback = false)
    }


    val segments: List<SponsorBlock.Segment>
        get() = current?.id?.let { SponsorBlock.forUi[it] }.orEmpty()


    val askSegment: SponsorBlock.Segment?
        get() = if (!SponsorBlock.enabled) null else segments.firstOrNull {
            it.action == SponsorBlock.Action.Button && positionMs in it.startMs until it.endMs - 500
        }

    fun skipSegment(segment: SponsorBlock.Segment) = seekTo(segment.endMs)

    fun undoSkip(skip: SponsorBlock.Skip) {
        if (skip.videoId == current?.id) seekTo(skip.segment.startMs)
        SponsorBlock.lastSkip = null
    }


    fun refreshAccountState() {
        val item = current ?: return
        accountState = null
        inWatchLater = false
        if (!Account.signedIn) return
        scope.launch {
            runCatching { InnerTube.videoState(item.id) }
                .onSuccess { if (current?.id == item.id) { accountState = it; originalLike = it.like } }
                .onFailure { Log.w(TAG, "account state for ${item.id}", it) }
        }
    }


    val displayLikes: Long
        get() {
            val base = details?.likes ?: return -1
            val delta = current?.id?.let { likeDeltas[it] } ?: 0L
            return (base + delta).coerceAtLeast(0)
        }

    val displayDislikes: Long
        get() {
            val base = details?.dislikes ?: return -1
            if (base < 0) return -1
            val delta = current?.id?.let { dislikeDeltas[it] } ?: 0L
            return (base + delta).coerceAtLeast(0)
        }

    private fun likeWeight(status: LikeStatus): Long = when (status) {
        LikeStatus.Like -> 1L
        LikeStatus.Dislike -> -1L
        LikeStatus.None -> 0L
    }

    private fun dislikeWeight(status: LikeStatus): Long = if (status == LikeStatus.Dislike) 1L else 0L

    /**
     * Tapping a thumb is optimistic for everyone, signed in or not. The visible count moves
     * immediately; the network call only decides whether the choice survives a restart.
     */
    fun setLike(target: LikeStatus) {
        val id = current?.id ?: return
        val before = currentLike
        val next = if (before == target) LikeStatus.None else target
        likeOverrides = likeOverrides + (id to next)
        likeDeltas = likeDeltas + (id to ((likeDeltas[id] ?: 0L) + likeWeight(next) - likeWeight(before)))
        dislikeDeltas = dislikeDeltas + (id to ((dislikeDeltas[id] ?: 0L) + dislikeWeight(next) - dislikeWeight(before)))
        actionMessage = when (next) {
            LikeStatus.Like -> "Liked"
            LikeStatus.Dislike -> "Not for me"
            LikeStatus.None -> "Rating removed"
        }

        if (!Account.signedIn) return
        val previousAccount = accountState
        accountState = previousAccount?.copy(like = next)
        scope.launch {
            runCatching { InnerTube.setLike(id, next) }
                .onFailure {
                    if (current?.id == id) {
                        likeOverrides = likeOverrides + (id to before)
                        likeDeltas = likeDeltas + (id to ((likeDeltas[id] ?: 0L) - likeWeight(next) + likeWeight(before)))
                        dislikeDeltas = dislikeDeltas + (id to ((dislikeDeltas[id] ?: 0L) - dislikeWeight(next) + dislikeWeight(before)))
                        accountState = previousAccount
                        actionMessage = "Couldn't update your like."
                    }
                }
        }
    }

    fun toggleLike() = setLike(LikeStatus.Like)

    fun toggleDislike() = setLike(LikeStatus.Dislike)

    fun toggleSubscribe() {
        val before = accountState ?: return
        val channelId = before.channelId
            ?: details?.item?.channelUrl?.substringAfter("/channel/", "")?.takeIf { it.startsWith("UC") }
            ?: return
        val subscribe = before.subscribed != true
        accountState = before.copy(subscribed = subscribe, channelId = channelId)
        scope.launch {
            runCatching { InnerTube.setSubscribed(channelId, subscribe) }
                .onFailure { accountState = before; actionMessage = "Couldn't update your subscription." }
        }
    }

    fun toggleWatchLater() {
        val id = current?.id ?: return
        val add = !inWatchLater
        inWatchLater = add
        scope.launch {
            runCatching { InnerTube.setInWatchLater(id, add) }
                .onSuccess { actionMessage = if (add) "Saved to Watch later" else "Removed from Watch later" }
                .onFailure { inWatchLater = !add; actionMessage = "Couldn't update Watch later."; Log.w(TAG, "watch later $id", it) }
        }
    }


    fun saveToWatchLater(video: VideoItem) {
        scope.launch {
            runCatching { InnerTube.setInWatchLater(video.id, true) }
                .onSuccess {
                    if (current?.id == video.id) inWatchLater = true
                    actionMessage = "Saved to Watch later"
                }
                .onFailure { actionMessage = "Couldn't save to Watch later."; Log.w(TAG, "watch later ${video.id}", it) }
        }
    }

    



    fun setQuality(height: Int?, preferHdr: Boolean = QualityPreference.hdr) {
        QualityPreference.set(height, preferHdr)
        val player = controller ?: return
        val item = details?.item ?: current ?: return

        // The service rebuilds the source from the exact rendition StreamSelection
        // picked. Forcing a min/max height here would filter that rendition out when
        // an HDR row falls back to a lower SDR height, leaving the player with no
        // video track at all.
        if (item.isLive) {
            details = details?.copy(quality = height?.let { "${it}p" } ?: "Live")
            return
        }

        val position = player.currentPosition
        val playWhenReady = player.playWhenReady
        replaceCurrent(player, item, position)
        player.playWhenReady = playWhenReady
        val info = StreamCache.get(item.id) ?: return
        val picked = StreamSelection.pick(info)
        details = details?.copy(
            quality = picked.playedHeight?.let { "${it}p${if (picked.hdr) " HDR" else ""}" },
        )
    }

    /** Refresh the audio-track list from the resolved stream info. */
    fun refreshTracks() {
        val id = current?.id ?: return
        val cached = StreamCache.get(id)
        if (cached != null) {
            syncAudioPreference(cached)
            audioOptions = StreamSelection.audioOptions(cached)
            if (selectedSubtitleLanguage != null) setSubtitleLanguage(selectedSubtitleLanguage)
            return
        }
        scope.launch {
            val info = withContext(Dispatchers.IO) {
                runCatching { StreamCache.getOrLoad(id) }.getOrNull()
            } ?: return@launch
            if (current?.id != id) return@launch
            syncAudioPreference(info)
            audioOptions = StreamSelection.audioOptions(info)
            if (selectedSubtitleLanguage != null) setSubtitleLanguage(selectedSubtitleLanguage)
        }
    }

    /** A saved language that this video does not offer falls back to Original, not silence. */
    private fun syncAudioPreference(info: org.schabi.newpipe.extractor.stream.StreamInfo) {
        val wanted = AudioTrackPreference.key ?: return
        val offered = StreamSelection.audioTracks(info)
        if (offered.none { it.key == wanted || wanted.startsWith(it.key) }) AudioTrackPreference.reset()
    }

    /**
     * Swap the audio rendition without losing the place. The service re-reads the persisted
     * preference when it builds the next media source.
     */
    fun setAudioTrack(option: AudioTrackOption?) {
        AudioTrackPreference.set(if (option == null || option.isOriginal) null else option.key, option?.label ?: "Original")
        val player = controller ?: return
        val item = details?.item ?: current ?: return
        val position = player.currentPosition
        val playWhenReady = player.playWhenReady
        replaceCurrent(player, item, position)
        player.playWhenReady = playWhenReady
        actionMessage = "Audio: ${option?.label ?: "Original"}"
    }

    var selectedSubtitleLanguage by mutableStateOf<String?>(null)
        private set

    private var activeCues by mutableStateOf<List<ParsedCue>>(emptyList())
    private var subtitleFetchJob: kotlinx.coroutines.Job? = null

    fun setSubtitleLanguage(code: String?, trackUrl: String? = null) {
        selectedSubtitleLanguage = code
        subtitleFetchJob?.cancel()
        val p = controller
        try {
            if (code == null) {
                p?.trackSelectionParameters = p?.trackSelectionParameters
                    ?.buildUpon()
                    ?.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    ?.build() ?: return
                activeCues = emptyList()
                captionText = null
                actionMessage = "Captions off"
                return
            } else {
                p?.trackSelectionParameters = p?.trackSelectionParameters
                    ?.buildUpon()
                    ?.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    ?.setPreferredTextLanguage(code)
                    ?.build() ?: return
                actionMessage = "Captions on"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting subtitle language", e)
        }

        val videoId = current?.id ?: return
        val url = trackUrl ?: run {
            val info = StreamCache.get(videoId)
            info?.subtitles?.firstOrNull { it.languageTag == code }?.content
                ?: CaptionTracks.get(videoId)?.firstOrNull { it.languageTag == code }?.url
        }

        if (url != null) {
            subtitleFetchJob = scope.launch(Dispatchers.IO) {
                val cues = SubtitleParser.fetchAndParse(url)
                withContext(Dispatchers.Main) {
                    activeCues = cues
                    val pos = controller?.currentPosition ?: 0L
                    captionText = cues.firstOrNull { pos in it.startMs..it.endMs }?.text
                }
            }
        }
    }

    fun setCaptions(on: Boolean) {
        if (!on) {
            setSubtitleLanguage(null)
        } else {
            val videoId = current?.id
            val info = videoId?.let { StreamCache.get(it) }
            val firstCode = info?.subtitles?.firstOrNull { it.isUrl && it.content.isNotBlank() }?.languageTag
                ?: CaptionTracks.get(videoId.orEmpty())?.firstOrNull()?.languageTag
                ?: "en"
            setSubtitleLanguage(firstCode)
        }
    }


    private var autoRetries = 0
    private var autoRetryId: String? = null
    private fun autoRetry(id: String?): Boolean {
        if (id == null) return false
        if (autoRetryId != id) { autoRetryId = id; autoRetries = 0 }
        if (autoRetries >= 4) return false
        autoRetries++
        val n = autoRetries
        isBuffering = true
        scope.launch {
            delay(900L * n)
            if (current?.id == id) retry()
        }
        return true
    }
    fun retry() = current?.let { item -> StreamCache.invalidate(item.id); SourceFallback.reset(item.id); current = null; open(item) }

    fun togglePlay() {
        val player = controller ?: return
        // the song is still being opened: the player holds the one before (or nothing), so a press would start that or jump to the next; it only says "play when ready"
        if (loading) { player.playWhenReady = !player.playWhenReady; return }
        if (player.isPlaying) player.pause() else {
            if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            player.play()
        }
    }


    fun seekBy(deltaMs: Long): Long {
        val player = controller ?: return 0L
        val from = player.currentPosition
        seekTo(from + deltaMs)
        return positionMs - from
    }

    fun seekTo(ms: Long) {
        // the new video is not in the player yet (its stream is still being found): the place is kept for it, the old item is left alone
        val id = current?.id
        if (id != null && controller?.currentMediaItem?.mediaId != id) {
            val target = ms.coerceAtLeast(0L)
            earlySeek = id to target
            positionMs = target
            return
        }
        val player = controller ?: return
        val max = player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
        val target = ms.coerceIn(0L, max)
        positionMs = target
        player.seekTo(target)
    }

    fun beginScrubDragging() {
        if (scrubDragging) return
        val player = controller
        resumePlayAfterScrub = player?.isPlaying == true
        if (resumePlayAfterScrub) player?.pause()
        scrubDragging = true
    }


    fun endScrubDragging(seekMs: Long? = null) {
        if (!scrubDragging) return
        val player = controller
        val resume = resumePlayAfterScrub
        resumePlayAfterScrub = false
        scrubDragging = false
        scrubPreviewMs = null
        if (seekMs != null) seekTo(seekMs)
        if (resume) player?.play()
    }


    fun beginHoldSpeed(): Boolean {
        val player = controller ?: return false
        if (scrubDragging || speedBeforeHold != null) return false
        if (!player.isPlaying) return false
        speedBeforeHold = player.playbackParameters.speed
        holdSpeedActive = true
        previewSpeed(2f)
        return true
    }

    fun endHoldSpeed() {
        val restore = speedBeforeHold ?: return
        speedBeforeHold = null
        holdSpeedActive = false
        previewSpeed(restore)
    }


    fun previewSpeed(value: Float) {
        val player = controller ?: return
        val s = PlaybackSpeed.free(value)
        if (player.playbackParameters.speed != s) player.setPlaybackSpeed(s)
        speed = s
    }

    




    fun commitSpeed(value: Float) {
        previewSpeed(value)
        val s = PlaybackSpeed.free(value)
        if (!PlaybackSpeed.remember) return
        if (PlaybackSpeed.isNormal(s) && !PlaybackSpeed.isNormal(PlaybackSpeed.saved)) PlaybackSpeed.setRemember(false, 1f)
        else PlaybackSpeed.save(s)
    }

    fun toggleRememberSpeed() = PlaybackSpeed.setRemember(!PlaybackSpeed.remember, speed)


    /** The headphones of the picture-in-picture window turned audio-only on: back in the app it is turned off again (unless it was on before). */
    var audioFromPip = false
    var audioOnlyBeforePip = false

    fun setAudioOnly(on: Boolean) {
        AudioOnly.set(on)
        applyVideoTrack()
    }

    




    fun setBackground(background: Boolean) {
        if (wantBackground == background) return
        wantBackground = background
        if (isMusicMode) return
        applyVideoTrack()
    }

    





    private var wantBackground = false


    private fun applyVideoTrack() {
        runCatching {
            // (the background switch never touches the video track in the music player: toggling it made the decoder start again, an audible dip)
            // in the music player the video is off unless the Video view is open: nothing decodes a picture nobody sees
            val off = if (isMusicMode) !musicVideo else (AudioOnly.enabled || wantBackground)
            val player = controller ?: return
            if (player.trackSelectionParameters.disabledTrackTypes.contains(androidx.media3.common.C.TRACK_TYPE_VIDEO) == off) return
            Log.i(TAG, if (off) "video off (${if (AudioOnly.enabled) "audio only" else "background"})" else "video on")
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_VIDEO, off)
                .build()
        }
    }

    /**
     * The song went to the music player: the video stops for good (not only paused), so its media notification goes and the phone's live media card
     * shows the music player, not YTXTube. The place and the item stay, so play starts it again here.
     */
    fun handOffToMusic() {
        // a video still loading would start by itself when its stream came (the song then played in both players): the load is dropped too
        loadJob?.cancel()
        loading = false
        val player = controller ?: return
        player.playWhenReady = false
        player.stop()
        // and once more a moment later, in case a stream recovery or a late callback started it again
        val id = current?.id
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            runCatching { controller?.takeIf { it.isPlaying && current?.id == id }?.let { it.playWhenReady = false; it.stop() } }
        }, 1500)
    }

    fun close() {
        loadJob?.cancel()
        controller?.run { stop(); clearMediaItems() }
        queue = emptyList()
        expanded = false
        fullscreen = false
        portraitFullscreen = false
        sheet = null
        current = null
        details = null
        error = null
        loading = false
    }

    




    internal fun onConnected() {
        syncFromPlayer()
        applyVideoTrack()
        controller?.videoSize?.let(::takeVideoSize)
        pendingStart?.let { pendingStart = null; startPlayback(it); return }
        val player = controller ?: return
        rebuildQueue()
        val playing = player.currentMediaItem ?: return
        if (current != null || playing.mediaId.isBlank()) return
        val meta = playing.mediaMetadata
        val item = VideoItem(
            id = playing.mediaId,
            title = meta.title?.toString().orEmpty(),
            channel = meta.artist?.toString().orEmpty(),
            channelUrl = null,
            thumbnail = meta.artworkUri?.toString(),
            avatar = null,
            durationSec = player.duration.takeIf { it > 0 }?.div(1000) ?: 0L,
            views = -1,
            uploaded = null,
        )
        current = item
        loadJob = scope.launch {
            runCatching { YouTube.details(item.id) }.onSuccess { loaded ->
                details = if (isMusicMode) loaded else loaded.copy(
                    related = freshRecommendations(loaded.item.id, loaded.related, WatchedLog.recentIds()),
                )
                current = loaded.item
                refreshTracks()
            }
        }
    }

    internal fun syncFromPlayer() {
        val player = controller ?: return
        isPlaying = player.isPlaying
        // the new one fades in once it plays (not the old one still playing out while the new one loads)
        if (player.isPlaying && fadeInNext && player.currentMediaItem?.mediaId == current?.id) { fadeInNext = false; fadeVolume(0f, 1f, 450) }
        // a song fades out in its last two seconds, so the next one (which fades in) follows without a cut
        if (isMusicMode && player.isPlaying && !fadeInNext) {
            val dur = player.duration; val left = dur - player.currentPosition
            if (dur > 8000 && left in 0..2000) player.volume = (left / 2000f).coerceIn(0f, 1f)
            else if (player.volume < fineVolume && left > 2500) player.volume = fineVolume
        }

        isBuffering = player.playbackState == Player.STATE_BUFFERING || StreamRecovery.recovering == current?.id
        val cur = current
        if (cur != null && player.currentMediaItem?.mediaId != cur.id) {
            // the new video is still loading: the bar shows its own place (the early seek, else where it was left), not the old item's
            positionMs = earlySeek?.takeIf { it.first == cur.id }?.second ?: ResumeStore.startPosition(cur.id)
            bufferedMs = 0L
            durationMs = cur.durationSec * 1000L
        } else {
        positionMs = player.currentPosition.coerceAtLeast(0L)
        bufferedMs = player.bufferedPosition.coerceAtLeast(0L)
        durationMs = player.duration.takeIf { it > 0 } ?: ((current?.durationSec ?: 0L) * 1000L)
        }
        speed = player.playbackParameters.speed
        loopEnabled = player.repeatMode == Player.REPEAT_MODE_ONE
        loopAll = player.repeatMode == Player.REPEAT_MODE_ALL

        if (selectedSubtitleLanguage != null && activeCues.isNotEmpty()) {
            val pos = positionMs
            captionText = activeCues.firstOrNull { pos in it.startMs..it.endMs }?.text
        } else if (selectedSubtitleLanguage == null) {
            captionText = null
        }
    }

    internal val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer()
            if (events.contains(Player.EVENT_TIMELINE_CHANGED) || events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) rebuildQueue()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                val p = controller ?: return
                if (p.repeatMode == Player.REPEAT_MODE_ONE) return
                // the sleep timer stopped here: nothing starts by itself
                if (SleepTimer.takeHold()) return
                if (p.currentMediaItemIndex + 1 < p.mediaItemCount) {
                    p.seekTo(p.currentMediaItemIndex + 1, 0L)
                    p.play()
                } else if (autoPlayEnabled) {
                    autoPlayNext()
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (mediaItem != null) onPlayerMovedTo(mediaItem)
            // the next one of the queue (by itself or by the next button) fades in too, like a video picked from a list
            if (mediaItem != null && !swapping && reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) controller?.let { c -> c.volume = 0f; fadeVolume(0f, 1f, 350) }
            val lang = selectedSubtitleLanguage
            if (lang != null) {
                setSubtitleLanguage(lang)
            } else {
                captionText = null
                activeCues = emptyList()
            }
        }

        override fun onCues(cueGroup: androidx.media3.common.text.CueGroup) {
            val text = cueGroup.cues
                .mapNotNull { cue -> cue.text?.toString()?.takeIf { it.isNotBlank() } }
                .joinToString("\n")
            if (text.isNotBlank()) {
                captionText = text
            }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) = takeVideoSize(videoSize)

        override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
            val vs = controller?.videoSize ?: return
            if (vs.width <= 0 || vs.height <= 0) return
            val w = (vs.width * vs.pixelWidthHeightRatio).roundToInt()
            describeFormat(w, vs.height)
        }

        override fun onRenderedFirstFrame() {
            Log.i("YTXTubeTime", "first frame +${android.os.SystemClock.elapsedRealtime() - openedAt}ms")
            firstFrameRendered = true
            // it plays: an error shown a moment ago goes, and the next trouble starts its tries again
            autoRetries = 0
            if (error != null) error = null
        }

        override fun onPlayerError(e: PlaybackException) {
            val status = (e.cause as? androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException)?.responseCode
            Log.w(TAG, "playback error ${e.errorCodeName}${status?.let { " (HTTP $it)" } ?: ""} for ${current?.id}", e)

            if (e.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS && StreamRecovery.recovering == current?.id) return
            // first another source; the error only when every one failed
            if (current?.id != null && controller?.currentMediaItem?.mediaId == current?.id && trySwitchSource("player error ${e.errorCodeName}")) return
            // a refused stream or a lost connection: tried again by itself a few times (a pause longer each time) before the message is shown
            if (e.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS || e.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                e.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT || e.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED) {
                if (autoRetry(current?.id)) return
            }
            error = when (e.errorCode) {
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "Lost the connection. Check your network and try again."
                PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> "YouTube refused the stream. Try again."
                else -> "This video couldn't be played."
            }
        }
    }

    private fun takeVideoSize(videoSize: VideoSize) {
        if (videoSize.width <= 0 || videoSize.height <= 0) return
        videoAspect = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
        aspectFromFrames = true

        val w = (videoSize.width * videoSize.pixelWidthHeightRatio).roundToInt()
        describeFormat(w, videoSize.height)
    }


    private fun describeFormat(width: Int, height: Int) {
        val tier = qualityTier(width, height)
        if (decodedHeight != tier) {
            Log.i("YTXTubeTime", "now ${tier}p (${width}×${height}) at +${android.os.SystemClock.elapsedRealtime() - openedAt}ms")
        }
        decodedHeight = tier
        val formats = controller?.currentTracks?.groups.orEmpty()
            .filter { it.type == androidx.media3.common.C.TRACK_TYPE_VIDEO }
            .flatMap { g -> (0 until g.length).map { g.getTrackFormat(it) } }
        val format = formats.firstOrNull { it.height == height }
        if (format == null) {
            playingFormat = "${tier}p"
            return
        }
        run {
            val codec = when {
                format.codecs?.startsWith("avc") == true -> "H.264"
                format.codecs?.startsWith("vp9") == true || format.codecs?.startsWith("vp09") == true -> "VP9"
                format.codecs?.startsWith("av01") == true -> "AV1"
                else -> format.codecs ?: format.sampleMimeType ?: "?"
            }
            val auto = if (formats.size > 1) "Auto" else null
            val labelTier = qualityTier(format.width, format.height)
            val codecText = format.codecs?.lowercase(java.util.Locale.US).orEmpty()
            val hdr = format.colorInfo?.let {
                it.colorTransfer == C.COLOR_TRANSFER_ST2084 || it.colorTransfer == C.COLOR_TRANSFER_HLG ||
                    it.hdrStaticInfo != null
            } == true || codecText.contains("vp09.02") || codecText.contains("vp9.2") ||
                (codecText.startsWith("av01") &&
                    (codecText.split('.').getOrNull(3)?.take(2)?.toIntOrNull() ?: 0) >= 10)
            playingFormat = listOfNotNull(
                auto,
                "${labelTier}p",
                if (hdr) "HDR" else null,
                codec,
                format.id?.substringAfterLast(":")?.let { "itag $it" },
            ).joinToString(" · ")
        }
    }
}

@Composable
fun rememberPlayerState(): PlayerState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { PlayerState(scope) }
    DisposableEffect(context) {
        // bound through the app, not the screen: a screen that closes takes its bindings with it, and letting go afterwards threw "Service not registered"
        val app = context.applicationContext
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            runCatching { future.get() }.getOrNull()?.let { controller ->
                state.controller = controller
                controller.addListener(state.listener)
                state.onConnected()
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            state.controller?.removeListener(state.listener)
            MediaController.releaseFuture(future)
            state.controller = null
        }
    }

    LaunchedEffect(state.isPlaying) {
        while (isActive && state.isPlaying) {
            state.syncFromPlayer()
            delay(250)
        }
    }
    return state
}

enum class PlayerSheet { Quality, Comments, Queue, Settings, Speed, Audio, Subtitles }

private const val TAG = "YTXTube"
/** How long a video may sit on the spinner before the next source is tried. */
private const val START_TIMEOUT_MS = 12_000L
