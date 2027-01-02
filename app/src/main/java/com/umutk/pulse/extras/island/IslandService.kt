package com.umutk.pulse.extras.island

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.Gravity
import android.view.WindowManager
import androidx.core.graphics.drawable.toBitmap
import com.umutk.pulse.Compat
import com.umutk.pulse.QuietChannel
import com.umutk.pulse.R
import com.umutk.pulse.extras.lyrics.LyricsListenerService

/** Pulse's one notification listener (see ListenerAccess): the history, the count of the day, the icon badges and the watch are fed here too. Gives the island the notifications other apps post, and a component the media sessions can be read with. Declared in the manifest. */
class IslandListenerService : NotificationListenerService() {
    companion object {
        @Volatile var live: IslandListenerService? = null
        /** In an app on its own the listener is only needed while the island (or the watch link, which reads the notifications through it) is on. */
        fun wanted(c: Context): Boolean { IslandPrefs.load(c); return com.umutk.pulse.ListenerAccess.one || IslandPrefs.on || com.umutk.pulse.features.watch.WatchLink.enabled(c) }
        /** The island was switched on: the system binds the listener again. */
        fun rebind(c: Context) { if (Build.VERSION.SDK_INT >= 24) runCatching { requestRebind(ComponentName(c, IslandListenerService::class.java)) } }
        /** The island was switched off: the listener lets go (the notification access stays granted, nothing runs in the background). */
        fun release(c: Context) { if (Build.VERSION.SDK_INT >= 24 && !wanted(c)) runCatching { live?.requestUnbind() } }
    }
    override fun onListenerConnected() {
        super.onListenerConnected()
        live = this
        // the access was granted for the island: while the island is off, the system had kept this listener running in the background for nothing
        if (Build.VERSION.SDK_INT >= 24 && !wanted(this)) { runCatching { requestUnbind() }; return }
        if (com.umutk.pulse.ListenerAccess.one) { com.umutk.pulse.features.watch.WatchNotifs.listener = this; runCatching { com.umutk.pulse.extras.launcher.LauncherBadges.request(this) } }
    }
    override fun onListenerDisconnected() { live = null; if (com.umutk.pulse.features.watch.WatchNotifs.listener === this) com.umutk.pulse.features.watch.WatchNotifs.listener = null; super.onListenerDisconnected() }
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (com.umutk.pulse.ListenerAccess.one) runCatching {
            com.umutk.pulse.extras.launcher.LauncherBadges.request(this, sbn)
            com.umutk.pulse.extras.notifhist.NotifHist.onPosted(this, sbn)
            if (sbn.packageName != packageName && !sbn.isOngoing) com.umutk.pulse.features.NoteCount.add(this)
            if (com.umutk.pulse.BuildConfig.APP_CORE && sbn.notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY == 0) { val x = sbn.notification.extras
                com.umutk.pulse.extras.routine.RoEngine.note(this, sbn.packageName, x.getCharSequence("android.title")?.toString().orEmpty(), (x.getCharSequence("android.bigText") ?: x.getCharSequence("android.text"))?.toString().orEmpty(), sbn.notification.category, sbn.isOngoing) }
        }
        val imp = runCatching { currentRanking.let { r -> android.service.notification.NotificationListenerService.Ranking().also { x -> r.getRanking(sbn.key, x) }.importance } }.getOrDefault(3)
        IslandService.live?.let { it.light(sbn, imp); it.onNotification(sbn, imp) }
        // a one-time code in any notification reaches the keyboard's bar, whichever Pulse listener is on
        if (sbn.packageName != packageName) runCatching { val e = sbn.notification.extras; com.umutk.pulse.extras.keyboard.KbOtp.onNotification(this, sbn.packageName, (e.getCharSequence("android.title")?.toString().orEmpty() + " " + e.getCharSequence("android.text")?.toString().orEmpty() + " " + e.getCharSequence("android.bigText")?.toString().orEmpty())) }
    }
    override fun onNotificationRemoved(sbn: StatusBarNotification) { if (com.umutk.pulse.ListenerAccess.one) runCatching { com.umutk.pulse.extras.launcher.LauncherBadges.request(this, sbn) }; IslandService.live?.let { it.remove("n:" + sbn.key); it.led?.remove(sbn.key); com.umutk.pulse.extras.island.ess.EssSources.onRemoved(it, sbn.key); it.countUnread() } }
}

