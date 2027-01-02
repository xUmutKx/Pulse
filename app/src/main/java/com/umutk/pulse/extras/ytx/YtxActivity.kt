package com.umutk.pulse.extras.ytx

import androidx.compose.animation.core.animateDecay
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.umutk.pulse.extras.ytx.glass.layerBackdrop
import com.umutk.pulse.extras.ytx.glass.rememberCombinedBackdrop
import com.umutk.pulse.extras.ytx.glass.rememberLayerBackdrop
import kotlinx.coroutines.launch

private var splashPlayed = false
/** How many windows of YTXTube are open: the caches of a closed one are not wiped under a new one. */
private val openWindows = java.util.concurrent.atomic.AtomicInteger(0)

/** When the person last touched YTXTube or typed in it; heavy work that can wait does not start in the middle of that. */
internal object YtxQuiet {
    @Volatile private var at = 0L
    fun touched() { at = android.os.SystemClock.uptimeMillis() }
    fun busy() = android.os.SystemClock.uptimeMillis() - at < 2_500L
}

/**
 * Circle to Search opened over YTXTube: the video does not jump into picture-in-picture (auto-enter would take it the moment the search
 * covers the page). [hold] turns auto-enter off on the open YTXTube at once; when YTXTube is in front again it is turned back on ([rev]).
 */
object YtxPipGate {
    @Volatile var heldAt = 0L; private set
    var rev by androidx.compose.runtime.mutableIntStateOf(0)
    internal var live: java.lang.ref.WeakReference<YtxActivity>? = null
    fun held() = android.os.SystemClock.elapsedRealtime() - heldAt < 15_000L
    fun hold() {
        heldAt = android.os.SystemClock.elapsedRealtime()
        live?.get()?.let { a -> a.runOnUiThread { runCatching { a.pipController?.updateAutoPip(false) } } }
    }
    fun release() { if (heldAt != 0L) { heldAt = 0L; rev++ } }
}

class YtxActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    internal var playerHolder: PlayerState? = null
    internal var shortsPlayerHolder: androidx.media3.exoplayer.ExoPlayer? = null
    internal var pipController: PipController? = null
    internal var intentHandler: ((Intent) -> Unit)? = null
    internal fun refreshKeyboardVideoState() {
        com.umutk.pulse.extras.keyboard.KeyboardPrefs.setVideoPlayback(
            this,
            "ytx",
            (playerHolder?.isPlaying == true && playerHolder?.isMusicMode == false) || shortsPlayerHolder?.isPlaying == true,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        openWindows.incrementAndGet()
        YTXTubeApplication.init(this)
        YtxPerf.load(this)
        // YTX's own look (AMOLED black and white by default, or a Windows look) is in place before the first frame
        YtxLook.load(this)
        com.umutk.pulse.AppLookGuard.enter({ YtxLook.apply() }, {})
        // the home of the last time is read from the disk while the window is made (it shows on the first frame; the new feed replaces it)
        FeedCache.prefetch("home")
        super.onCreate(savedInstanceState)
        if (com.umutk.pulse.StandaloneSetup.gate(this)) return
        enableEdgeToEdge()
        setHighestRefreshRate()

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        // the opening (a play mark and a line, about half a second) plays when the app starts, not when the window is made again
        val playSplash = savedInstanceState == null && !splashPlayed
        setContent {
            YtxTubeTheme {
                var splash by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(playSplash) }
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                    YtxTubeApp()
                    if (splash) YtxSplash { splash = false; splashPlayed = true }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        YtxLook.apply()
        idle.removeCallbacks(sleep); CpuGuard.stop()
        // after the first frames: making the WebView for it held the window's return
        if (timersPaused) { idle.removeCallbacks(wake); idle.postDelayed(wake, 700L) }
    }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean { YtxQuiet.touched(); return super.dispatchTouchEvent(ev) }

    private val wake = Runnable {
        if (timersPaused) { timersPaused = false; runCatching { android.webkit.WebView(this).apply { resumeTimers(); destroy() } } }
    }

    // in the background with nothing playing the page's scripts (the token page, ads of the web player) stop after a minute: the system logged the ytx process using a whole core there
    private val idle = android.os.Handler(android.os.Looper.getMainLooper())
    private var timersPaused = false
    private val sleep = Runnable {
        // still playing: look again in a minute, or the scripts stay awake for hours after the sound is paused from the notification
        if (playerHolder?.isPlaying == true || isInPictureInPictureMode) { again(); return@Runnable }
        timersPaused = true
        runCatching { android.webkit.WebView(this).apply { pauseTimers(); destroy() } }
    }

    private fun again() { idle.removeCallbacks(sleep); idle.postDelayed(sleep, 60_000L) }

    override fun onResume() {
        super.onResume()
        YtxPipGate.live = java.lang.ref.WeakReference(this); YtxPipGate.release()
        setHighestRefreshRate()
        // back from the headphones button of the picture-in-picture window: the video comes back and plays (unless audio-only was on before)
        playerHolder?.let { p ->
            if (p.audioFromPip) {
                p.audioFromPip = false
                if (!p.audioOnlyBeforePip) { p.setAudioOnly(false); }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        shortsPlayerHolder?.pause()
    }

    // memory: the thumbnails held in RAM go when the screen is left or the system asks (they come back from the disk cache)
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN || level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW || level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) {
            runCatching { coil.Coil.imageLoader(this).memoryCache?.clear() }
        }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    // closed for good (not a rotation) with nothing playing in the background: the played videos' cache is cleaned, unless YTXTube was opened again meanwhile.
    // The thumbnails stay while they are few: wiped at each close, the next start had to download and unpack every picture again, so it lagged and one after a short leave did not
    override fun onDestroy() {
        val wipe = isFinishing && playerHolder?.isPlaying != true
        super.onDestroy()
        openWindows.decrementAndGet()
        if (wipe) {
            val app = applicationContext
            Thread {
                Thread.sleep(3_000L)
                if (openWindows.get() > 0) return@Thread
                runCatching { MediaCache.wipe(app) }
                runCatching { coil.Coil.imageLoader(app).diskCache?.let { if (it.size > 80L * 1024 * 1024) it.clear() } }
                runCatching { java.io.File(app.cacheDir, "updates").deleteRecursively() }
            }.start()
        }
    }

    override fun onStop() {
        super.onStop()
        shortsPlayerHolder?.pause()
        stoppedAt = android.os.SystemClock.elapsedRealtime()
        idle.removeCallbacks(wake); idle.removeCallbacks(sleep); idle.postDelayed(sleep, 60_000L)
        CpuGuard.watch(this) { YtxDownloadService.running }
    }

    // back after a while away (not a moment in another screen of Pulse or the share sheet): YTXTube opens on Home, not on the page it was left on
    private var stoppedAt = 0L
    override fun onRestart() {
        super.onRestart()
        if (stoppedAt > 0 && android.os.SystemClock.elapsedRealtime() - stoppedAt > 30_000L) YtxEntry.backHome++
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!PipSettings.enabled || YtxPipGate.held()) return
        val sp = shortsPlayerHolder
        if (sp != null && sp.isPlaying) {
            // Shorts should not enter PiP or play in background
            sp.pause()
            return
        }
        val pip = pipController ?: return
        if (!pip.supported) return
        val p = playerHolder
        if (p != null && p.isPlaying && !p.isMusicMode) {
            pip.enter(p.videoAspect.takeIf { it > 0 } ?: (16f / 9f))
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intentHandler?.invoke(intent)
    }

    /** A video is on screen: the panel is not held at its highest rate (the system picks what suits the video), unless the setting says otherwise. */
    private var videoOnScreen = false
    internal fun videoPlaying(on: Boolean) {
        videoOnScreen = on
        setHighestRefreshRate()
    }

    private fun setHighestRefreshRate() {
        runCatching {
            if (videoOnScreen && PlayerExtras.calmRefresh) {
                val lp = window.attributes
                if (lp.preferredDisplayModeId != 0 || lp.preferredRefreshRate != 0f) {
                    lp.preferredDisplayModeId = 0
                    lp.preferredRefreshRate = 0f
                    window.attributes = lp
                }
                return
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val disp = display ?: return
                val currentMode = disp.mode
                val modes = disp.supportedModes
                val bestMode = modes
                    .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
                    .maxByOrNull { it.refreshRate }
                    ?: modes.maxByOrNull { it.refreshRate }
                if (bestMode != null) {
                    val lp = window.attributes
                    lp.preferredDisplayModeId = bestMode.modeId
                    lp.preferredRefreshRate = bestMode.refreshRate
                    window.attributes = lp
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                @Suppress("DEPRECATION")
                val disp = windowManager.defaultDisplay ?: return
                val currentMode = disp.mode
                val modes = disp.supportedModes
                val bestMode = modes
                    .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
                    .maxByOrNull { it.refreshRate }
                    ?: modes.maxByOrNull { it.refreshRate }
                if (bestMode != null) {
                    val lp = window.attributes
                    lp.preferredDisplayModeId = bestMode.modeId
                    window.attributes = lp
                }
            }
        }
    }

    /**
     * HDR video only reaches the panel when the window opts into the HDR color mode.
     * Without this the compositor tone-maps 10-bit BT.2020 frames back to SDR.
     * Only while such a video is open: with it on, every frame of the lists, the search and the keyboard's slide is drawn in a deeper, heavier format too.
     */
    internal fun setHdrOutput(on: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            @Suppress("DEPRECATION")
            val disp = display ?: return
            val want = if (on && disp.hdrCapabilities?.supportedHdrTypes?.isNotEmpty() == true) android.content.pm.ActivityInfo.COLOR_MODE_HDR else android.content.pm.ActivityInfo.COLOR_MODE_DEFAULT
            if (window.colorMode != want) { window.colorMode = want }
        }
    }
}

/** Whether Shorts has its own tab in the bottom bar. Off by default in Pulse (Shorts stays reachable from Home); Settings switches it on. */
object NavSettings {
    private const val PREFS = "appearance"
    var showShorts by androidx.compose.runtime.mutableStateOf(false)
        private set
    /** The Music tab: off by default (music is the music player's job); it can be turned on in the settings. */
    var showMusic by androidx.compose.runtime.mutableStateOf(false)
        private set
    /** Wide layout: the share of the width the video column takes (the list of videos gets the rest). */
    var splitPct by androidx.compose.runtime.mutableIntStateOf(35)
        private set
    fun updateSplit(context: android.content.Context, v: Int) { splitPct = v.coerceIn(25, 70); context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit().putInt("split_pct", splitPct).apply() }
    fun init(context: android.content.Context) {
        val p = context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
        // once: the bottom bar without Shorts and Music, Material in AMOLED black without the glass (as on a new install), whatever an older version saved
        if (!p.getBoolean("defaults_v2", false)) {
            p.edit().putBoolean("nav_shorts", false).putBoolean("nav_music", false).putBoolean("defaults_v2", true).apply()
            // (the theme and the glass were read already: they are set through their own objects, so this run shows them too)
            ThemeSettings.chooseMode("amoled"); GlassSettings.updateEnabled(false)
        }
        splitPct = p.getInt("split_pct", 35)
        showShorts = p.getBoolean("nav_shorts", false); showMusic = p.getBoolean("nav_music", false)
    }
    fun updateShowMusic(context: android.content.Context, on: Boolean) { showMusic = on; context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit().putBoolean("nav_music", on).apply() }
    fun updateShowShorts(context: android.content.Context, on: Boolean) { showShorts = on; context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit().putBoolean("nav_shorts", on).apply() }
}

/** The tabs of the bottom bar. */
fun navTabs(): List<Tab> = Tab.entries.filter { (it != Tab.Shorts || NavSettings.showShorts) && (it != Tab.Music || NavSettings.showMusic) }

enum class Tab(val defaultLabel: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    Home("Home", Icons.Outlined.Home, Icons.Rounded.Home),
    Music("Music", Icons.Outlined.MusicNote, Icons.Rounded.MusicNote),
    Shorts("Shorts", Icons.Outlined.PlayCircle, Icons.Rounded.PlayCircle),
    Downloads("Downloads", Icons.Outlined.Download, Icons.Rounded.Download),
    Library("Library", Icons.Outlined.VideoLibrary, Icons.Rounded.VideoLibrary);

    val label: String
        get() = when (this) {
            Home -> I18n.t("tab_home", defaultLabel)
            Music -> I18n.t("tab_music", defaultLabel)
            Shorts -> I18n.t("tab_shorts", defaultLabel)
            Library -> I18n.t("tab_library", defaultLabel)
            Downloads -> if (com.umutk.pulse.tr("a","b") == "b") "İndirilenler" else defaultLabel
        }
}


private val NavHeight = 64.dp
private val NavWidth = 368.dp
private val NavLift = 10.dp
private val MiniWidth = 368.dp
private val MiniGap = 8.dp

@Composable
fun YtxTubeApp() {
    val c = MaterialTheme.colorScheme
    val player = rememberPlayerState()
    val scope = rememberCoroutineScope()
    val search = remember { SearchState(scope) }
    val lib = remember { LibraryData(scope) }
    var signingIn by remember { mutableStateOf(false) }
    var openSettings by remember { mutableStateOf(false) }
    var openPlaylist by remember { mutableStateOf<PlaylistRef?>(null) }
    var openChannel by remember { mutableStateOf<String?>(null) }
    var shortsEntry by remember { mutableStateOf<VideoItem?>(null) }
    var openAllSubscriptions by remember { mutableStateOf(false) }
    var openHistory by remember { mutableStateOf(false) }
    var openLocalSubs by remember { mutableStateOf(false) }
    var openSearch by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(Tab.Home) }
    LaunchedEffect(YtxEntry.backHome) {
        if (YtxEntry.backHome > 0 && !player.expanded) { tab = Tab.Home; openPlaylist = null; openChannel = null; openSearch = false; openSettings = false; openAllSubscriptions = false; openLocalSubs = false }
        // back from the recent apps after a while: a home page left with only a few videos (or an error) loads again by itself
        if (YtxEntry.backHome > 0 && (lib.home.videos.size < 6 || lib.home.error != null) && !lib.home.loading) lib.home.refresh()
    }
    var isShortsCommentsOpen by remember { mutableStateOf(false) }


    LaunchedEffect(tab) { if (tab == Tab.Shorts && player.isPlaying) player.togglePlay() }
    LaunchedEffect(openSearch) { if (openSearch) search.reset() }

    var channelState by remember { mutableStateOf<ChannelState?>(null) }
    val playlistFeed = remember(openPlaylist?.id) { openPlaylist?.let { lib.playlistFeed(it.id) } }
    val updateState = remember { UpdateState(scope) }
    // Google sign-in (YouTube account) is in the full build only: the Google Play build has no sign-in
    val requestSignIn: () -> Unit = {
        if (com.umutk.pulse.BuildConfig.YT_SIGNIN) signingIn = true
        else android.widget.Toast.makeText(YTXTubeApplication.appContext, "Sign-in is not in this build", android.widget.Toast.LENGTH_SHORT).show()
    }
    val appFlipRotation = remember { androidx.compose.animation.core.Animatable(0f) }
    val appContext = LocalContext.current
    val hostActivity = appContext as? YtxActivity
    LaunchedEffect(player.isPlaying, player.isMusicMode) {
        hostActivity?.refreshKeyboardVideoState()
    }

    LaunchedEffect(updateState.message) {
        updateState.message?.let { message ->
            android.widget.Toast.makeText(appContext, message, android.widget.Toast.LENGTH_SHORT).show()
            updateState.message = null
        }
    }

    val scrollToTop = remember { mutableStateMapOf<Tab, Int>() }
    val reduced = rememberReducedMotion()
    val morph = remember { PlayerMorph(scope) { expanded -> player.expanded = expanded } }
    var miniOffsetX by remember { mutableFloatStateOf(0f) }
    var miniOffsetY by remember { mutableFloatStateOf(0f) }
    // while the small window is dragged or flies, the morph geometry is not rebuilt (it was rebuilt at every frame of the drag, and the whole player tree with it: the lag)
    var miniMoving by remember { mutableStateOf(false) }
    var geoX by remember { mutableFloatStateOf(0f) }
    var geoY by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(miniMoving) { if (!miniMoving) { geoX = miniOffsetX; geoY = miniOffsetY } }
    var flingJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    LaunchedEffect(player.current?.id) {
        miniOffsetX = 0f
        miniOffsetY = 0f
    }


    val pageBackdrop = rememberLayerBackdrop()
    val playerBackdrop = rememberLayerBackdrop()
    val glassBackdrop = rememberCombinedBackdrop(pageBackdrop, playerBackdrop)



    val rootView = LocalView.current
    // the screen stays on while a video plays (the window flag, not only the view's: it survives full screen and rotation)
    val awakeAct = rootView.context as? android.app.Activity
    DisposableEffect(player.isPlaying) {
        rootView.keepScreenOn = player.isPlaying
        if (player.isPlaying) awakeAct?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            rootView.keepScreenOn = false
            awakeAct?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }




    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    LaunchedEffect(player.expanded) {
        if (player.expanded) {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
        }
    }


    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> player.setBackground(true)
                androidx.lifecycle.Lifecycle.Event.ON_START -> player.setBackground(false)
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val stackBottom = navBottom.coerceAtLeast(8.dp) +
        if (WindowInsets.tappableElement.asPaddingValues().calculateBottomPadding() > 0.dp) 10.dp else 0.dp

    val navTop = stackBottom + NavLift + NavHeight
    var optionsFor by remember { mutableStateOf<VideoItem?>(null) }
    var downloadNotice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(downloadNotice) {
        if (downloadNotice != null) {
            kotlinx.coroutines.delay(4000)
            downloadNotice = null
        }
    }
    val hasMini = player.current != null

    val contentPadding = PaddingValues(
        bottom = navTop + (if (hasMini) MiniHeight + MiniGap else 0.dp) + 16.dp,
    )


    val activity = LocalContext.current as Activity
    val mainActivity = activity as? YtxActivity
    val orientation = rememberOrientationController(activity)
    val playerOpen = player.current != null && player.expanded
    // Home's muted preview: never while the player is open or playing, nor on another tab
    androidx.compose.runtime.SideEffect { HomePreview.blocked = playerOpen || player.isPlaying || tab != Tab.Home || openSettings }

    orientation.Bind(playerOpen && !AudioOnly.enabled && !player.isMusicMode)
    val pip = remember(activity) { PipController(activity as ComponentActivity) }

    SideEffect {
        mainActivity?.playerHolder = player
        mainActivity?.pipController = pip
        mainActivity?.refreshKeyboardVideoState()
    }

    val isVideoPlaying = player.isPlaying && !player.isMusicMode
    val isShortsPlaying = (tab == Tab.Shorts || shortsEntry != null) && mainActivity?.shortsPlayerHolder?.isPlaying == true

    val videoShowing = (player.isPlaying && !player.isMusicMode) || tab == Tab.Shorts || shortsEntry != null
    LaunchedEffect(videoShowing, PlayerExtras.calmRefresh) { mainActivity?.videoPlaying(videoShowing) }
    LaunchedEffect(Unit) { NewVideoNotify.sync(appContext) }

    val hdrOpen = tab == Tab.Shorts || shortsEntry != null || (playerOpen && !player.isMusicMode && player.details?.quality?.contains("HDR") == true)
    LaunchedEffect(hdrOpen) { mainActivity?.setHdrOutput(hdrOpen) }

    LaunchedEffect(isVideoPlaying, isShortsPlaying, player.videoAspect, YtxPipGate.rev) {
        if (YtxPipGate.held()) pip.updateAutoPip(false)
        else if (isShortsPlaying) {
            pip.updateAutoPip(true, 9f / 16f)
        } else if (isVideoPlaying) {
            pip.updateAutoPip(true, player.videoAspect.takeIf { it > 0 } ?: (16f / 9f))
        } else {
            pip.updateAutoPip(false)
        }
    }

    fun handleIntent(inIntent: Intent?) {
        val target = parseIncomingIntent(inIntent) ?: return
        val from = linkStart(inIntent?.dataString ?: inIntent?.getStringExtra(Intent.EXTRA_TEXT).orEmpty())
        // the video that is already on: only its place changes
        if (!target.isShort && player.current?.id == target.videoId && !player.isMusicMode) { player.sheet = null; player.expanded = true; player.seekTo(from); return }
        if (target.isShort) {
            shortsEntry = VideoItem(
                id = target.videoId,
                title = "",
                channel = "",
                channelUrl = null,
                thumbnail = "https://i.ytimg.com/vi/${target.videoId}/hqdefault.jpg",
                avatar = null,
                durationSec = 0L,
                views = 0L,
                uploaded = null,
            )
        } else {
            // tapped in a short's comments: the short goes quiet and away
            mainActivity?.shortsPlayerHolder?.pause(); shortsEntry = null; player.sheet = null
            player.open(
                VideoItem(
                    id = target.videoId,
                    title = "",
                    channel = "",
                    channelUrl = null,
                    thumbnail = "https://i.ytimg.com/vi/${target.videoId}/hqdefault.jpg",
                    avatar = null,
                    durationSec = 0L,
                    views = 0L,
                    uploaded = null,
                )
            )
            player.expanded = true
            if (from > 0) player.seekTo(from)
        }
    }

    DisposableEffect(mainActivity) {
        mainActivity?.intentHandler = { handleIntent(it) }
        handleIntent(mainActivity?.intent)
        onDispose { mainActivity?.intentHandler = null }
    }

    pip.Bind(onClosed = { player.controller?.pause() })
    // the buttons of the picture-in-picture window: the headphones go on in the background (audio only, the window closes), then play / pause and next
    SideEffect {
        pip.playing = player.isPlaying
        pip.onAction = { op ->
            when (op) {
                "toggle" -> player.togglePlay()
                "next" -> if (player.isMusicMode) player.skipNext() else player.skipNextVideo()
                // the headphones: the sound goes on in the background for now; back in the app the video shows and plays again (audio-only is not left on for good)
                "audio" -> { player.audioOnlyBeforePip = AudioOnly.enabled; player.audioFromPip = true; player.setAudioOnly(true); val wasPlaying = player.controller?.isPlaying == true; (activity as? ComponentActivity)?.moveTaskToBack(true)
                    // leaving the picture-in-picture window stops the player on the way out: the sound goes on in the background
                    if (wasPlaying) android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ runCatching { player.controller?.play() } }, 450) }
            }
        }
    }
    LaunchedEffect(player.isPlaying, pip.active) { if (pip.active) pip.refresh() }
    val isTabletOrTv = TvMode.isTv || LocalConfiguration.current.smallestScreenWidthDp >= 600

    val fullscreenBeforePip = remember { mutableStateOf(false) }
    // which way up the phone is counts in the very same frame: told a moment later, the upright page was drawn squeezed into the sideways screen (and the other way round) for an instant
    val sideways = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE && !isTabletOrTv && !(android.os.Build.VERSION.SDK_INT >= 24 && activity.isInMultiWindowMode)
    val wasSideways = remember { booleanArrayOf(sideways) }
    val showFullscreen = if (pip.active) fullscreenBeforePip.value
        else playerOpen && !player.isMusicMode && (player.portraitFullscreen || sideways || player.fullscreen && !(wasSideways[0] && !sideways && !isTabletOrTv))
    SideEffect { if (!pip.active) fullscreenBeforePip.value = showFullscreen }
    LaunchedEffect(showFullscreen) { player.fullscreen = showFullscreen }
    SystemBarsHidden(showFullscreen || player.cinemaMode)

    fun exitFullscreen() {
        player.portraitFullscreen = false
        player.fullscreen = false
        player.expanded = true
        orientation.exitFullscreen()
    }

    fun toggleFullscreen() {
        when {
            showFullscreen -> exitFullscreen()
            // A vertical video fills the portrait screen instead of being letterboxed in landscape.
            player.portraitVideo -> player.portraitFullscreen = true
            isTabletOrTv -> player.fullscreen = true
            else -> {
                orientation.enterFullscreen()
                player.fullscreen = true
            }
        }
    }

    // a phone turned sideways with a video open goes full screen by itself (the page's player squeezed into a landscape screen showed odd bits at the top),
    // and turned upright again it leaves it, like YouTube; tablets, TVs and the picture-in-picture window keep their own layout
    val landscapeNow = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    LaunchedEffect(landscapeNow) {
        wasSideways[0] = sideways
        if (isTabletOrTv || pip.active || activity.isInPictureInPictureMode) return@LaunchedEffect
        if (landscapeNow) {
            if (playerOpen && !player.isMusicMode && !player.fullscreen) player.fullscreen = true
        } else if (player.fullscreen && !player.portraitFullscreen) {
            player.fullscreen = false
            player.expanded = true
        }
    }

    BackHandler(enabled = showFullscreen) { exitFullscreen() }
    // the expanded player follows the back gesture down towards the mini player (predictive back) and settles there when it is let go
    androidx.activity.compose.PredictiveBackHandler(enabled = !showFullscreen && player.expanded) { events ->
        try {
            events.collect { e -> morph.progress.snapTo(1f - .35f * e.progress) }
            player.expanded = false
        } catch (c: kotlin.coroutines.cancellation.CancellationException) {
            scope.launch { morph.progress.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.9f, stiffness = 420f)) }
            throw c
        }
    }
    BackHandler(enabled = !player.expanded && openSettings) { openSettings = false }
    BackHandler(enabled = !player.expanded && openAllSubscriptions && openChannel == null) { openAllSubscriptions = false }
    BackHandler(enabled = !player.expanded && openHistory && openChannel == null) { openHistory = false }
    BackHandler(enabled = !player.expanded && openLocalSubs && openChannel == null) { openLocalSubs = false }
    BackHandler(enabled = !player.expanded && tab != Tab.Home && openPlaylist == null && openChannel == null && !openAllSubscriptions && !openLocalSubs) {
        if (tab == Tab.Shorts && isShortsPlaying && pip.supported) {
            val entered = pip.enter(9f / 16f)
            if (!entered) tab = Tab.Home
        } else {
            tab = Tab.Home
        }
    }
    BackHandler(enabled = !player.expanded && openSearch) { openSearch = false }
    BackHandler(enabled = signingIn) { signingIn = false }
    BackHandler(enabled = !player.expanded && openChannel != null) { openChannel = null }
    // (after the channel's: a playlist opened from a channel closes first and leaves the channel)
    BackHandler(enabled = !player.expanded && openPlaylist != null) { openPlaylist = null }

    BackHandler(enabled = showFullscreen) { exitFullscreen() }
    BackHandler(enabled = shortsEntry != null) {
        mainActivity?.shortsPlayerHolder?.pause()
        shortsEntry = null
    }
    BackHandler(enabled = updateState.visible) { updateState.dismiss() }

    val canHandleRootBack = !player.expanded && !openSettings && !openAllSubscriptions && !openHistory && !openLocalSubs &&
        tab == Tab.Home && openPlaylist == null && openChannel == null &&
        !openSearch && !signingIn && !showFullscreen && shortsEntry == null && !updateState.visible
    BackHandler(enabled = canHandleRootBack) {
        if (isVideoPlaying && pip.supported) {
            val entered = pip.enter(player.videoAspect.takeIf { it > 0 } ?: (16f / 9f))
            if (!entered) {
                pip.updateAutoPip(false)
                activity.moveTaskToBack(true)
            }
        } else {
            mainActivity?.shortsPlayerHolder?.pause()
            pip.updateAutoPip(false)
            activity.moveTaskToBack(true)
        }
    }

    val density = LocalDensity.current



    LaunchedEffect(player.expanded, player.current?.id) {
        if (player.current == null) morph.progress.snapTo(0f) else morph.animateTo(player.expanded, reduced)
    }
    val showPlayer by remember {

        derivedStateOf { player.current != null && (player.expanded || morph.dragging || morph.progress.isRunning || morph.progress.value > 0f) }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(c.surface)) {

        val stageAspect = player.stageAspect
        val stageTopPx = with(density) {
            WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx()
        }
        val isLiquidMini = player.isMusicMode || MiniPlayerSettings.useLiquidMiniPlayer
        val geometry = remember(constraints.maxWidth, constraints.maxHeight, stackBottom, density, stageAspect, stageTopPx, geoX, geoY, isLiquidMini) {
            with(density) {
                val w = constraints.maxWidth.toFloat()
                val h = constraints.maxHeight.toFloat()
                val miniBottom = h - (navTop + MiniGap).toPx()
                val side = StageSideGap.toPx()
                val stageTop = stageTopPx
                val stage = Rect(side, stageTop, w - side, stageTop + (w - 2 * side) / stageAspect)

                if (isLiquidMini) {
                    val miniW = minOf(w - 32.dp.toPx(), MiniWidth.toPx())
                    val miniLeft = (w - miniW) / 2f
                    val miniCard = Rect(miniLeft, miniBottom - MiniHeight.toPx(), miniLeft + miniW, miniBottom)
                    val thumb = Rect(
                        Offset(miniCard.left + MiniThumbStart.toPx(), miniCard.top + (MiniHeight - MiniThumbHeight).toPx() / 2f),
                        Size(MiniThumbWidth.toPx(), MiniThumbHeight.toPx()),
                    )
                    MorphGeometry(
                        screen = Size(w, h),
                        miniCard = miniCard,
                        miniThumb = thumb,
                        stage = stage,
                        miniRadius = MiniRadius.toPx(),
                        thumbRadius = MiniThumbRadius.toPx(),
                        stageRadius = StageRadius.toPx(),
                    )
                } else {
                    val cardWidth = 200.dp.toPx().coerceAtMost(w - 32.dp.toPx())
                    val cardHeight = cardWidth * 9f / 16f
                    val cardRight = w - 16.dp.toPx()
                    val baseCard = Rect(cardRight - cardWidth, miniBottom - cardHeight, cardRight, miniBottom)
                    val miniCard = baseCard.translate(geoX, geoY)
                    MorphGeometry(
                        screen = Size(w, h),
                        miniCard = miniCard,
                        miniThumb = miniCard,
                        stage = stage,
                        miniRadius = 12.dp.toPx(),
                        thumbRadius = 12.dp.toPx(),
                        stageRadius = StageRadius.toPx(),
                    )
                }
            }
        }
        SideEffect { morph.geometry = geometry }
        // the picture goes through a SurfaceView only while the player rests fully open (see StageMorph)
        val surfaceSettled by remember { derivedStateOf { morph.progress.value >= 0.999f && !morph.progress.isRunning && !morph.dragging } }
        SideEffect { StageMorph.settled = surfaceSettled }



        val sharedSurface = remember(player) {
            androidx.compose.runtime.movableContentOf { m: Modifier -> VideoSurface(player.controller, m) }
        }
        // the same openers for the whole life of the screen: these locals are static, so a new value would redraw every card of the feed
        val videoMenu = remember { { v: VideoItem -> optionsFor = v } }
        val playlistOpener = remember(player) { { ref: PlaylistRef -> player.expanded = false; openPlaylist = ref } }
        val channelOpener = remember(player, scope) {
            { url: String ->
                player.expanded = false
                if (channelState?.url != url) channelState = ChannelState(url, scope)
                openChannel = url
            }
        }
        CompositionLocalProvider(
            LocalVideoSurface provides if (pip.active) NoVideoSurface else sharedSurface,
            LocalPictureInPicture provides pip,
            LocalVideoMenu provides videoMenu,
            LocalPlaylistOpener provides playlistOpener,
            LocalChannelOpener provides channelOpener,
        ) {
        Box(
            Modifier
                .fillMaxSize()
                .nestedScroll(GlassScrollWatcher)
                .layerBackdrop(pageBackdrop)
                .background(c.surface)
                .graphicsLayer {
                    rotationY = appFlipRotation.value
                    cameraDistance = 16f
                }
        ) {
        AnimatedContent(
            targetState = tab,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = if (TvMode.isTv) 1280.dp else Dp.Unspecified)
                .fillMaxHeight(),
            transitionSpec = {
                if (reduced) fadeIn(snap()) togetherWith fadeOut(snap())
                else (fadeIn(tween(Motion.PageEnterMs, easing = Motion.Emphasized)) +
                    slideInVertically(tween(Motion.PageRiseMs, easing = Motion.Emphasized)) { (it / 35).coerceIn(8, 24) }) togetherWith
                    fadeOut(tween(Motion.PageExitMs))
            },
            label = "tabs",
        ) { t ->
            when (t) {
                Tab.Home -> HomeScreen(
                    lib, contentPadding, onOpen = player::open, onSearch = { openSearch = true },
                    onSignIn = { requestSignIn() }, onAccount = { openSettings = true },
                    scrollToTop = scrollToTop[Tab.Home] ?: 0,
                )
                Tab.Music -> MusicScreen(
                    lib, contentPadding, onOpen = player::openMusic, onSearch = { openSearch = true },
                    onAccount = { openSettings = true },
                    onPlayNext = player::playNextMusic,
                    onAddToQueue = player::addToMusicQueue,
                    onOpenQueue = { items, index -> player.openMusicQueue(items, index) },
                    onFillQueue = { items -> player.openMusicQueue(items, 0, expand = false) },
                    onOpenOnlineQueue = { items, index -> player.openMusicQueue(items, index, useLocalDownloads = false) },
                    onFillOnlineQueue = { items -> player.openMusicQueue(items, 0, expand = false, useLocalDownloads = false) },
                    scrollToTop = scrollToTop[Tab.Music] ?: 0,
                )
                Tab.Shorts -> ShortsScreen(
                    onBack = { tab = Tab.Home },
                    onSignIn = { requestSignIn() },
                    onSearch = { openSearch = true },
                    bottomInset = navTop + 12.dp,
                    active = openChannel == null && !openSearch && !openSettings,
                    onOpenChannel = { url ->
                        player.expanded = false
                        if (channelState?.url != url) channelState = ChannelState(url, scope)
                        openChannel = url
                    },
                    onCommentsOpenChange = { isShortsCommentsOpen = it },
                )
                Tab.Library -> LibraryScreen(
                    lib, contentPadding, onOpen = player::open, onOpenPlaylist = { ref -> if (ref.id == "DL") tab = Tab.Downloads else openPlaylist = ref },
                    onOpenChannel = { url ->
                        player.expanded = false
                        if (channelState?.url != url) channelState = ChannelState(url, scope)
                        openChannel = url
                    },
                    onOpenAllSubscriptions = { openAllSubscriptions = true },
                    onOpenHistory = { openHistory = true },
                    onOpenLocalSubs = { openLocalSubs = true },
                    onSearch = { openSearch = true },
                    onSignIn = { requestSignIn() }, onAccount = { openSettings = true },
                    scrollToTop = scrollToTop[Tab.Library] ?: 0,
                )
                Tab.Downloads -> DownloadsScreen(
                    contentPadding,
                    onOpen = player::open,
                    onOpenMusic = player::openMusic,
                    onBrowse = { tab = Tab.Home },
                    onBrowseMusic = { tab = Tab.Music },
                    onSearch = { openSearch = true },
                    onAccount = { openSettings = true },
                    scrollToTop = scrollToTop[Tab.Downloads] ?: 0,
                )
            }
        }

        AnimatedVisibility(
            visible = openSearch,
            enter = if (reduced) fadeIn(snap()) else slideInHorizontally(tween(340, easing = Motion.Emphasized)) { it } + fadeIn(tween(120)),
            exit = if (reduced) fadeOut(snap()) else slideOutHorizontally(tween(300, easing = Motion.Emphasized)) { it } + fadeOut(tween(220)),
        ) {
            SearchScreen(
                search,
                contentPadding,
                onBack = { openSearch = false },
                onOpen = player::open,
            )
        }


        AnimatedVisibility(
            visible = openAllSubscriptions,
            enter = if (reduced) fadeIn(snap()) else slideInHorizontally(tween(340, easing = Motion.Emphasized)) { it } + fadeIn(tween(120)),
            exit = if (reduced) fadeOut(snap()) else slideOutHorizontally(tween(300, easing = Motion.Emphasized)) { it } + fadeOut(tween(220)),
        ) {
            AllSubscriptionsScreen(
                channels = lib.channels,
                contentPadding = contentPadding,
                onBack = { openAllSubscriptions = false },
                onOpenLocalSubs = { openLocalSubs = true },
            )
        }


        AnimatedVisibility(
            visible = openHistory,
            enter = if (reduced) fadeIn(snap()) else slideInHorizontally(tween(340, easing = Motion.Emphasized)) { it } + fadeIn(tween(120)),
            exit = if (reduced) fadeOut(snap()) else slideOutHorizontally(tween(300, easing = Motion.Emphasized)) { it } + fadeOut(tween(220)),
        ) {
            HistoryScreen(lib, contentPadding, onBack = { openHistory = false }, onOpen = { openHistory = false; player.open(it) })
        }


        AnimatedVisibility(
            visible = openLocalSubs,
            enter = if (reduced) fadeIn(snap()) else slideInHorizontally(tween(340, easing = Motion.Emphasized)) { it } + fadeIn(tween(120)),
            exit = if (reduced) fadeOut(snap()) else slideOutHorizontally(tween(300, easing = Motion.Emphasized)) { it } + fadeOut(tween(220)),
        ) {
            LocalSubsScreen(lib, contentPadding, onBack = { openLocalSubs = false }, onOpen = player::open)
        }


        AnimatedVisibility(
            visible = openChannel != null,
            enter = if (reduced) fadeIn(snap()) else slideInHorizontally(tween(340, easing = Motion.Emphasized)) { it } + fadeIn(tween(120)),
            exit = if (reduced) fadeOut(snap()) else slideOutHorizontally(tween(300, easing = Motion.Emphasized)) { it } + fadeOut(tween(220)),
        ) {
            channelState?.let { ch ->
                ChannelScreen(
                    ch,
                    contentPadding,
                    onBack = { openChannel = null },
                    onOpen = player::open,
                    onOpenShort = { video ->
                        player.expanded = false
                        shortsEntry = video
                    },
                    onMessage = { player.actionMessage = it },
                )
            }
        }


        AnimatedVisibility(
            visible = openPlaylist != null,
            enter = if (reduced) fadeIn(snap()) else slideInHorizontally(tween(340, easing = Motion.Emphasized)) { it } + fadeIn(tween(120)),
            exit = if (reduced) fadeOut(snap()) else slideOutHorizontally(tween(300, easing = Motion.Emphasized)) { it } + fadeOut(tween(220)),
        ) {
            val pl = openPlaylist
            val feed = playlistFeed
            if (pl != null && feed != null) {
                PlaylistScreen(
                    pl, feed, contentPadding,
                    onBack = { openPlaylist = null },
                    onOpen = { video ->
                        if (pl.id == "MDL") player.openMusic(video)
                        else player.open(video)
                    },
                    channelAvatarSeed = lib.channels.associate { it.id to it.avatar },
                    onPlayAll = { list, shuffle -> player.playAll(list, shuffle, music = pl.id == "MDL") },
                )
            }
        }


        AnimatedVisibility(
            visible = openSettings,
            enter = if (reduced) fadeIn(snap()) else slideInHorizontally(tween(340, easing = Motion.Emphasized)) { it } + fadeIn(tween(120)),
            exit = if (reduced) fadeOut(snap()) else slideOutHorizontally(tween(300, easing = Motion.Emphasized)) { it } + fadeOut(tween(220)),
        ) {
            SettingsScreen(
                onBack = { openSettings = false },
                onSignIn = { requestSignIn() },
                onSignedOut = { lib.reset(); lib.home.refresh(); player.refreshAccountState() },
                onAccountSwitched = {
                    scope.launch {
                        appFlipRotation.animateTo(90f, tween(240, easing = androidx.compose.animation.core.FastOutLinearInEasing))
                        lib.reset()
                        lib.home.refresh()
                        player.refreshAccountState()
                        appFlipRotation.snapTo(-90f)
                        appFlipRotation.animateTo(0f, tween(300, easing = androidx.compose.animation.core.LinearOutSlowInEasing))
                    }
                },
                contentPadding = PaddingValues(bottom = navBottom),
                onCheckUpdate = { updateState.check(manual = true) },
            )
        }


        BottomGestureGuard(Modifier.align(Alignment.BottomCenter))

        }

        if (hasMini && !openSettings && tab != Tab.Shorts && shortsEntry == null) {
            val dismiss = remember { androidx.compose.animation.core.Animatable(0f) }
            LaunchedEffect(player.current?.id) { dismiss.snapTo(0f) }
            val dismissDistance = with(density) { 56.dp.toPx() }

            if (player.isMusicMode || MiniPlayerSettings.useLiquidMiniPlayer) {
                LiquidMiniPlayer(
                    player,
                    onExpand = { player.expanded = true },
                    showVideo = !showPlayer && !showFullscreen,
                    backdrop = pageBackdrop,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 16.dp, end = 16.dp, bottom = navTop + MiniGap)
                        .widthIn(max = MiniWidth)
                        .graphicsLayer {
                            translationY = dismiss.value
                            alpha = (if (showPlayer) 0f else 1f) * (1f - (dismiss.value / (dismissDistance * 1.6f)).coerceIn(0f, 1f))
                        }
                        .draggable(
                            state = rememberDraggableState { delta ->
                                if (morph.progress.value <= 0f && (delta > 0f || dismiss.value > 0f)) {
                                    scope.launch { dismiss.snapTo((dismiss.value + delta).coerceAtLeast(0f)) }
                                } else {
                                    morph.dragBy(delta)
                                }
                            },
                            orientation = Orientation.Vertical,
                            onDragStopped = { velocity ->
                                if (dismiss.value > 0f) {
                                    if (dismiss.value > dismissDistance || velocity > 800f) {
                                        scope.launch {
                                            if (!reduced) dismiss.animateTo(dismissDistance * 2.2f, tween(200, easing = Motion.Emphasized))
                                            player.close()
                                        }
                                    } else {
                                        scope.launch { dismiss.snapTo(0f) }
                                    }
                                } else {
                                    morph.settle(velocity, reduced)
                                }
                            },
                        ),
                )
            } else {
                val cardWidthPx = with(density) { 200.dp.toPx() }
                val screenW = constraints.maxWidth.toFloat()
                val screenH = constraints.maxHeight.toFloat()
                MiniPlayer(
                    state = player,
                    onExpand = { player.expanded = true },
                    showVideo = !showPlayer && !showFullscreen,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset { IntOffset(miniOffsetX.roundToInt(), miniOffsetY.roundToInt()) }
                        .padding(start = 16.dp, end = 16.dp, bottom = navTop + MiniGap)
                        .widthIn(max = 200.dp)
                        .pointerInput(Unit) {
                            // the small window moves freely and elastically: it follows the finger (a little past the edges, with resistance), and on release it springs to
                            // the nearest side of the screen and back inside the top and bottom (it was held rigidly between hard limits)
                            val minX = -(screenW - cardWidthPx - 32.dp.toPx()); val maxX = 0f
                            val minY = -(screenH - 240.dp.toPx()); val maxY = 80.dp.toPx()
                            fun rub(v: Float, lo: Float, hi: Float): Float = if (v < lo) lo + (v - lo) * .35f else if (v > hi) hi + (v - hi) * .35f else v
                            // thrown, it goes on with the finger's speed and slows down by friction (momentum), then comes back inside the screen if it went past an edge
                            val vt = androidx.compose.ui.input.pointer.util.VelocityTracker()
                            var sum = androidx.compose.ui.geometry.Offset.Zero
                            detectDragGestures(
                                onDragStart = { flingJob?.cancel(); miniMoving = true; vt.resetTracking(); sum = androidx.compose.ui.geometry.Offset.Zero },
                                onDragEnd = {
                                    val vel = vt.calculateVelocity()
                                    flingJob = scope.launch {
                                        val decay = androidx.compose.animation.core.exponentialDecay<Float>(frictionMultiplier = 1.6f)
                                        val jx = launch {
                                            androidx.compose.animation.core.AnimationState(miniOffsetX, vel.x.coerceIn(-8000f, 8000f)).animateDecay(decay) {
                                                miniOffsetX = value.coerceIn(minX, maxX); if (value < minX || value > maxX) cancelAnimation()
                                            }
                                        }
                                        val jy = launch {
                                            androidx.compose.animation.core.AnimationState(miniOffsetY, vel.y.coerceIn(-8000f, 8000f)).animateDecay(decay) {
                                                miniOffsetY = value.coerceIn(minY, 0f); if (value < minY || value > 0f) cancelAnimation()
                                            }
                                        }
                                        jx.join(); jy.join()
                                        val sx = launch { androidx.compose.animation.core.animate(miniOffsetX, miniOffsetX.coerceIn(minX, maxX), animationSpec = androidx.compose.animation.core.spring(.62f, androidx.compose.animation.core.Spring.StiffnessMediumLow)) { v, _ -> miniOffsetX = v } }
                                        val sy = launch { androidx.compose.animation.core.animate(miniOffsetY, miniOffsetY.coerceIn(minY, 0f), animationSpec = androidx.compose.animation.core.spring(.62f, androidx.compose.animation.core.Spring.StiffnessMediumLow)) { v, _ -> miniOffsetY = v } }
                                        sx.join(); sy.join(); miniMoving = false
                                    }
                                },
                            ) { change, dragAmount ->
                                change.consume()
                                sum += dragAmount
                                vt.addPosition(change.uptimeMillis, sum)
                                // past an edge only part of the finger's move counts, so the window stretches away from it
                                val dx = if ((miniOffsetX <= minX && dragAmount.x < 0) || (miniOffsetX >= maxX && dragAmount.x > 0)) dragAmount.x * .35f else dragAmount.x
                                val dy = if ((miniOffsetY <= minY && dragAmount.y < 0) || (miniOffsetY >= maxY && dragAmount.y > 0)) dragAmount.y * .35f else dragAmount.y
                                miniOffsetX = rub(miniOffsetX + dx, minX - 60.dp.toPx(), maxX + 60.dp.toPx())
                                miniOffsetY = rub(miniOffsetY + dy, minY - 60.dp.toPx(), maxY + 40.dp.toPx())
                            }
                        }
                        .graphicsLayer {
                            translationY = dismiss.value
                            alpha = (if (showPlayer) 0f else 1f) * (1f - (dismiss.value / (dismissDistance * 1.6f)).coerceIn(0f, 1f))
                        },
                )
            }
        }

        val selectTab: (Tab) -> Unit = { selected ->
            when {

                selected == tab && openSearch -> openSearch = false
                selected == tab && openChannel != null -> openChannel = null
                selected == tab && openPlaylist != null -> openPlaylist = null
                selected == tab && openAllSubscriptions -> openAllSubscriptions = false
                selected == tab && openLocalSubs -> openLocalSubs = false
                selected == tab -> scrollToTop[selected] = (scrollToTop[selected] ?: 0) + 1
                else -> {
                    openPlaylist = null
                    openChannel = null
                    openAllSubscriptions = false
                    openLocalSubs = false
                    openSearch = false
                    tab = selected
                }
            }
        }


        val showBottomBar = !openSettings && shortsEntry == null && !pip.active && (tab != Tab.Shorts || !isShortsCommentsOpen)
        AnimatedVisibility(
            visible = showBottomBar,
            enter = slideInVertically(tween(260, easing = Motion.Emphasized)) { it } + fadeIn(tween(160)),
            exit = slideOutVertically(tween(200, easing = Motion.Emphasized)) { it } + fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = stackBottom + NavLift)
                .widthIn(max = NavWidth)
                .fillMaxWidth(),
        ) {
            LiquidBottomBar(
                selectedTabIndex = { navTabs().indexOf(tab).coerceAtLeast(0) },
                onTabSelected = { index -> navTabs().getOrNull(index)?.let(selectTab) },
                tabsCount = navTabs().size,
                backdrop = pageBackdrop,
                isDarkSurface = tab == Tab.Shorts,
                modifier = Modifier.fillMaxWidth(),
            ) {
                navTabs().forEach { t ->
                    LiquidNavTab(t, t == tab, isDarkSurface = tab == Tab.Shorts) { selectTab(t) }
                }
            }
        }



        shortsEntry?.let { entry ->
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                ShortsScreen(
                    onBack = { shortsEntry = null },
                    onSignIn = { requestSignIn() },
                    onSearch = { openSearch = true },
                    bottomInset = 12.dp,
                    startItem = entry,
                    active = openChannel == null && !openSearch,
                    onOpenChannel = { url ->
                        shortsEntry = null
                        player.expanded = false
                        if (channelState?.url != url) channelState = ChannelState(url, scope)
                        openChannel = url
                    },
                )
            }
        }

        // a settings panel over the player: with Liquid Glass on, the video behind it is softly blurred (Android 12 and newer); off (the default) it is not, blurring a playing video every frame is heavy
        val sheetBlur = if (GlassQuality.effectsSupported && (player.sheet == PlayerSheet.Settings || player.sheet == PlayerSheet.Speed || player.sheet == PlayerSheet.Audio)) Modifier.blur(10.dp) else Modifier
        if (showFullscreen) {
            Box(Modifier.fillMaxSize().layerBackdrop(playerBackdrop).then(sheetBlur)) {
                FullscreenPlayer(player, onExit = { exitFullscreen() })
            }
        } else if (showPlayer) {
            Box(Modifier.fillMaxSize().layerBackdrop(playerBackdrop).then(sheetBlur)) {
                PlayerScreen(
                    player, morph,
                    onOpen = player::open,
                    onCollapse = { player.expanded = false },
                    onFullscreen = { toggleFullscreen() },
                    onSignIn = { requestSignIn() },
                )
            }
        }

        if (signingIn) {
            SignInScreen(
                onDone = {
                    signingIn = false
                    lib.reset()
                    lib.home.refresh()
                    lib.loadChannels()
                    player.refreshAccountState()
                },
                onCancel = { signingIn = false },
            )
        }

        when (player.sheet) {
            PlayerSheet.Quality -> QualitySheet(player, glassBackdrop, onDismiss = { player.sheet = null })
            PlayerSheet.Subtitles -> SubtitlesSheet(player, onDismiss = { player.sheet = null })
            PlayerSheet.Settings -> Unit
            PlayerSheet.Comments -> Unit
            PlayerSheet.Queue -> QueueSheet(player, onDismiss = { player.sheet = null })
            PlayerSheet.Speed -> Unit
            PlayerSheet.Audio -> Unit
            null -> Unit
        }

        AnimatedVisibility(
            visible = player.sheet == PlayerSheet.Settings,
            enter = fadeIn(tween(180, easing = Motion.Emphasized)),
            exit = fadeOut(tween(150)),
        ) {
            PlayerSettingsSheet(player, glassBackdrop, onDismiss = { player.sheet = null })
        }

        AnimatedVisibility(
            visible = player.sheet == PlayerSheet.Speed,
            enter = fadeIn(tween(180, easing = Motion.Emphasized)),
            exit = fadeOut(tween(150)),
        ) {
            SpeedSheet(player, glassBackdrop, onDismiss = { player.sheet = null })
        }

        AnimatedVisibility(
            visible = player.sheet == PlayerSheet.Audio,
            enter = fadeIn(tween(180, easing = Motion.Emphasized)),
            exit = fadeOut(tween(150)),
        ) {
            AudioTrackSheet(player, glassBackdrop, onDismiss = { player.sheet = null })
        }



        player.downloadFor?.let { video ->
            DownloadQualitySheet(
                video = video,
                onDownloadStarted = { msg -> downloadNotice = msg },
                // the place when the sheet opened (read without following it, so the whole screen isn't composed again as the video plays)
                positionMs = remember(video.id) { androidx.compose.runtime.snapshots.Snapshot.withoutReadObservation { if (player.current?.id == video.id) player.positionMs else 0L } },
                onDismiss = { player.downloadFor = null },
            )
        }

        AnimatedVisibility(
            visible = downloadNotice != null,
            enter = slideInVertically(tween(280, easing = Motion.Emphasized)) { it } + fadeIn(),
            exit = slideOutVertically(tween(200, easing = Motion.Emphasized)) { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navTop + (if (hasMini) MiniHeight + MiniGap else 0.dp) + 12.dp)
                .padding(horizontal = 20.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = c.surfaceContainerHighest,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.widthIn(max = 420.dp),
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Download,
                        contentDescription = null,
                        tint = c.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        downloadNotice.orEmpty(),
                        color = c.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            tab = Tab.Downloads
                            downloadNotice = null
                            if (showPlayer) player.expanded = false
                        },
                    ) {
                        Text("VIEW", fontWeight = FontWeight.Bold, color = c.primary, fontSize = 13.sp)
                    }
                }
            }
        }
        optionsFor?.let { video -> VideoOptionsSheet(video, player, onDismiss = { optionsFor = null }) }

        if (!showPlayer) {
            SplitAskDialog()
            QueueMessage(player, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = navTop + (if (hasMini) MiniHeight + MiniGap else 0.dp) + 24.dp))
        }


        if (pip.active) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                sharedSurface(Modifier.fillMaxSize().aspectFit(player.videoAspect))
                player.captionText?.let { caption ->
                    CaptionOverlay(
                        text = caption,
                        small = true,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                }
            }
        }

        UpdateOverlay(updateState, pageBackdrop)
        }
    }
}

