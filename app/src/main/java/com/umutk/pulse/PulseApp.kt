package com.umutk.pulse

import android.app.Application
import android.content.ComponentCallbacks2
import com.umutk.pulse.extras.lyrics.LyricsMigrate
import com.umutk.pulse.features.Lean
import com.umutk.pulse.features.MemCaches
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** This process's name. Application.getProcessName() exists only from Android 9; calling it on an older phone crashed the start. */
private val ownProcess: String? by lazy {
    if (android.os.Build.VERSION.SDK_INT >= 28) Application.getProcessName()
    else runCatching { java.io.File("/proc/self/cmdline").readText().substringBefore('\u0000').trim().ifEmpty { null } }.getOrNull()
}

/** Frees the picture caches when no Pulse screen is in front. Services (Motion cues, overlays, alerts) are not touched. */
class PulseApp : Application(), androidx.work.Configuration.Provider, coil.ImageLoaderFactory {
    private fun procName(): String = ownProcess ?: packageName
    /**
     * Every picture of the app (covers, artist photos, thumbnails of YTXTube and YouTube Music) is fetched once and kept on the disk until the cache is cleared,
     * whatever the server says about keeping it (its headers asked for a new download each time, so an artist page loaded its pictures again on every visit).
     * Each process keeps its own folder (the disk cache cannot be shared between processes).
     */
    override fun newImageLoader(): coil.ImageLoader {
        val proc = runCatching { procName() }.getOrDefault(packageName).substringAfter(':', "main")
        loaderMade = true
        // each process has a folder of its own: the ones that show few pictures get a small one
        val diskMb = if (!Lean.on(this, Lean.SMALLCACHE)) 200L else if (proc == "main" || proc == "ytx" || proc == "music") 64L else 16L
        return coil.ImageLoader.Builder(this)
            .respectCacheHeaders(false)
            // 10% of the process's memory class (it was 15% of the large heap, about 75 MB in every process); emptied when no Pulse screen is in front (onTrimMemory)
            .memoryCache { coil.memory.MemoryCache.Builder(this).maxSizePercent(0.10).build() }
            .diskCache { coil.disk.DiskCache.Builder().directory(cacheDir.resolve("images_$proc")).maxSizeBytes(diskMb * 1024 * 1024).build() }
            .crossfade(true)
            .build()
    }