/** Starts the island again after a restart, when it was on. */
class IslandBoot : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != Intent.ACTION_BOOT_COMPLETED) return
        IslandPrefs.load(c)
        if (IslandPrefs.on && Compat.canOverlay(c)) IslandService.start(c)
        if (com.umutk.pulse.features.watch.WatchLink.enabled(c)) com.umutk.pulse.features.watch.WatchLink.setEnabled(c, true)
    }
}

/**
 * The island: one small window at the top of the screen that shows what is going on (the song, a notification, a charger, a headset, the volume, the torch, an app
 * that was removed, a screenshot) and opens on a tap. It runs as a foreground service so the system leaves it alone.
 */
class IslandService : Service() {
    companion object {
        @Volatile var live: IslandService? = null
        fun start(c: Context) { val i = Intent(c, IslandService::class.java); if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i) }
        fun stop(c: Context) { c.stopService(Intent(c, IslandService::class.java)) }
        /** The pill outlined and always there, to place it over the camera while the sliders are moved. */
        fun calibrate(on: Boolean) { live?.let { s -> s.main.post { s.view?.calibrating = on; s.refresh(); s.led?.relayout() } } }
        fun demo(c: Context) { live?.demo() }
        fun testLight() { live?.testLight() }
        fun relayoutLight() { live?.relayoutLight() }
        /** A look's set, the privacy dots or the status bar settings changed: the island draws, hosts and watches again. */
        fun restyle() { live?.let { s -> s.main.post { s.view?.restyle(); s.win?.restyle(); s.watchPriv(); s.refresh() } } }
    }

    internal val main = Handler(Looper.getMainLooper())
    private lateinit var wm: WindowManager
    internal var view: IslandView? = null
    internal var win: IslandWindow? = null
    private var netCb: android.net.ConnectivityManager.NetworkCallback? = null
    private val items = LinkedHashMap<String, IslandItem>()
    private val expire = HashMap<String, Runnable>()
    private val labels = HashMap<String, String>()
    private var controller: MediaController? = null
    private var pausedSince = 0L
    private var lastArtKey = ""
    private var lastArt: Bitmap? = null
    private var lastColor = 0
    private var plugged = false
    private var torchOn = false
    private var torchId: String? = null
    internal var led: NotifLed? = null
    // the song's timed lyrics, looked up once per song (any player); while a line is shown the island is read more often, so the words light in time
    @Volatile private var lyrKey = ""
    @Volatile private var lyrRes: com.umutk.pulse.extras.lyrics.LyricsResult? = null
    private fun lyricsFor(key: String, title: String, artist: String, album: String?, dur: Long) {
        if (key == lyrKey) return
        lyrKey = key; lyrRes = null
        val ctx = applicationContext
        Thread {
            val r = runCatching { kotlinx.coroutines.runBlocking { com.umutk.pulse.extras.lyrics.Lyrics.forTrack(ctx, title, artist, album, dur, com.umutk.pulse.extras.lyrics.Lyrics.pathOf(ctx, title, artist, dur)) } }.getOrNull()
            if (lyrKey == key) lyrRes = r?.takeIf { it.synced && it.lines.size >= 3 }
        }.start()
    }
    /** The island rests with the screen off (Settings > Monitor): nothing is read then, and it is read less often while nothing plays. */
    private var rest = true
    private val poll = object : Runnable {
        override fun run() {
            pollMusic()
            val m = items["music"]
            main.postDelayed(this, if (m?.lyric != null) 200L else if (!rest || m?.playing == true) 700L else 2500L)
        }
    }
    private fun startPoll() {
        rest = com.umutk.pulse.features.Lean.on(this, com.umutk.pulse.features.Lean.REST)
        main.removeCallbacks(poll)
        if (!rest || runCatching { getSystemService(android.os.PowerManager::class.java).isInteractive }.getOrDefault(true)) main.post(poll)
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        IslandPrefs.load(this)
        // the listener that hands the island the notifications is bound again (it lets go while the island is off)
        IslandListenerService.rebind(this)
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(QuietChannel("island", com.umutk.pulse.tr("Island", "Ada"), NotificationManager.IMPORTANCE_LOW))
        val n = androidx.core.app.NotificationCompat.Builder(this, "island").setSmallIcon(R.drawable.ic_ad_island_fg).setContentTitle(com.umutk.pulse.tr("Island on", "Ada açık")).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(9, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(9, n)
        if (!Compat.canOverlay(this)) { stopSelf(); return }
        live = this
        wm = getSystemService(WindowManager::class.java)
        val v = IslandView(this)
        // a plain overlay, or a window of its own that blurs what is under it when the look's set asks for the launcher's blur (IslandWindow)
        val w = IslandWindow(this, v)
        v.onSize = { a, b -> w.size(a, b) }
        v.onTransport = { a -> transport(a) }
        v.onDismiss = { id -> dismissed(id) }
        v.onLong = { openSettings() }
        view = v; win = w
        v.visibility = android.view.View.GONE
        v.locked = runCatching { getSystemService(android.app.KeyguardManager::class.java).isKeyguardLocked }.getOrDefault(false)
        if (!w.attach()) { stopSelf(); return }
        led = NotifLed(this, wm)
        cacheLabels()
        registerSources()
        runCatching { com.umutk.pulse.extras.island.ess.EssSources.register(this) }
        watchNet()
        watchPriv()
        countUnread()
        startPoll()
        refresh()
    }

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int = START_STICKY

    override fun onDestroy() {
        live = null
        main.removeCallbacksAndMessages(null)
        // the island is off: its notification listener lets go too, unless the watch link still reads through it
        IslandListenerService.release(this)
        runCatching { unregisterReceiver(cast) }; castThread?.quitSafely(); castThread = null
        runCatching { com.umutk.pulse.extras.island.ess.EssSources.unregister(this) }
        runCatching { contentResolver.unregisterContentObserver(shots) }
        torchCb?.let { runCatching { getSystemService(CameraManager::class.java).unregisterTorchCallback(it) } }
        led?.hide(); led = null
        IslandPriv.stop(this)
        IslandPriv.restoreBar()
        netCb?.let { k -> runCatching { getSystemService(android.net.ConnectivityManager::class.java).unregisterNetworkCallback(k) } }; netCb = null
        win?.detach(); win = null
        view = null
        super.onDestroy()
    }

    // ---- what is shown ----------------------------------------------------------------------------------------------------------------------
    internal fun refresh() {
        val shown = items.values.filter { IslandPrefs.enabled(it.kind) }
        view?.setItems(shown)
        bar(shown.isNotEmpty())
    }

    // ---- root / Shizuku (IslandPriv) ------------------------------------------------------------------------------------------------------------
    /** The privacy dots follow the camera, the microphone and the location (as set). */
    internal fun watchPriv() { IslandPriv.watch(this) { d -> view?.dots = d } }

    /** The status bar's parts go away while the island stands in for them (always, or only while it shows something); whole again on the lock screen when set. */
    private fun bar(busy: Boolean) {
        val lockedNow = view?.locked == true
        val hide = IslandPrefs.on && IslandPrefs.sb && !(IslandPrefs.sbLock && lockedNow) && (IslandPrefs.sbMode != "busy" || busy)
        IslandPriv.statusBar(hide)
    }

    /** How many notifications of other apps wait in the shade (for the resting pill's badge). */
    internal fun countUnread() {
        val l = IslandListenerService.live ?: return
        val n = runCatching { l.activeNotifications.count { it.packageName != packageName && it.isClearable && it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0 } }.getOrDefault(0)
        main.post { view?.unread = n }
    }

    /** Wi-Fi, mobile data or nothing, for the resting pill. */
    private fun watchNet() {
        if (Build.VERSION.SDK_INT < 24) return
        runCatching {
            val cm = getSystemService(android.net.ConnectivityManager::class.java)
            val cb = object : android.net.ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(n: android.net.Network, caps: android.net.NetworkCapabilities) {
                    val k = when {
                        caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
                        caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) -> "cell"
                        else -> "other"
                    }
                    main.post { view?.net = k }
                }
                override fun onLost(n: android.net.Network) { main.post { view?.net = "none" } }
            }
            cm.registerDefaultNetworkCallback(cb)
            netCb = cb
        }
    }

    /** An alert was slid away: it may go from the shade too (as set). */
    private fun dismissed(id: String) {
        val key = items[id]?.key
        if (IslandPrefs.dismissClears && key != null) runCatching { IslandListenerService.live?.cancelNotification(key) }
        remove(id)
    }

    fun post(item: IslandItem) {
        if (!IslandPrefs.enabled(item.kind)) return
        main.post {
            items[item.id] = item
            expire.remove(item.id)?.let { main.removeCallbacks(it) }
            val ttl = if (item.ttl > 0) IslandPrefs.ttlOf(item.kind, item.ttl) else 0L
            if (ttl > 0) Runnable { remove(item.id) }.also { expire[item.id] = it; main.postDelayed(it, ttl) }
            refresh()
        }
    }

    fun remove(id: String) { main.post { items.remove(id); expire.remove(id)?.let { main.removeCallbacks(it) }; refresh() } }

    private fun openSettings() { runCatching { startActivity(Intent(this, com.umutk.pulse.ExtraToolActivity::class.java).putExtra("route", "island").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

    fun demo() {
        post(IslandItem("demo", "uninstall", "Island", "This is how an alert looks", ttl = 5000, prio = 3, acts = listOf(IslandAct("Settings") { openSettings() })))
    }

    // ---- music: the playing session, read about once a second ------------------------------------------------------------------------------
    private fun listener(): ComponentName? {
        val en = Settings.Secure.getString(contentResolver, "enabled_notification_listeners").orEmpty()
        return listOf(ComponentName(this, IslandListenerService::class.java), ComponentName(this, LyricsListenerService::class.java)).firstOrNull { en.contains(it.flattenToString()) || en.contains(it.className) }
    }

    private fun pollMusic() {
        if (!IslandPrefs.music) { remove("music"); return }
        val comp = listener() ?: return
        val list = try { getSystemService(MediaSessionManager::class.java).getActiveSessions(comp) } catch (e: SecurityException) { return }
        val playingC = list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        val now = SystemClock.elapsedRealtime()
        // a song that was paused stays on the island for a while, so it can be started again from there
        val c = playingC ?: list.firstOrNull { it.metadata != null && it.playbackState?.state == PlaybackState.STATE_PAUSED && controller?.sessionToken == it.sessionToken }?.let {
            if (pausedSince == 0L) pausedSince = now
            if (now - pausedSince < 45_000) it else null
        }
        if (playingC != null) pausedSince = 0L
        if (c == null) { controller = null; pausedSince = 0L; remove("music"); return }
        val m = c.metadata
        if (m == null) { remove("music"); return }
        val playing = playingC != null
        controller = c
        val title = m.getString(MediaMetadata.METADATA_KEY_TITLE) ?: m.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: return
        val artist = m.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: m.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) ?: m.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE).orEmpty()
        val key = c.packageName + "|" + title + "|" + artist
        if (key != lastArtKey) {
            lastArtKey = key
            lastArt = m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: m.getBitmap(MediaMetadata.METADATA_KEY_ART) ?: m.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            lastColor = lastArt?.let { b -> runCatching { androidx.palette.graphics.Palette.from(b).generate().let { p -> p.getVibrantColor(p.getMutedColor(p.getDominantColor(0))) } }.getOrDefault(0) } ?: 0
        }
        val dur = m.getLong(MediaMetadata.METADATA_KEY_DURATION)
        val ps = c.playbackState ?: return
        val pos = ps.position + if (playing) ((SystemClock.elapsedRealtime() - ps.lastPositionUpdateTime) * ps.playbackSpeed).toLong() else 0L
        val pkg = c.packageName
        val old = items["music"]
        var lyric: String? = null; var sung = -1
        if (IslandPrefs.lyrics) {
            lyricsFor(key, title, artist, m.getString(MediaMetadata.METADATA_KEY_ALBUM), dur)
            val res = lyrRes
            val ln = if (playing) com.umutk.pulse.extras.lyrics.LiveLyrics.currentLine(res, (pos + 150).toInt()) else null
            val words = ln != null && ln.words.isNotEmpty()
            if (ln != null && ln.text.isNotBlank() && (words || !IslandPrefs.lyricsWords)) {
                lyric = ln.text; sung = if (words) com.umutk.pulse.extras.lyrics.LiveLyrics.sungChars(ln, (pos + 150).toInt()) else -1
            } else if (playing && res != null && old?.lyric != null && (!IslandPrefs.lyricsWords || res.lines.any { it.words.isNotEmpty() })) {
                // the short gap between two lines keeps the last one up
                lyric = old.lyric; sung = if (old.sung >= 0) old.lyric.length else -1
            }
        }
        main.post {
            items["music"] = IslandItem("music", "music", com.umutk.pulse.extras.music.shownTitle(title), artist, lastArt, lastColor, if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else -1f, playing = playing, prio = 2, at = old?.at ?: System.currentTimeMillis(),
                lyric = lyric, sung = sung, app = labels[pkg].orEmpty(), pkg = pkg, pos = pos.coerceAtLeast(0L), dur = if (dur > 0) dur else -1L,
                onTap = { packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } })
            refresh()
        }
    }

    private fun transport(a: String) {
        val t = controller?.transportControls ?: return
        when (a) {
            "prev" -> t.skipToPrevious()
            "next" -> t.skipToNext()
            else -> if (controller?.playbackState?.state == PlaybackState.STATE_PLAYING) t.pause() else t.play()
        }
        main.postDelayed({ pollMusic() }, 250)
    }

    /** The notification light: lit for a notification that makes a sound or a vibration (unless silent ones are wanted too), put out when it is dismissed or the phone is unlocked. */
    fun light(sbn: StatusBarNotification, importance: Int) {
        if (!IslandPrefs.led || sbn.packageName == packageName) return
        val n = sbn.notification
        if (n.flags and Notification.FLAG_ONGOING_EVENT != 0 || n.flags and Notification.FLAG_GROUP_SUMMARY != 0 || n.category == Notification.CATEGORY_TRANSPORT || n.category == Notification.CATEGORY_PROGRESS || n.category == Notification.CATEGORY_SERVICE) return
        if (!IslandPrefs.ledSilent && importance < NotificationManager.IMPORTANCE_DEFAULT) return
        val col = if (n.color != 0) n.color else runCatching { androidx.palette.graphics.Palette.from(packageManager.getApplicationIcon(sbn.packageName).toBitmap(48, 48)).generate().let { p -> p.getVibrantColor(p.getDominantColor(Color.WHITE)) } }.getOrDefault(Color.WHITE)
        main.post { led?.add(sbn.key, col or 0xFF000000.toInt()) }
    }

    fun testLight() { main.post { led?.test(main) } }
    fun relayoutLight() { main.post { led?.relayout() } }

    // ---- notifications of other apps ------------------------------------------------------------------------------------------------------------
    fun onNotification(sbn: StatusBarNotification, importance: Int = NotificationManager.IMPORTANCE_DEFAULT) {
        countUnread()
        // codes, progress, calls, timers and navigation first (ess/EssSources): those have a card of their own
        if (runCatching { com.umutk.pulse.extras.island.ess.EssSources.onPosted(this, sbn) }.getOrDefault(false)) return
        if (!IslandPrefs.notif || sbn.packageName == packageName || sbn.packageName in IslandPrefs.blockApps) return
        // a notification that makes no sound stays in the shade (as set, after Expressive Cutout)
        if (IslandPrefs.ignoreSilent && importance < NotificationManager.IMPORTANCE_DEFAULT) return
        val n = sbn.notification
        if (n.flags and Notification.FLAG_ONGOING_EVENT != 0 || n.flags and Notification.FLAG_GROUP_SUMMARY != 0 || n.category == Notification.CATEGORY_TRANSPORT || n.category == Notification.CATEGORY_PROGRESS || n.category == Notification.CATEGORY_SERVICE) return
        val ex = n.extras
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (ex.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return
        val icon = runCatching { packageManager.getApplicationIcon(sbn.packageName).toBitmap(96, 96) }.getOrNull()
        val pi = n.contentIntent
        val app = labels[sbn.packageName] ?: sbn.packageName
        post(IslandItem("n:" + sbn.key, "notif", title.ifEmpty { app }, text, icon, ttl = 5500, prio = 3, acts = if (IslandPrefs.showActs) actsOf(n, title) else emptyList(),
            at = sbn.postTime, app = app, pkg = sbn.packageName, key = sbn.key,
            onTap = { runCatching { pi?.send() ?: packageManager.getLaunchIntentForPackage(sbn.packageName)?.let { startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } } }))
    }

    /** The notification's own buttons (up to three): one that takes text opens the small reply dialog, the others run as the shade runs them. */
    private fun actsOf(n: Notification, who: String): List<IslandAct> = (n.actions ?: emptyArray()).filter { it.title != null && it.actionIntent != null }.take(3).map { a ->
        val reply = a.remoteInputs?.any { it.allowFreeFormInput } == true
        IslandAct(a.title.toString()) {
            if (reply) {
                val id = System.nanoTime().toString()
                IslandReplyActivity.pending[id] = a
                runCatching { startActivity(Intent(this, IslandReplyActivity::class.java).putExtra(IslandReplyActivity.EXTRA, id).putExtra(IslandReplyActivity.EXTRA_TITLE, who).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            } else runCatching { a.actionIntent.send() }
        }
    }

    // ---- the system's own events -----------------------------------------------------------------------------------------------------------------
    private fun cacheLabels() { Thread { runCatching { packageManager.getInstalledApplications(0).forEach { labels[it.packageName] = packageManager.getApplicationLabel(it).toString() } } }.start() }

    private var castThread: android.os.HandlerThread? = null
    private val cast = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) { val app = applicationContext; main.post { if (live === this@IslandService) receiver.onReceive(app, i) } }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val now = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                    val pct = (100f * i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) / i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)).toInt()
                    if (now && !plugged || (now && items.containsKey("charge"))) post(IslandItem("charge", "charge", "Charging", "$pct%", level = pct / 100f, ttl = 4500, prio = 3))
                    if (!now && plugged) { remove("charge"); post(IslandItem("unplug", "unplug", com.umutk.pulse.tr("Unplugged", "Şarjdan çıkarıldı"), "$pct%", level = pct / 100f, ttl = 3000, prio = 3)) }
                    plugged = now
                }
                Intent.ACTION_USER_PRESENT -> {
                    led?.clear()
                    view?.locked = false; refresh()
                    post(IslandItem("unlock", "unlock", com.umutk.pulse.tr("Unlocked", "Kilit açıldı"), "", ttl = 1500, prio = 3))
                }
                Intent.ACTION_SCREEN_OFF -> { if (com.umutk.pulse.features.Lean.on(c, com.umutk.pulse.features.Lean.REST)) main.removeCallbacks(poll); view?.locked = true; if (view?.isOpen == true) view?.collapse(); refresh() }
                Intent.ACTION_SCREEN_ON -> { startPoll(); view?.locked = runCatching { getSystemService(android.app.KeyguardManager::class.java).isKeyguardLocked }.getOrDefault(false); refresh() }
                "android.hardware.usb.action.USB_STATE" -> {
                    val on = i.getBooleanExtra("connected", false)
                    if (on && !usbOn) post(IslandItem("usb", "usb", "USB", com.umutk.pulse.tr("Connected", "Bağlandı"), ttl = 3000, prio = 3))
                    usbOn = on
                }
                Intent.ACTION_HEADSET_PLUG -> if (i.getIntExtra("state", 0) == 1) post(IslandItem("headset", "headset", "Headphones", "Connected", ttl = 3500, prio = 3))
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val dev = if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java) else @Suppress("DEPRECATION") i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    val name = try { dev?.name } catch (e: SecurityException) { null }
                    post(IslandItem("bt", "bt", name ?: "Bluetooth", "Connected", ttl = 3500, prio = 3))
                }
                "android.media.VOLUME_CHANGED_ACTION" -> {
                    val s = i.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1); val v = i.getIntExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", -1)
                    if (s < 0 || v < 0) return
                    val max = (getSystemService(AudioManager::class.java)).getStreamMaxVolume(s).coerceAtLeast(1)
                    val name = when (s) { AudioManager.STREAM_MUSIC -> "Media"; AudioManager.STREAM_RING -> "Ring"; AudioManager.STREAM_ALARM -> "Alarm"; AudioManager.STREAM_VOICE_CALL -> "Call"; AudioManager.STREAM_NOTIFICATION -> "Notifications"; else -> "Volume" }
                    post(IslandItem("volume", "volume", name, "${(100 * v / max)}%", level = v.toFloat() / max, ttl = 1800, prio = 4))
                }
                Intent.ACTION_PACKAGE_ADDED -> i.data?.schemeSpecificPart?.let { p -> Thread { runCatching { labels[p] = packageManager.getApplicationLabel(packageManager.getApplicationInfo(p, 0)).toString() } }.start() }
                Intent.ACTION_PACKAGE_FULLY_REMOVED -> {
                    val p = i.data?.schemeSpecificPart ?: return
                    if (i.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return
                    post(IslandItem("uninstall", "uninstall", labels[p] ?: p, "Uninstalled", ttl = 5000, prio = 3))
                }
            }
        }
    }

    private var torchCb: CameraManager.TorchCallback? = null
    private var usbOn = false

    private val shots = object : ContentObserver(main) {
        override fun onChange(selfChange: Boolean) { main.removeCallbacks(shotCheck); main.postDelayed(shotCheck, 700) }
    }
    private val shotCheck = Runnable { checkShot() }

    private fun checkShot() {
        if (!IslandPrefs.shot) return
        if (checkSelfPermission(if (Build.VERSION.SDK_INT >= 33) android.Manifest.permission.READ_MEDIA_IMAGES else android.Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) return
        runCatching {
            val cols = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME, MediaStore.Images.Media.DATE_ADDED, MediaStore.Images.Media.DATA)
            contentResolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cols, null, null, MediaStore.Images.Media.DATE_ADDED + " DESC LIMIT 1")?.use { c ->
                if (!c.moveToFirst()) return
                val name = c.getString(1).orEmpty(); val path = c.getString(3).orEmpty(); val added = c.getLong(2)
                if (System.currentTimeMillis() / 1000 - added > 8 || !(name.contains("screenshot", true) || path.contains("screenshot", true))) return
                val id = c.getLong(0)
                val uri = Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id.toString())
                val thumb = runCatching { if (Build.VERSION.SDK_INT >= 29) contentResolver.loadThumbnail(uri, android.util.Size(256, 256), null) else null }.getOrNull()
                post(IslandItem("shot:$id", "shot", "Screenshot", "Saved", thumb, ttl = 7000, prio = 3, acts = listOf(
                    IslandAct("Share") { startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/*").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                    IslandAct("Copy") { (getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newUri(contentResolver, "screenshot", uri)) },
                ), onTap = { startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)) }))
            }
        }
    }

    private fun registerSources() {
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED); addAction(Intent.ACTION_USER_PRESENT); addAction(Intent.ACTION_HEADSET_PLUG); addAction(BluetoothDevice.ACTION_ACL_CONNECTED); addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_SCREEN_OFF); addAction("android.hardware.usb.action.USB_STATE")
        }
        val pf = IntentFilter().apply { addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_FULLY_REMOVED); addDataScheme("package") }
        // taken on a thread of its own and handed on: a busy main thread then never holds a broadcast open (#349, "not responding" on screen on)
        val off = android.os.HandlerThread("island-cast").also { it.start(); castThread = it }
        val relay = Handler(off.looper)
        if (Build.VERSION.SDK_INT >= 33) { registerReceiver(cast, f, null, relay, Context.RECEIVER_EXPORTED); registerReceiver(cast, pf, null, relay, Context.RECEIVER_EXPORTED) } else { registerReceiver(cast, f, null, relay); registerReceiver(cast, pf, null, relay) }
        runCatching { contentResolver.registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, shots) }
        runCatching {
            val cm = getSystemService(CameraManager::class.java)
            val cb = object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    torchOn = enabled; torchId = cameraId
                    if (enabled) post(IslandItem("torch", "torch", "Torch", "On", prio = 2, acts = listOf(IslandAct("Turn off") { runCatching { cm.setTorchMode(cameraId, false) } })))
                    else remove("torch")
                }
            }
            torchCb = cb
            cm.registerTorchCallback(cb, main)
        }
    }
}