@Composable
private fun QueueMessage(player: PlayerState, modifier: Modifier) {
    val message = player.actionMessage ?: return
    LaunchedEffect(message) {
        kotlinx.coroutines.delay(2_000)
        player.actionMessage = null
    }
    val c = MaterialTheme.colorScheme
    Box(modifier.clip(RoundedCornerShape(50)).background(c.inverseSurface).padding(horizontal = 18.dp, vertical = 11.dp)) {
        Text(message, color = c.inverseOnSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}






@Composable
private fun NavPill(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val view = LocalView.current
    val reduced = rememberReducedMotion()
    val shape = RoundedCornerShape(32.dp)

    Surface(
        modifier = modifier
            .widthIn(max = NavWidth)
            .height(NavHeight)
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.20f),
                spotColor = Color.Black.copy(alpha = 0.30f),
            ),
        shape = shape,
        color = c.surfaceContainerHigh,
        tonalElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navTabs().forEach { t ->
                val active = t == selected
                val contentColor by animateColorAsState(
                    if (active) c.onSurface else c.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "tabContentColor",
                )
                val pillColor by animateColorAsState(
                    if (active) c.onSurface.copy(alpha = 0.12f) else Color.Transparent,
                    animationSpec = tween(180),
                    label = "tabPillColor",
                )
                val iconScale by animateFloatAsState(
                    if (active) 1.08f else 1.0f,
                    animationSpec = if (reduced) snap() else spring(dampingRatio = 0.65f, stiffness = 450f),
                    label = "iconScale",
                )
                val interaction = remember(t) { MutableInteractionSource() }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(interactionSource = interaction, indication = null) {
                            view.softTick()
                            onSelect(t)
                        },
                    shape = RoundedCornerShape(24.dp),
                    color = pillColor,
                    contentColor = contentColor,
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 2.5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                if (active) t.selectedIcon else t.icon,
                                contentDescription = t.label,
                                tint = contentColor,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    },
                            )
                            Text(
                                t.label,
                                color = contentColor,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.sp,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

internal data class YouTubeLinkTarget(val videoId: String, val isShort: Boolean)

internal fun parseIncomingIntent(intent: Intent?): YouTubeLinkTarget? {
    if (intent == null) return null
    val raw = when (intent.action) {
        Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
        Intent.ACTION_VIEW -> intent.dataString
        else -> intent.dataString ?: intent.getStringExtra(Intent.EXTRA_TEXT)
    } ?: return null
    return parseYouTubeLink(raw)
}

internal fun parseYouTubeLink(text: String): YouTubeLinkTarget? {
    if (text.isBlank()) return null
    val urlRegex = Regex("""(?i)\b(?:https?://|vnd\.youtube:)?(?:(?:www\.|m\.)?youtube\.com/(?:watch\?(?:.*&)?v=|shorts/|live/|embed/|v/)|youtu\.be/)([\w-]{11})""")
    val match = urlRegex.find(text)
    if (match != null) {
        val videoId = match.groupValues[1]
        val isShort = text.contains("/shorts/", ignoreCase = true)
        return YouTubeLinkTarget(videoId, isShort)
    }
    if (text.matches(Regex("""^[\w-]{11}$"""))) {
        return YouTubeLinkTarget(text, false)
    }
    return null
}

/** Counts the returns to YTXTube after a while away; each one takes it back to Home. */
internal object YtxEntry { var backHome by androidx.compose.runtime.mutableIntStateOf(0) }