    // WorkManager starts itself, in every process of the app, from this configuration: the launcher, Files and the other windows run in their own processes, where the
    // start-up provider did not start it, and the first use of it (the music player's lyrics work, for one) crashed with "WorkManager is not initialized properly"
    override val workManagerConfiguration: androidx.work.Configuration
        get() = androidx.work.Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        OfM3.app = this
        // Shizuku hands its connection to the main process alone: it passes it on to the others (the launcher asks for it, Shell.linkShizuku)
        if (BuildConfig.ROOT_ALLOWED) runCatching { rikka.shizuku.ShizukuProvider.enableMultiProcessSupport(procName() == packageName) }
        // the delete locks of Files are checked by every delete in Pulse, in both processes
        runCatching { com.umutk.pulse.features.FilesKeep.init(this) }
        Compat.app = this
        // a small update that is in place: it stands, and its files lie over those of the APK
        runCatching { Live.up(this) }
        // services and alarms run without any screen: without this they spoke the phone's language, not the one chosen in Pulse
        runCatching { Opt.loadLang(this) }
        // the password service is asked for an answer within three seconds: its process starts with nothing else in it
        if (runCatching { procName().endsWith(":pass") }.getOrDefault(false)) return
        // a web page of the phone has a process of its own: the whole memory of a process is the page's. Android lets one process at a time use a WebView folder, so it has its own too
        if (runCatching { procName().endsWith(":html") }.getOrDefault(false)) {
            if (android.os.Build.VERSION.SDK_INT >= 28) runCatching { android.webkit.WebView.setDataDirectorySuffix("html") }
            return
        }
        // an extra app left with two home-screen icons goes back to one; a standalone app gets "App icon" on a long press of its icon
        Thread {
            runCatching { com.umutk.pulse.extras.store.LauncherGlass.fixTwins(this) }
            runCatching {
                val alias = Standalone.ALIAS
                if (android.os.Build.VERSION.SDK_INT >= 25 && Standalone.on && alias in com.umutk.pulse.extras.store.LauncherGlass.ALIASES) {
                    val i = android.content.Intent(android.content.Intent.ACTION_VIEW).setClassName(this, "com.umutk.pulse.ExtraToolActivity").putExtra("route", "appicon")
                    getSystemService(android.content.pm.ShortcutManager::class.java).addDynamicShortcuts(listOf(android.content.pm.ShortcutInfo.Builder(this, "appicon")
                        .setShortLabel(tr("App icon", "Uygulama ikonu")).setIcon(android.graphics.drawable.Icon.createWithResource(this, R.drawable.launch_palette)).setIntent(i).build()))
                }
            }
        }.start()
        // Android 10 and older: the storage permission is asked from the first screen (files, folders and picked pictures need it)
        if (android.os.Build.VERSION.SDK_INT in 23..29) registerActivityLifecycleCallbacks(object : android.app.Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(a: android.app.Activity, b: android.os.Bundle?) {}
            override fun onActivityStarted(a: android.app.Activity) {}
            override fun onActivityResumed(a: android.app.Activity) { if (a.javaClass.name.startsWith("com.umutk.pulse") && !a.isFinishing) Compat.askLegacyStorage(a) }
            override fun onActivityPaused(a: android.app.Activity) {}
            override fun onActivityStopped(a: android.app.Activity) {}
            override fun onActivitySaveInstanceState(a: android.app.Activity, b: android.os.Bundle) {}
            override fun onActivityDestroyed(a: android.app.Activity) {}
        })
        // Android's "override force-dark" (developer options) repaints every screen, also the ones whose theme is Android's own: Pulse's text came out
        // unreadable (issue #51). Each window turns it off before its first frame; Pulse draws its own dark looks.
        if (android.os.Build.VERSION.SDK_INT >= 29) registerActivityLifecycleCallbacks(object : android.app.Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(a: android.app.Activity, b: android.os.Bundle?) { runCatching { a.window.decorView.isForceDarkAllowed = false } }
            override fun onActivityStarted(a: android.app.Activity) {}
            // the home app check (issue #49): each time a Pulse screen comes up
            override fun onActivityResumed(a: android.app.Activity) { runCatching { com.umutk.pulse.extras.launcher.HomeKeeper.check(a) } }
            override fun onActivityPaused(a: android.app.Activity) {}
            override fun onActivityStopped(a: android.app.Activity) {}
            override fun onActivitySaveInstanceState(a: android.app.Activity, b: android.os.Bundle) {}
            override fun onActivityDestroyed(a: android.app.Activity) {}
        })
        // a screen angle held from the quick tile is held again after the process restarts (main process only: one overlay)
        if (procName() == packageName) { runCatching { com.umutk.pulse.features.RotationHold.restore(this) }; com.umutk.pulse.features.StartupQueue.later("dirsizes") { com.umutk.pulse.features.ExDirSizes.warmIfOld(this) } }
        // a process of an extra app that nothing uses ends by itself (features/Lean.kt)
        com.umutk.pulse.features.IdleExit.install(this, runCatching { procName() }.getOrDefault(packageName))
        // the decorative fonts fetched on first use are kept here (BundledFonts.kt)
        OnDemandFonts.dir = java.io.File(filesDir, "fonts")
        // the keyboard's "Block Circle to Search" left the phone's search off (the app was stopped while the keyboard was up): it goes back now
        runCatching { if (com.umutk.pulse.extras.keyboard.CtsGuard.pending(this)) com.umutk.pulse.extras.keyboard.CtsGuard.restore(this) }
        // once: the keyboard's old "Block Circle to Search" left the phone's search off; it is turned back on (Pulse's own take-over of the home bar is kept)
        runCatching {
            val fx = getSharedPreferences("pulse_cts_system", MODE_PRIVATE)
            if (!fx.getBoolean("root_fix_1", false) && runCatching { procName() == packageName }.getOrDefault(true)) {
                Thread {
                    runCatching {
                        // tried again at the next start while root / Shizuku is not there yet
                        if (!com.umutk.pulse.extras.cts.CtsSystem.privileged()) return@Thread
                        fx.edit().putBoolean("root_fix_1", true).apply()
                        com.umutk.pulse.extras.keyboard.CtsGuard.repair(this)
                    }
                }.start()
            }
        }
        // Pulse's accessibility services that Android switched off go back on (root / secure settings)
        // the home screen's process lives on when the main one is gone: it puts App Lock (and the other Pulse services) back on too
        if (runCatching { procName().let { it == packageName || it == "$packageName:launcher" } }.getOrDefault(true)) runCatching { A11yKeeper.start(this) }
        // before the first unlock only the keyboard runs (its data comes from the device storage, see PulseKeyboardService): the rest waits for the unlock
        if (android.os.Build.VERSION.SDK_INT >= 24 && runCatching { !(getSystemService(USER_SERVICE) as android.os.UserManager).isUserUnlocked }.getOrDefault(false)) return
        // Android lets only one process use a WebView data folder: a second process that opens a WebView while another holds it crashes ("Using WebView from more than one
        // process at once", seen when Game Hub opened while YTXTube ran). Every extra process gets a data folder of its own; the main process keeps the default one.
        if (android.os.Build.VERSION.SDK_INT >= 28) runCatching {
            val pn = procName()
            if (pn != packageName) android.webkit.WebView.setDataDirectorySuffix(pn.substringAfter(':').ifBlank { "x" })
        }
        // a crash is written to Download/Pulse/crash.txt, so it can be read on the phone
        CrashSaver.install(this)
        // the daily sweep of Pulse's temporary files and the low-space check (in the main and Files processes, well after start)
        runCatching { com.umutk.pulse.features.StorageCare.startup(this) }
        if (procName() == packageName) com.umutk.pulse.features.StartupQueue.laterOnce("one-listener") { ListenerAccess.moveOver(this) }
        // Termux and the other tools are shown again at every start of Pulse (after a reboot too, once the shell is up): they are never hidden
        if (procName() == packageName) com.umutk.pulse.features.StartupQueue.laterOnce("unhide") { com.umutk.pulse.extras.gamehub.unhideTools(this, wait = true) }
        // the analyzer counts the frames of every Pulse screen while it is in front (only when it is on)
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            private val stops = java.util.WeakHashMap<android.app.Activity, () -> Unit>()
            override fun onActivityResumed(a: android.app.Activity) { runCatching { LookKeeper.resumed(a) }; main.removeCallbacks(restAi); stops[a] = com.umutk.pulse.features.FrameWatch.attach(a, a.window, a.javaClass.simpleName) }
            override fun onActivityPaused(a: android.app.Activity) { runCatching { LookKeeper.paused(a) }; stops.remove(a)?.invoke() }
            override fun onActivityCreated(a: android.app.Activity, b: android.os.Bundle?) {}
            // the window that came up last in this process: a window that stops later must not put Pulse's look over it (AppLookGuard.leave)
            override fun onActivityStarted(a: android.app.Activity) { AppLookGuard.started(a); runCatching { LookKeeper.back(a) } }
            override fun onActivityStopped(a: android.app.Activity) {}
            override fun onActivitySaveInstanceState(a: android.app.Activity, b: android.os.Bundle) {}
            override fun onActivityDestroyed(a: android.app.Activity) { stops.remove(a)?.invoke() }
        })
        // after an update Pulse's code is compiled ahead of time at once (root or Shizuku), not only at the phone's night-time compile (ArtCompile)
        if (runCatching { procName() == packageName }.getOrDefault(true)) runCatching { com.umutk.pulse.features.ArtCompile.afterUpdate(this) }
        // the player widgets (Poweramp, Winamp, music) redraw when any Pulse app starts, the screen comes on or the phone unlocks, so they never stay blank
        if ((!BuildConfig.SOLO || BuildConfig.STANDALONE == "music") && runCatching { procName() == packageName }.getOrDefault(true))
            runCatching { com.umutk.pulse.extras.music.widgets.WidgetWake.install(this) }
        // an app on its own has none of Pulse Core's background work (DNS watching, the App manager list, packs, ads, the update folder ...): a constant, so none of that code is in the app
        if (BuildConfig.SOLO) {
            val main = runCatching { procName() == packageName }.getOrDefault(true)
            // the apps that run services Android may mark "Not working" repair them, and Nearby sharing stays visible for LocalSend
            if (main && BuildConfig.STANDALONE in setOf("keyboard", "blackout", "launcher")) runCatching { com.umutk.pulse.features.A11yRepair.schedule(this) }
            if (main && BuildConfig.STANDALONE == "localsend") runCatching { com.umutk.pulse.extras.localsend.LocalSendEngine.keepAlive(this) }
            if (BuildConfig.STANDALONE == "music") CoroutineScope(Dispatchers.IO).launch { LyricsMigrate.run(this@PulseApp) }
            PerfLog.init(this)
            return
        }
        if (runCatching { procName() == packageName }.getOrDefault(true)) {
            runCatching { Updates.schedule(this) }
        }
        // the APKs of Pulse's own updates that stayed in Download/Pulse/Updates and are not newer than this version are deleted (an old one was left there); nothing is downloaded by itself
        // apps hidden by the old Root manager are shown again (the page is gone)
        if (procName() == packageName) com.umutk.pulse.features.StartupQueue.later("smart-hide-undo") { com.umutk.pulse.features.SmartHide.undo(this) }
        if (procName() == packageName) com.umutk.pulse.features.StartupQueue.later("old-updates") {
            runCatching {
                val cur = BuildConfig.VERSION_NAME.split('.').mapNotNull { it.toIntOrNull() }
                PulseDirs.updates().listFiles()?.filter { it.isFile && it.name.endsWith(".apk", true) }?.forEach { f ->
                    val v = Regex("\\d+(\\.\\d+)+").find(f.name)?.value?.split('.')?.mapNotNull { it.toIntOrNull() } ?: return@forEach
                    val older = v.zip(cur).firstOrNull { it.first != it.second }?.let { it.first < it.second } ?: (v.size <= cur.size)
                    if (older) f.delete()
                }
            }
        }
        // once for each version, in the main process: the notification channels an older version made with the icon badge on are removed, and made again (without it) by the code that posts to them:
        // Android does not let an app turn the badge off of a channel that exists, and every extra app of Pulse wore the dot. (Alarm channels and a channel that holds a running
        // foreground service are left alone.)
        if (android.os.Build.VERSION.SDK_INT >= 26 && procName() == packageName) runCatching {
            val sp = getSharedPreferences("p", MODE_PRIVATE)
            if (sp.getInt("badge_sweep", 0) < BuildConfig.VERSION_CODE) {
                val nm = getSystemService(android.app.NotificationManager::class.java)
                nm.notificationChannels.filter { it.canShowBadge() && listOf("alarm", "lucid", "awake", "snooze", "timer", "ring", "nowbar", "miscellaneous").none { k -> it.id.contains(k, true) } }
                    .forEach { runCatching { nm.deleteNotificationChannel(it.id) } }
                sp.edit().putInt("badge_sweep", BuildConfig.VERSION_CODE).apply()
            }
        }
        // the performance record (a setting, see PerfLog): in every process
        PerfLog.init(this)
        // an own Private DNS for Wi-Fi and for mobile data (a setting): watched in the main process only
        if (runCatching { procName() == packageName }.getOrDefault(true)) runCatching { com.umutk.pulse.features.DnsPerNet.start(this) }
        // accessibility services Android marked "Not working" are switched off and on again (with root, Shizuku or the secure-settings grant), and are on by default
        if (runCatching { procName() == packageName }.getOrDefault(true)) runCatching { com.umutk.pulse.features.A11yRepair.schedule(this) }
        // unused background services stop (01, 06, 12, 18 o'clock, and after 10 unused minutes); Settings > Battery
        if (runCatching { procName() == packageName }.getOrDefault(true)) runCatching { com.umutk.pulse.features.ServiceJanitor.schedule(this) }
        // the lyrics kept in the app's data and cache move beside their songs, once, in the background
        if (runCatching { procName() == packageName }.getOrDefault(true))
            com.umutk.pulse.features.StartupQueue.later("lyrics-move") { kotlinx.coroutines.runBlocking { LyricsMigrate.run(this@PulseApp) } }
        // the folders Pulse made in Downloads before are moved under Download/Pulse (once the storage permission is there; nothing happens without it)
        if (procName() == packageName) com.umutk.pulse.features.StartupQueue.later("dirs-move") { PulseDirs.migrateAll() }
        // music extras (Canvas clips, artist pictures, covers) and Game Hub pictures and games go outside app data (Download/Pulse/Data), once
        if (procName() == packageName) com.umutk.pulse.features.StartupQueue.later("big-files") { BigFiles.moveAll(this); com.umutk.pulse.extras.music.poweramp.PowerampCovers.tidy(this); com.umutk.pulse.extras.store.StoreInstaller.moveToDefault(this) }
        // the older-look icons and full-size Windows wallpapers download automatically at first start, from the main process only
        if (procName() == packageName) com.umutk.pulse.features.StartupQueue.later("packs") { com.umutk.pulse.extras.store.PackAuto.firstRun(this) }
        // the ads start (play build) and Premium is checked with Google Play, so a reinstall gets it back
        com.umutk.pulse.ads.PulseAds.init(this)
        com.umutk.pulse.ads.PulseAds.restorePremium(this)
        // nearby sharing stays visible while Pulse runs (the keyboard keeps this process alive), so a phone whose LocalSend page is closed is still found
        if (runCatching { procName() == packageName }.getOrDefault(false)) runCatching { com.umutk.pulse.extras.localsend.LocalSendEngine.keepAlive(this) }
        // the main process only: the list of the App manager is read in the background, so that page opens already filled
        if (runCatching { procName() == packageName }.getOrDefault(false))
            com.umutk.pulse.features.StartupQueue.later("app-list") { com.umutk.pulse.features.prewarmAppManager(this@PulseApp) }
    }

    @Volatile private var loaderMade = false

    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    private val restAi = Runnable { Thread { runCatching { com.umutk.pulse.extras.ai.AiEngine.rest() } }.start() }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // memory runs low while Pulse is still in front: the pictures shrink, or all go on a phone with little memory or when it is critical
        if ((level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW || level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) && Lean.on(this, Lean.LOWMEM)) {
            val all = level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL || MemCaches.lowRam(this)
            MemCaches.trim(half = !all)
            if (all) {
                if (loaderMade) runCatching { coil.Coil.imageLoader(this).memoryCache?.clear() }
                com.umutk.pulse.extras.music.trimArtCache()
                com.umutk.pulse.extras.video.trimVideoThumbs()
                com.umutk.pulse.features.Thumbs.trim()
            }
        }
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            main.removeCallbacks(restAi); main.postDelayed(restAi, 120_000L)
            // the pictures held in memory go when the screens go (they come back from the disk cache); only where a loader was made, so none is made here
            if (loaderMade) runCatching { coil.Coil.imageLoader(this).memoryCache?.clear() }
            com.umutk.pulse.extras.music.trimArtCache()
            com.umutk.pulse.extras.video.trimVideoThumbs()
            com.umutk.pulse.features.Thumbs.trim()
            // every other picture cache has put itself on this list (FilePreviews, WallThumbs, MsgPics, ImgThumbs, ...)
            MemCaches.trim(half = false)
        }
    }
}
