package com.umutk.pulse.extras.music

import android.app.PendingIntent
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.common.MediaItem
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.umutk.pulse.extras.lyrics.LiveLyricsTicker
import com.umutk.pulse.extras.music.notif.NotifBtn
import com.umutk.pulse.extras.music.notif.NotifLayout
import com.umutk.pulse.extras.music.notif.NotifOutput
import com.umutk.pulse.extras.music.notif.NotifProvider
import com.umutk.pulse.extras.music.stats.MusicStats

/**
 * Keeps playback alive when the UI is gone: Media3 runs the foreground service and the media notification
 * while the player plays. The buttons come from [MusicSettings.notificationButtonIds]; custom ones are session commands
 * handled here. Needs the manifest entry (foregroundServiceType="mediaPlayback") in AndroidManifest.xml.
 */
class MusicPlaybackService : MediaLibraryService() {

    private var session: MediaLibrarySession? = null
    private val auto by lazy { AutoLibrary(this) }
    private val engine get() = MusicPlayerEngine.get(this)
    private val devices by lazy { getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    private var lyricsTicker: LiveLyricsTicker? = null
    private val btAutoplay = BluetoothAutoplayReceiver()

    private fun layout(): ImmutableList<androidx.media3.session.CommandButton> =
        NotifLayout.customLayout(this, MusicSettings.notificationButtonIds(this), engine.player)

    internal fun refresh() { session?.setCustomLayout(layout()) }

    // the media volume turned down to zero stops the song (a setting)
    private var pausedByZero = false
    private val volWatch = object : android.content.BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1) != android.media.AudioManager.STREAM_MUSIC) return
            val v = i.getIntExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", 1)
            // a headset was plugged in while the volume was zero: nothing played then, the song starts when the volume is turned up
            // a headset was plugged in at zero volume: the wait ends after a minute, and the song never starts over another player (YTXTube, a video, a call)
            if (waitForVolume && android.os.SystemClock.elapsedRealtime() - waitSince > 60_000L) waitForVolume = false
            if (v > 0 && waitForVolume) {
                waitForVolume = false
                if (!devices.isMusicActive && devices.mode == AudioManager.MODE_NORMAL) { Playlists.restore(c, engine); engine.play() }
                return
            }
            if (!MusicSettings.pauseAtZeroVolume(c)) return
            // the volume turned to zero stops the song, and turned up again it carries on (only when it was stopped by this)
            if (v == 0 && engine.player.playWhenReady) { pausedByZero = true; engine.pause(); SilentKeep.start() }
            else if (v > 0 && pausedByZero) { pausedByZero = false; SilentKeep.stop(); engine.play() }
            else if (v > 0) SilentKeep.stop()
        }
    }

    private var devCb: Any? = null
    /** A headset or speaker connected while the media volume was zero: play waits until the volume is turned up. */
    private var waitForVolume = false
    private var waitSince = 0L

    @androidx.annotation.RequiresApi(23)
    private inner class DevCb : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>?) {
            refresh()
            val types = added?.map { it.type }.orEmpty()
            val wired = types.any { it == AudioDeviceInfo.TYPE_WIRED_HEADSET || it == AudioDeviceInfo.TYPE_WIRED_HEADPHONES }
            val usb = types.any { it == AudioDeviceInfo.TYPE_USB_DEVICE || it == AudioDeviceInfo.TYPE_USB_HEADSET }
            // a USB DAC can pop loudly while it starts up: pause when one connects
            if (usb && MusicSettings.pauseUsbDac(this@MusicPlaybackService)) engine.pause()
            else if (wired && MusicSettings.resumeWired(this@MusicPlaybackService)) {
                // the volume is at zero: the song does not start now, it waits for the volume to be turned up
                if (devices.isMusicActive || devices.mode != AudioManager.MODE_NORMAL) return   // another player is on: it is not taken over
                if (devices.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) { waitForVolume = true; waitSince = android.os.SystemClock.elapsedRealtime() }
                else { Playlists.restore(this@MusicPlaybackService, engine); engine.play() }
            }
        }
        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>?) = refresh()
    }

    /**
     * The media card shows only once something was really played in this run: a widget, a tile or the Bluetooth check that loads the last queue (paused) must not
     * pop a card up out of nowhere.
     */
    private var everPlayed = false

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        if (!everPlayed && !session.player.playWhenReady) {
            // nothing was started: no card (a service started in the foreground by the system still gets its notification so it does not fail)
            if (!startInForegroundRequired) return
        }
        // Android throws updates away when an app sends more than five a second, and a change of song sends a burst: the last one, with the new song, was lost and the
        // old song stayed on the card. They are gathered here; the last one always goes out.
        val now = android.os.SystemClock.elapsedRealtime()
        idleHandler.removeCallbacks(cardLater)
        if (startInForegroundRequired || now - cardAt >= CARD_GAP) { cardAt = now; super.onUpdateNotification(session, startInForegroundRequired) }
        else idleHandler.postDelayed(cardLater, CARD_GAP - (now - cardAt))
    }
    private var cardAt = 0L
    private val cardLater = Runnable { session?.let { postCard(it) } }
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun postCard(s: MediaSession) { cardAt = android.os.SystemClock.elapsedRealtime(); super.onUpdateNotification(s, false) }

    /** A little after a song began the card is looked at: one that still names another song is taken away and put up anew. */
    private val cardCheck = Runnable {
        val s = session ?: return@Runnable
        if (!everPlayed || s.player.mediaItemCount == 0) return@Runnable
        val want = s.player.mediaMetadata.title?.toString().orEmpty()
        runCatching {
            val nm = getSystemService(android.app.NotificationManager::class.java)
            val id = androidx.media3.session.DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID
            val card = nm.activeNotifications.firstOrNull { it.id == id && it.tag == null }
            val has = card?.notification?.extras?.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString()
            if (card != null && want.isNotEmpty() && has != want) nm.cancel(id)
        }
        if (!isSessionAdded(s)) addSession(s)
        postCard(s)
    }

    private val listener = object : Player.Listener {
        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) { if (playWhenReady) everPlayed = true }
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) { idleHandler.removeCallbacks(cardCheck); idleHandler.postDelayed(cardCheck, 1800L) }
            if (events.containsAny(Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED, Player.EVENT_REPEAT_MODE_CHANGED,
                    Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_PLAYBACK_PARAMETERS_CHANGED)) refresh()
        }
    }

    private val callback = object : MediaLibrarySession.Callback {
        // the car and other media browsers (AutoLibrary)
        override fun onGetLibraryRoot(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, params: LibraryParams?): ListenableFuture<LibraryResult<MediaItem>> = auto.root(params)
        override fun onGetItem(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, mediaId: String): ListenableFuture<LibraryResult<MediaItem>> = auto.item(mediaId)
        override fun onGetChildren(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, parentId: String, page: Int, pageSize: Int, params: LibraryParams?): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> =
            auto.children(parentId, page, pageSize, params)
        override fun onSearch(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, query: String, params: LibraryParams?): ListenableFuture<LibraryResult<Void>> =
            auto.searched(session, browser, query, params)
        override fun onGetSearchResult(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, query: String, page: Int, pageSize: Int, params: LibraryParams?): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> =
            auto.searchResult(query, page, pageSize, params)
        override fun onSetMediaItems(mediaSession: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: MutableList<MediaItem>, startIndex: Int, startPositionMs: Long): ListenableFuture<MediaSession.MediaItemsWithStartPosition> =
            auto.resolve(mediaItems, startIndex, startPositionMs, engine)
        override fun onAddMediaItems(mediaSession: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: MutableList<MediaItem>): ListenableFuture<MutableList<MediaItem>> {
            val items = auto.resolve(mediaItems, 0, 0L, engine)
            return Futures.transform(items, { it!!.mediaItems.toMutableList() }, com.google.common.util.concurrent.MoreExecutors.directExecutor())
        }

        // "Respond to buttons" off: the headset / Bluetooth media keys do nothing
        @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
        override fun onMediaButtonEvent(s: MediaSession, controller: MediaSession.ControllerInfo, intent: Intent): Boolean =
            !MusicSettings.respondButtons(this@MusicPlaybackService)

        override fun onConnect(s: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
            val base = if (MusicSettings.carBrowse(this@MusicPlaybackService)) MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS else MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
            val cmds = base.buildUpon().also { b ->
                NotifBtn.values().filter { !it.builtin }.forEach { b.add(SessionCommand(NotifBtn.action(it), Bundle.EMPTY)) }
            }.build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(s).setAvailableSessionCommands(cmds).setCustomLayout(layout()).build()
        }

        override fun onCustomCommand(s: MediaSession, controller: MediaSession.ControllerInfo, cmd: SessionCommand, args: Bundle): ListenableFuture<SessionResult> {
            NotifBtn.values().firstOrNull { NotifBtn.action(it) == cmd.customAction }?.let { run(it) }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    private fun run(b: NotifBtn) {
        val p = engine.player
        when (b) {
            NotifBtn.SHUFFLE -> PlayModes.cycleShuffle(this)
            NotifBtn.REPEAT -> PlayModes.cycleRepeat(this)
            NotifBtn.FAV -> p.currentMediaItem?.mediaId?.let { MusicStats.toggleFavourite(this, it) }
            NotifBtn.CLOSE -> {
                engine.saveResume()
                // the user closed it: the watchdog must not bring it back
                com.umutk.pulse.extras.watchdog.ServiceWatchdog.setWanted(this, com.umutk.pulse.extras.watchdog.MusicPlaybackService::class.java, false)
                p.stop(); p.clearMediaItems()
                pauseAllPlayersAndStopSelf()
                idleHandler.post { runCatching { engine.unbind() } }
            }
            NotifBtn.OUTPUT -> NotifOutput.cycle(this)
            NotifBtn.SLEEP -> if (engine.sleepLeftMs.value != 0L) engine.setSleep(0) else engine.setSleep(30)
            NotifBtn.SPEED -> { MusicSettings.setSpeed(this, NotifLayout.nextSpeed(p.playbackParameters.speed)); engine.reloadSettings() }
            NotifBtn.REW -> p.seekTo((p.currentPosition - 10_000L).coerceAtLeast(0L))
            NotifBtn.FWD -> p.seekTo(if (p.duration > 0) minOf(p.currentPosition + 30_000L, p.duration) else p.currentPosition + 30_000L)
            // Needs the app visible or the overlay permission: Android blocks activity starts from a notification action otherwise.
            NotifBtn.LYRICS, NotifBtn.NOISE, NotifBtn.EQ -> runCatching { startActivity(hubIntent(b.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            else -> {}
        }
        refresh()
    }

    /** Opens the Music hub (the launcher alias routes to it); [open] names a sheet for the hub to show. */
    private fun hubIntent(open: String? = null) = Intent().setClassName(packageName, "$packageName.ExtraToolActivity").putExtra("route", "music").also { i -> open?.let { i.putExtra(EXTRA_OPEN, it) } }

    /** The Winamp notification card's buttons come here as service commands. */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "pulse.winamp.prev" -> engine.previous()
            "pulse.winamp.next" -> engine.next()
            "pulse.winamp.play" -> if (engine.player.isPlaying) engine.pause() else engine.play()
        }
        val r = super.onStartCommand(intent, flags, startId)
        // started as a foreground service but nothing plays (no card is posted, so the system's "startForeground within seconds" is never met and it ends the app with a crash):
        // the service stops itself in time
        if (intent?.action == null) android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ if (!everPlayed && !engine.player.playWhenReady) stopSelf() }, 3500L)
        return r
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        setMediaNotificationProvider(NotifProvider(this))
        val pi = PendingIntent.getActivity(this, 0, Intent().setClassName(packageName, "$packageName.ExtraToolActivity").putExtra("route", "music").putExtra(EXTRA_OPEN, "player").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        session = MediaLibrarySession.Builder(this, engine.player, callback).setBitmapLoader(com.umutk.pulse.extras.music.notif.NotifArt(this)).setSessionActivity(pi).setCustomLayout(layout()).build()
        engine.player.addListener(listener)
        engine.player.addListener(idleWatch)
        if (android.os.Build.VERSION.SDK_INT >= 23) { val cb = DevCb(); devCb = cb; devices.registerAudioDeviceCallback(cb, null) }
        ContextCompat.registerReceiver(this, volWatch, IntentFilter("android.media.VOLUME_CHANGED_ACTION"), ContextCompat.RECEIVER_EXPORTED)
        ContextCompat.registerReceiver(this, btAutoplay, IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED), ContextCompat.RECEIVER_NOT_EXPORTED)
        lyricsTicker = LiveLyricsTicker(this, engine) {
            session?.let { onUpdateNotification(it) }
            com.umutk.pulse.widgets.music.LyricsWidget.refresh(this)
        }.also { it.start() }
        live = this
        // started (or bound by a widget, the launcher or the lock screen) but nothing plays: it does not stay for hours; two minutes later it ends unless music started
        idleHandler.postDelayed(idleStop, 2 * 60_000L)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = session

    // paused and left alone: the service does not stay in the background for good. Ten minutes after the music stops (and is not started again) the place is
    // saved and the service ends; the next play starts it again where it was
    private val idleHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val idleStop = Runnable {
        if (!engine.player.isPlaying && !engine.player.playWhenReady) {
            runCatching { engine.saveResume() }
            com.umutk.pulse.extras.watchdog.ServiceWatchdog.setWanted(this, com.umutk.pulse.extras.watchdog.MusicPlaybackService::class.java, false)
            pauseAllPlayersAndStopSelf()
            // the player's own link keeps a stopped service alive: it lets go, so the service really ends (the next play makes it again)
            idleHandler.post { runCatching { engine.unbind() } }
        }
    }
    private val idleWatch = object : androidx.media3.common.Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            idleHandler.removeCallbacks(idleStop)
            if (!isPlaying) idleHandler.postDelayed(idleStop, 10 * 60_000L)
        }
    }

    // the app swiped away from the recent apps while nothing plays: the service goes with it
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!engine.player.playWhenReady) { runCatching { engine.saveResume() }; pauseAllPlayersAndStopSelf() }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        SilentKeep.stop()
        live = null
        if (android.os.Build.VERSION.SDK_INT >= 23) (devCb as? AudioDeviceCallback)?.let { devices.unregisterAudioDeviceCallback(it) }
        runCatching { unregisterReceiver(btAutoplay) }
        runCatching { unregisterReceiver(volWatch) }
        lyricsTicker?.stop(); lyricsTicker = null
        runCatching { engine.player.removeListener(listener) }
        runCatching { engine.player.removeListener(idleWatch) }
        idleHandler.removeCallbacks(idleStop); idleHandler.removeCallbacks(cardLater); idleHandler.removeCallbacks(cardCheck)
        session?.release()
        session = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_OPEN = "notif_open"
        private const val CARD_GAP = 320L
        private var live: MusicPlaybackService? = null
        /** Rebuilds the notification buttons after the settings changed. */
        fun relayout() { live?.refresh() }
        /** The service janitor's sweep: a player that is not playing ends now (its place is kept), as it would ten minutes after a pause. */
        fun sweep() { live?.let { s -> s.idleHandler.post(s.idleStop) } }
    }
}
