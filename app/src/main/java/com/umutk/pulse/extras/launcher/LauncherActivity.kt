package com.umutk.pulse.extras.launcher

import android.os.SystemClock
import androidx.compose.foundation.gestures.awaitEachGesture
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.view.RoundedCorner
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.umutk.pulse.AppLookGuard
import com.umutk.pulse.ExtraToolActivity
import com.umutk.pulse.FilesActivity
import com.umutk.pulse.MainActivity
import com.umutk.pulse.tr
import com.umutk.pulse.Cfg
import com.umutk.pulse.LookHost
import com.umutk.pulse.Opt
import com.umutk.pulse.T
import kotlinx.coroutines.Dispatchers
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.zIndex
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.PIcon

/** Pulse Launcher: a HOME app with its own look and layout. Runs in its own process, so Pulse's Look / Cfg / Opt stay untouched. */
class LauncherActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (com.umutk.pulse.StandaloneSetup.gate(this)) return
        Cfg.load(this); Opt.load(this)
        // Supernova's home (Material / AMOLED) goes on top of this activity at once, in this same home task, before this window draws a frame
        LauncherPrefs.load(this)
        SupernovaHome.open(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // rounded corners are not part of the Compose insets, so the side inset is read from the window insets here
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { v, insets -> sideInsetPx = insetPx(insets); ViewCompat.onApplyWindowInsets(v, insets) }
        @Suppress("DEPRECATION") overridePendingTransition(0, 0)
        setContent {
            PcModeKeeper(this@LauncherActivity)
            PhoneWallKeeper(this@LauncherActivity)
            val installs = rememberInstalls(this@LauncherActivity)
            // the Material and AMOLED looks are Supernova's home: Pulse's window stays black behind it
            // Supernova picked while this screen shows (from the launcher's own settings): it opens now, not only on the next return home
            if (SupernovaHome.on(LauncherPrefs.look)) { androidx.compose.runtime.LaunchedEffect(LauncherPrefs.look) { SupernovaHome.open(this@LauncherActivity) }
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black)); return@setContent }
            val look = LauncherLooks.byId(LauncherPrefs.look)
            val apps by produceState(emptyList<LaunchApp>(), LauncherPrefs.iconPack, LauncherPrefs.look, LauncherPrefs.names, installs) { value = withContext(Dispatchers.IO) { loadApps(this@LauncherActivity) } }
            LaunchedEffect(look.id, LauncherPrefs.sounds) { LauncherSounds.prepare(this@LauncherActivity, look.id) }
            // the readings of This PC and its tiles (processor, memory, temperature, battery) come from the sampler, which the launcher must run itself:
            // the main app's loop does not run while the launcher is in front. A sample is taken only when none was taken lately (no double work)
            // only while the launcher is on the screen (the activity stays alive behind the apps), and every second only while a live graph is open
            LaunchedVisible(Unit) {
                withContext(Dispatchers.IO) {
                    com.umutk.pulse.Shell.detectRoot()
                    while (true) {
                        if (System.currentTimeMillis() - com.umutk.pulse.Sampler.lastSample > 2500L) com.umutk.pulse.Sampler.sample(this@LauncherActivity)
                        delay(com.umutk.pulse.Sampler.wait())
                    }
                }
            }
            BackHandler(enabled = LauncherSession.startOpen) { LauncherSession.startOpen = false }
            val edge = with(LocalDensity.current) { sideInsetPx.toDp() }
            LookHost(lookId = if (look.id == "terminal" || look.id in LINUX_LOOKS) "amoled" else look.id) { th ->
                WindowsCursor(look.id) {
                key(look.id) { CompositionLocalProvider(LocalLauncherEdge provides edge) { LauncherRoot(look, apps) } }
                // the desktop assistant (off until it is turned on) lives over the Windows and Linux desktops, under the pointer
                // what flies and walks there keeps behind the floating computer
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().then(if (look.id in LINUX_LOOKS) androidx.compose.ui.Modifier.behindComputer() else androidx.compose.ui.Modifier)) {
                if (DeskPointer.on(look.id) && !FloatMenu.open) DeskBuddyLayer(look.id)
                // Kali's bird (off until it is turned on): a decoration on the panel, the dock and the icons
                if (look.id in LINUX_LOOKS && !FloatMenu.open) DeskSkyLayer(look.id)
                if (!FloatMenu.open) { TuxPetLayer(look.id); GuardsLayer(look.id) }
                if (look.id == "kali") DeskBirdLayer(look.id)
                if (look.id in LINUX_LOOKS) DeskWeatherPanel(look.id)
                }
                if (look.id in LINUX_LOOKS) DistroLayer(look.id)
                }
                // the looks that boot start like what they imitate (once per launcher process): a Windows desktop with its boot screen and sign-in screen, the Terminal like a Linux
                // machine, Windows Phone with its own start
                val ownBoot = look.id == "terminal" || look.id in LINUX_LOOKS || look.id.startsWith("winphone")
                // the boot and sign-in screens do not show at every start: now and then (about one start in three), unless the setting says every time
                // (Restart and Sign out of the power menu ask for the boot or the sign-in screen at once; the request is read once)
                val force = remember { LauncherSession.forceBoot.also { LauncherSession.forceBoot = 0 } }
                val bootShow = remember { force != 0 || LauncherPrefs.bootEvery || Math.random() < 0.34 }
                if (!LauncherSession.booted && bootShow && (th.id in com.umutk.pulse.loginLooks || ownBoot)) {
                    val win = th.id in com.umutk.pulse.loginLooks
                    // now and then a surprise first on a Windows desktop: the BIOS screen of an old PC, very rarely a fake blue screen (stage -1)
                    val egg = remember { if (force == 1 && win) 1 else if (force == 2) 0 else if (win && LauncherPrefs.bootScreen && LauncherPrefs.bootEggs) BootEggs.roll() else 0 }
                    fun afterBoot() = if ((win || look.id in LINUX_LOOKS) && (LauncherPrefs.loginScreen || com.umutk.pulse.LoginPass.isSet(this@LauncherActivity))) 1 else 2
                    var stage by remember { mutableIntStateOf(if (force == 2 && win) 1 else if (egg != 0) -1 else if (LauncherPrefs.bootScreen) 0 else afterBoot()) }
                    when (stage) {
                        -1 -> if (egg == 2) BsodScreen(th.id) { stage = if (LauncherPrefs.bootScreen) 0 else afterBoot() }
                            else BiosScreen { stage = if (LauncherPrefs.bootScreen) 0 else afterBoot() }
                        0 -> if (win) com.umutk.pulse.Splash(th) { stage = afterBoot() } else if (look.id in LINUX_LOOKS) LinuxBoot(look.id) { stage = afterBoot() } else if (look.id == "terminal") TerminalBoot { stage = 2 } else WinPhoneBoot { stage = 2 }
                        1 -> if (look.id in LINUX_LOOKS) LinuxGreeter(look.id) { stage = 2 } else com.umutk.pulse.LoginScreen(th, rememberLookBackdrop(look.id)) { stage = 2 }
                        else -> LaunchedEffect(Unit) { LauncherSession.booted = true; LauncherSounds.startup(this@LauncherActivity, th.id) }
                    }
                } else LaunchedEffect(Unit) { if (!LauncherSession.booted) LauncherSounds.startup(this@LauncherActivity, th.id); LauncherSession.booted = true }
                // the Linux looks lock to their greeter (Ctrl+Alt+L, the panel's Lock Screen)
                if (look.id in LINUX_LOOKS && LauncherSession.lockOpen) LinuxGreeter(look.id, lock = true) { LauncherSession.lockOpen = false }
                if (look.id in LINUX_LOOKS && LinuxLogout.open) LinuxLogoutDialog(look.id)
                if (look.id in LINUX_LOOKS && LauncherSession.powerScreen.isNotEmpty()) LinuxPowerScreen(look.id, LauncherSession.powerScreen)
                if (th.id in com.umutk.pulse.loginLooks) {
                    if (LauncherSession.clipOpen) WinClipPanel()
                    WinOsd()
                    if (LauncherSession.keysOpen) WinKeysGuide()
                    if (LauncherSession.errorText.isNotEmpty()) WinErrorDialog(th.id, LauncherSession.errorText)
                    if (LauncherSession.lockOpen) WinLockHost(th)
                    if (LauncherSession.powerScreen.isNotEmpty()) WinPowerScreen(th.id, LauncherSession.powerScreen)
                }
            }
        }
    }

    private var sideInsetPx by mutableIntStateOf(0)

    /** Largest side intrusion in px: a rounded screen corner (API 31+, the minimum here) or a side display cutout. */
    private fun insetPx(insets: WindowInsetsCompat): Int {
        val cut = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
        val platform = insets.toWindowInsets()
        val corner = listOf(RoundedCorner.POSITION_TOP_LEFT, RoundedCorner.POSITION_TOP_RIGHT,
            RoundedCorner.POSITION_BOTTOM_LEFT, RoundedCorner.POSITION_BOTTOM_RIGHT).maxOf { if (android.os.Build.VERSION.SDK_INT >= 31) platform?.getRoundedCorner(it)?.radius ?: 0 else 0 }
        return maxOf(cut.left, cut.right, corner)
    }

    // a home press while the launcher is already open: close the apps list and go back to the first page
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (SupernovaHome.open(this)) return
        // the Windows key taken by the accessibility service (before the phone's own launcher could answer it): -1 the key alone (Start), else a letter with it
        // PC mode: the screen went off, the desktop comes back locked
        if (intent.getBooleanExtra("pclock", false)) { intent.removeExtra("pclock"); PcMode.load(this); PcMode.onIntent(LauncherPrefs.look); return }
        // the phone's recent apps screen came up (PcMode.onWindow): the look's Task View takes its place
        if (intent.getBooleanExtra("taskview", false)) { intent.removeExtra("taskview"); LauncherSession.startOpen = false; LauncherSession.taskViewOpen = true; return }
        if (intent.hasExtra("winkey")) { winKey(intent.getIntExtra("winkey", -1)); intent.removeExtra("winkey"); return }
        // the Windows key of a keyboard makes the phone send the home intent: when Pulse is the home app, that is the Start menu (not "go home"), as on a PC
        val modern = LauncherPrefs.look == "win11" || LauncherPrefs.look == "win10" || LauncherPrefs.look == "win10black"
        val now = SystemClock.uptimeMillis()
        if (modern && now - lastMetaAt < 1200) {
            if (now - lastStartToggleAt > 1200) { lastStartToggleAt = now; LauncherSession.startOpen = !LauncherSession.startOpen }
            return
        }
        LauncherSession.startOpen = false; LauncherSession.homeTick++
    }
    private var lastMetaAt = 0L
    private var lastStartToggleAt = 0L

    /** Reads the saved settings again on every start / resume: the Pulse process may have changed them meanwhile. */
    private fun enter() {
        LauncherPrefs.load(this)
        AppLookGuard.enter({ LauncherPrefs.apply() }, { })
        requestedOrientation = if (LauncherPrefs.lockPortrait && !SupernovaHome.on(LauncherPrefs.look)) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        WindowInsetsControllerCompat(window, window.decorView).apply {
            // shortcut: BEHAVIOR_SHOW_TRANSIENT_BY_SWIPE (2) written out, the constant is missing from this compile SDK's stubs
            systemBarsBehavior = 2
            if (LauncherPrefs.fullScreen) hide(WindowInsetsCompat.Type.statusBars()) else show(WindowInsetsCompat.Type.statusBars())
        }
        PcMode.apply(this, LauncherPrefs.look)
    }
    // Windows keyboard shortcuts (a physical keyboard, or Pulse's keyboard with its Win key): Win+X the menu, Win+R Run, Win+E Explorer, Win+I Settings, Win+S or Win+Q search, Win+D
    // the desktop; the Windows key alone opens and closes the Start menu. Windows 10 and 11 only (the older looks keep to what they were).
    private var metaUsed = false

    // the pointer of the Windows and Linux desktops: a touch moves the cursor too, and with the touchpad setting the screen works as a touchpad
    override fun dispatchGenericMotionEvent(ev: android.view.MotionEvent): Boolean {
        if (ev.actionMasked == android.view.MotionEvent.ACTION_HOVER_MOVE) SatSys.note(ev.x, ev.y)
        return super.dispatchGenericMotionEvent(ev)
    }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        SatSys.note(ev.x, ev.y)
        val lk = LauncherPrefs.look
        if (!DeskPointer.on(lk)) return super.dispatchTouchEvent(ev)
        if (DeskPointer.pad()) {
            val dv = window.decorView
            return DeskPointer.pad(ev, dv.width, dv.height, { super.dispatchTouchEvent(it) }, { super.dispatchGenericMotionEvent(it) })
        }
        DeskPointer.track(ev)
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(e: android.view.KeyEvent): Boolean {
        if (LauncherPrefs.look in LINUX_LOOKS && linuxKey(e)) return true
        val modern = LauncherPrefs.look == "win11" || LauncherPrefs.look == "win10" || LauncherPrefs.look == "win10black"
        if (modern) {
            val metaKey = e.keyCode == android.view.KeyEvent.KEYCODE_META_LEFT || e.keyCode == android.view.KeyEvent.KEYCODE_META_RIGHT
            // Alt let go while the Alt+Tab switcher is open: the picked window comes up
            if (e.action == android.view.KeyEvent.ACTION_UP && (e.keyCode == android.view.KeyEvent.KEYCODE_ALT_LEFT || e.keyCode == android.view.KeyEvent.KEYCODE_ALT_RIGHT) && LauncherSession.altTabIdx >= 0) DesktopWindows.altTabCommit()
            // the shortcuts that are not on the Windows key: Alt+F4 closes the front window, Alt+Tab goes to the next one, Ctrl+Esc is Start, Esc closes an open menu
            if (e.action == android.view.KeyEvent.ACTION_DOWN && !metaKey) {
                val front = DesktopWindows.list.filter { !it.min }.maxByOrNull { it.z }
                val menuOpen = LauncherSession.startOpen || LauncherSession.winXOpen || LauncherSession.runOpen || LauncherSession.w11SearchOpen || LauncherSession.quickOpen || LauncherSession.taskViewOpen || LauncherSession.altTabIdx >= 0 || LauncherSession.clipOpen || LauncherSession.keysOpen
                when {
                    e.keyCode == android.view.KeyEvent.KEYCODE_F4 && e.isAltPressed && front != null -> { DesktopWindows.close(front); return true }
                    e.keyCode == android.view.KeyEvent.KEYCODE_TAB && e.isAltPressed && LauncherPrefs.blockAltTab -> { if (e.repeatCount == 0) DesktopWindows.altTabStep(); return true }
                    e.keyCode == android.view.KeyEvent.KEYCODE_ESCAPE && e.isCtrlPressed && e.repeatCount == 0 -> { LauncherSession.startOpen = !LauncherSession.startOpen; return true }
                    e.keyCode == android.view.KeyEvent.KEYCODE_ESCAPE && menuOpen -> {
                        LauncherSession.startOpen = false; Plasma.runner = false; LauncherSession.winXOpen = false; LauncherSession.runOpen = false; LauncherSession.w11SearchOpen = false; LauncherSession.quickOpen = false; LauncherSession.taskViewOpen = false; LauncherSession.clipOpen = false; LauncherSession.keysOpen = false; return true
                    }
                }
            }
            if (e.action == android.view.KeyEvent.ACTION_DOWN && !metaKey && e.isMetaPressed && e.isCtrlPressed && (e.keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT || e.keyCode == android.view.KeyEvent.KEYCODE_DPAD_RIGHT)) {
                LauncherSession.pageMove = if (e.keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1; metaUsed = true; return true
            }
            if (e.action == android.view.KeyEvent.ACTION_DOWN && !metaKey && e.isMetaPressed) {
                val look = LauncherPrefs.look
                val front = DesktopWindows.list.filter { !it.min }.maxByOrNull { it.z }
                val did = winCombo(e.keyCode, look, front, e.isShiftPressed)
                if (did) { metaUsed = true; return true }
            }
            if (metaKey) {
                lastMetaAt = SystemClock.uptimeMillis()
                if (e.action == android.view.KeyEvent.ACTION_DOWN && e.repeatCount == 0) metaUsed = false
                // the Windows key let go with nothing pressed with it: the Start menu
                if (e.action == android.view.KeyEvent.ACTION_UP) { if (!metaUsed) { lastStartToggleAt = SystemClock.uptimeMillis(); LauncherSession.startOpen = !LauncherSession.startOpen }; metaUsed = false; return true }
                return true
            }
        }
        // the volume and brightness keys of a keyboard: a small display of the level shows, as in Windows
        if (e.action == android.view.KeyEvent.ACTION_UP && modern) {
            val am = getSystemService(AUDIO_SERVICE) as android.media.AudioManager
            when (e.keyCode) {
                android.view.KeyEvent.KEYCODE_VOLUME_UP, android.view.KeyEvent.KEYCODE_VOLUME_DOWN, android.view.KeyEvent.KEYCODE_VOLUME_MUTE -> {
                    val max = am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                    LauncherSession.osdText = tr("Volume", "Ses"); LauncherSession.osdLevel = am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC).toFloat() / max; LauncherSession.osdAt = SystemClock.uptimeMillis()
                }
                android.view.KeyEvent.KEYCODE_BRIGHTNESS_UP, android.view.KeyEvent.KEYCODE_BRIGHTNESS_DOWN -> {
                    LauncherSession.osdText = tr("Brightness", "Parlaklık")
                    LauncherSession.osdLevel = runCatching { android.provider.Settings.System.getInt(contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS) / 255f }.getOrDefault(.5f); LauncherSession.osdAt = SystemClock.uptimeMillis()
                }
            }
        }
        return super.dispatchKeyEvent(e)
    }
    /**
     * The Linux desktops' keys (Xfce's defaults, the same on every distribution here): the Super key or Alt+F1 the menu, Ctrl+Alt+arrows or Ctrl+F1..F8 the
     * workspaces (with Shift the front window goes along), Ctrl+Alt+T a terminal, Ctrl+Alt+D the desktop, Ctrl+Alt+L lock, Alt+F4 close, Alt+F9 minimise,
     * Alt+F10 maximise, Alt+Tab the next window, Esc closes the menu.
     */
    private fun linuxKey(e: android.view.KeyEvent): Boolean {
        val look = LauncherPrefs.look
        val metaKey = e.keyCode == android.view.KeyEvent.KEYCODE_META_LEFT || e.keyCode == android.view.KeyEvent.KEYCODE_META_RIGHT
        if (metaKey) {
            if (e.action == android.view.KeyEvent.ACTION_DOWN && e.repeatCount == 0) metaUsed = false
            if (e.action == android.view.KeyEvent.ACTION_UP) { if (!metaUsed) LauncherSession.startOpen = !LauncherSession.startOpen; metaUsed = false }
            return true
        }
        if (e.action == android.view.KeyEvent.ACTION_UP && (e.keyCode == android.view.KeyEvent.KEYCODE_ALT_LEFT || e.keyCode == android.view.KeyEvent.KEYCODE_ALT_RIGHT) && LauncherSession.altTabIdx >= 0) { DesktopWindows.altTabCommit(); return false }
        if (e.action != android.view.KeyEvent.ACTION_DOWN) return false
        if (e.isMetaPressed) metaUsed = true
        val front = LinuxDesk.front(look)
        val code = e.keyCode
        val ctrlAlt = e.isCtrlPressed && e.isAltPressed
        val fkeys = listOf(android.view.KeyEvent.KEYCODE_F1, android.view.KeyEvent.KEYCODE_F2, android.view.KeyEvent.KEYCODE_F3, android.view.KeyEvent.KEYCODE_F4, android.view.KeyEvent.KEYCODE_F5, android.view.KeyEvent.KEYCODE_F6, android.view.KeyEvent.KEYCODE_F7, android.view.KeyEvent.KEYCODE_F8)
        when {
            ctrlAlt && (code == android.view.KeyEvent.KEYCODE_DPAD_LEFT || code == android.view.KeyEvent.KEYCODE_DPAD_RIGHT) -> {
                val to = LinuxDesk.ws + if (code == android.view.KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1
                if (e.isShiftPressed && front != null) LinuxDesk.moveTo(front, ((to % LinuxDesk.count()) + LinuxDesk.count()) % LinuxDesk.count())
                LinuxDesk.go(to); return true
            }
            e.isCtrlPressed && !e.isAltPressed && code in fkeys && fkeys.indexOf(code) < LinuxDesk.count() -> { LinuxDesk.go(fkeys.indexOf(code)); return true }
            // Kali's own xfce4-keyboard-shortcuts.xml
            !Plasma.on(look) && ctrlAlt && code in android.view.KeyEvent.KEYCODE_1..android.view.KeyEvent.KEYCODE_8 && code - android.view.KeyEvent.KEYCODE_1 < LinuxDesk.count() -> { LinuxDesk.go(code - android.view.KeyEvent.KEYCODE_1); return true }
            !Plasma.on(look) && ctrlAlt && front != null && (code == android.view.KeyEvent.KEYCODE_MOVE_HOME || code == android.view.KeyEvent.KEYCODE_MOVE_END) -> { val n = LinuxDesk.count(); val to = (LinuxDesk.ws + (if (code == android.view.KeyEvent.KEYCODE_MOVE_HOME) -1 else 1) + n) % n; LinuxDesk.moveTo(front, to); LinuxDesk.go(to); return true }
            !Plasma.on(look) && ctrlAlt && code == android.view.KeyEvent.KEYCODE_F -> { openDesktopItem(this, "pulse:x:page:filestabs", look); return true }
            !Plasma.on(look) && ctrlAlt && code == android.view.KeyEvent.KEYCODE_FORWARD_DEL -> { LinuxLogout.pick = ""; LinuxLogout.open = true; return true }
            !Plasma.on(look) && e.isCtrlPressed && e.isShiftPressed && code == android.view.KeyEvent.KEYCODE_ESCAPE -> { openDesktopItem(this, "pulse:x:linux:sysmon", look); return true }
            !Plasma.on(look) && e.isAltPressed && !e.isCtrlPressed && code == android.view.KeyEvent.KEYCODE_INSERT -> { LinuxDesk.setCount(this, LinuxDesk.count() + 1); return true }
            !Plasma.on(look) && e.isAltPressed && !e.isCtrlPressed && code == android.view.KeyEvent.KEYCODE_FORWARD_DEL -> { LinuxDesk.setCount(this, LinuxDesk.count() - 1); return true }
            lxXfce(look) && e.isMetaPressed && !e.isCtrlPressed && code == android.view.KeyEvent.KEYCODE_T -> { openDesktopItem(this, "pulse:x:page:terminal", look); return true }
            lxXfce(look) && e.isMetaPressed && !e.isCtrlPressed && (code == android.view.KeyEvent.KEYCODE_E || code == android.view.KeyEvent.KEYCODE_F) -> { openDesktopItem(this, "pulse:x:page:filestabs", look); return true }
            lxXfce(look) && e.isMetaPressed && !e.isCtrlPressed && code == android.view.KeyEvent.KEYCODE_W -> { openWebWindow(this, null, look); return true }
            lxXfce(look) && e.isMetaPressed && !e.isCtrlPressed && code == android.view.KeyEvent.KEYCODE_L -> { LauncherSession.lockOpen = true; return true }
            lxXfce(look) && e.isMetaPressed && !e.isCtrlPressed && code == android.view.KeyEvent.KEYCODE_R -> { LauncherSession.startOpen = true; return true }
            ctrlAlt && code == android.view.KeyEvent.KEYCODE_T -> { openDesktopItem(this, "pulse:x:page:terminal", look); return true }
            ctrlAlt && code == android.view.KeyEvent.KEYCODE_D -> { LinuxDesk.showDesktop(look); return true }
            ctrlAlt && code == android.view.KeyEvent.KEYCODE_L -> { LauncherSession.lockOpen = true; return true }
            ctrlAlt && code == android.view.KeyEvent.KEYCODE_ESCAPE -> { LauncherSession.startOpen = false; return true }
            e.isAltPressed && code == android.view.KeyEvent.KEYCODE_F1 -> { LauncherSession.startOpen = !LauncherSession.startOpen; return true }
            Plasma.on(look) && ((e.isAltPressed && (code == android.view.KeyEvent.KEYCODE_F2 || code == android.view.KeyEvent.KEYCODE_SPACE)) || (e.isMetaPressed && code == android.view.KeyEvent.KEYCODE_R)) -> { Plasma.runner = !Plasma.runner; return true }
            Plasma.on(look) && ctrlAlt && code == android.view.KeyEvent.KEYCODE_FORWARD_DEL -> { LinuxLogout.pick = ""; LinuxLogout.open = true; return true }
            Plasma.on(look) && e.isMetaPressed -> when (code) {
                android.view.KeyEvent.KEYCODE_W, android.view.KeyEvent.KEYCODE_TAB -> { LauncherSession.taskViewOpen = !LauncherSession.taskViewOpen; return true }
                android.view.KeyEvent.KEYCODE_D -> { LinuxDesk.showDesktop(look); return true }
                android.view.KeyEvent.KEYCODE_L -> { LauncherSession.lockOpen = true; return true }
                android.view.KeyEvent.KEYCODE_E -> { openDesktopItem(this, "pulse:x:page:filestabs", look); return true }
                android.view.KeyEvent.KEYCODE_PAGE_UP -> { front?.let { it.max = !it.max }; return true }
                android.view.KeyEvent.KEYCODE_PAGE_DOWN -> { front?.let { DesktopWindows.minimize(it) }; return true }
                android.view.KeyEvent.KEYCODE_DPAD_LEFT, android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> { front?.let { DesktopWindows.snap(it, if (code == android.view.KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1, resources.displayMetrics.run { widthPixels / density }) }; return true }
                else -> return false
            }
            code == android.view.KeyEvent.KEYCODE_ESCAPE && (Plasma.runner || (Plasma.on(look) && LauncherSession.taskViewOpen)) -> { Plasma.runner = false; LauncherSession.taskViewOpen = false; return true }
            e.isAltPressed && code == android.view.KeyEvent.KEYCODE_F2 -> { LauncherSession.startOpen = true; return true }
            e.isAltPressed && code == android.view.KeyEvent.KEYCODE_F4 && front != null -> { DesktopWindows.close(front); return true }
            e.isAltPressed && code == android.view.KeyEvent.KEYCODE_F9 && front != null -> { DesktopWindows.minimize(front); return true }
            e.isAltPressed && code == android.view.KeyEvent.KEYCODE_F10 && front != null -> { front.max = !front.max; return true }
            e.isAltPressed && code == android.view.KeyEvent.KEYCODE_TAB && LauncherPrefs.blockAltTab -> { if (e.repeatCount == 0) DesktopWindows.altTabStep(); return true }
            code == android.view.KeyEvent.KEYCODE_ESCAPE && (LauncherSession.startOpen || LinuxDesk.deskMenu || LinuxDesk.winMenu != null) -> { LauncherSession.startOpen = false; LinuxDesk.deskMenu = false; LinuxDesk.winMenu = null; return true }
        }
        return false
    }
    private fun winCombo(code: Int, look: String, front: DWin?, shift: Boolean = false): Boolean = when (code) {
                    android.view.KeyEvent.KEYCODE_L -> { powerAction(this, "lock"); true }
                    android.view.KeyEvent.KEYCODE_V -> { LauncherSession.clipOpen = !LauncherSession.clipOpen; true }
                    android.view.KeyEvent.KEYCODE_M -> { DesktopWindows.list.forEach { it.min = true }; true }
                    android.view.KeyEvent.KEYCODE_A -> { LauncherSession.quickOpen = !LauncherSession.quickOpen; true }
                    android.view.KeyEvent.KEYCODE_TAB -> { LauncherSession.taskViewOpen = !LauncherSession.taskViewOpen; true }
                    android.view.KeyEvent.KEYCODE_DPAD_LEFT, android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        val dm = resources.displayMetrics
                        if (front != null) DesktopWindows.snap(front, if (code == android.view.KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1, dm.widthPixels / dm.density)
                        front != null
                    }
                    android.view.KeyEvent.KEYCODE_DPAD_UP -> { front?.max = true; front != null }
                    android.view.KeyEvent.KEYCODE_Z -> { if (front != null) WinSnap.openCentred(front); front != null }
                    android.view.KeyEvent.KEYCODE_DPAD_DOWN -> { if (front != null) { if (front.max) front.max = false else if (!DesktopWindows.unsnap(front)) front.min = true }; front != null }
                    android.view.KeyEvent.KEYCODE_X -> { LauncherSession.winXOpen = true; true }
                    android.view.KeyEvent.KEYCODE_R -> { LauncherSession.runOpen = true; true }
                    android.view.KeyEvent.KEYCODE_E -> { openDesktopItem(this, "pulse:files", look); true }
                    android.view.KeyEvent.KEYCODE_I -> { openDesktopItem(this, "pulse:winsettings", look); true }
                    android.view.KeyEvent.KEYCODE_S, android.view.KeyEvent.KEYCODE_Q ->
                        if (shift && code == android.view.KeyEvent.KEYCODE_S) { globalAction(this, 9); true } else { LauncherSession.w11SearchOpen = true; true }
                    android.view.KeyEvent.KEYCODE_SLASH, android.view.KeyEvent.KEYCODE_F1 -> { LauncherSession.keysOpen = !LauncherSession.keysOpen; true }
                    android.view.KeyEvent.KEYCODE_D -> { DesktopWindows.list.forEach { it.min = true }; LauncherSession.startOpen = false; true }
                    else -> false
                }

    /** The Windows key (or a letter with it) as the accessibility service forwards it. */
    private fun winKey(code: Int) {
        val modern = LauncherPrefs.look == "win11" || LauncherPrefs.look == "win10" || LauncherPrefs.look == "win10black"
        if (!modern) return
        if (code == -1) { LauncherSession.startOpen = !LauncherSession.startOpen; return }
        if (code == -2) { DesktopWindows.altTabStep(); return }
        if (code >= 2000) { LauncherSession.pageMove = if (code - 2000 == android.view.KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1; return }
        if (code == -3) { DesktopWindows.altTabCommit(); return }
        if (code >= 1000) winCombo(code - 1000, LauncherPrefs.look, DesktopWindows.list.filter { !it.min }.maxByOrNull { it.z }, true)
        else winCombo(code, LauncherPrefs.look, DesktopWindows.list.filter { !it.min }.maxByOrNull { it.z })
    }
    override fun onStart() { enter(); super.onStart() }
    override fun onResume() { enter(); super.onResume(); com.umutk.pulse.extras.lyrics.LockLyricsOverlay.tellHomeShown(this); com.umutk.pulse.extras.cts.LauncherCtsGate.shown(this, LauncherPrefs.look); SupernovaHome.open(this); PhoneWall.restoreIfLeft(this); PhoneWall.sync(this, LauncherPrefs.look); LauncherPrefs.dailyBackupIfDue(this) }
    override fun onStop() { super.onStop(); com.umutk.pulse.extras.cts.LauncherCtsGate.leave(this); LauncherPrefs.restorePulse(); AppLookGuard.leave(this) }
    override fun onDestroy() { super.onDestroy(); AppLookGuard.leave(this) }
}

private const val ICON_PX = 128
private const val PAGE_ROWS = 4

/** The looks that are a Windows desktop: their home screen holds the desktop shortcuts. */
internal val WINDOWS_LOOKS = setOf("win11", "win10", "win10black", "win7", "win95", "xp")
/** The looks whose apps open as windows on the desktop (the Windows ones and the Linux ones); the "windows" switch turns it off for all. */
internal val WINDOWED_LOOKS = WINDOWS_LOOKS + setOf("kali", "debian", "ubuntu", "linuxmint")

/** The launcher's settings: a window of the desktop in the Windows looks (with its caption buttons, see-through as the other windows), a screen of their own elsewhere. */
internal fun openLauncherSettings(ctx: Context, cat: String = "", title: String = com.umutk.pulse.tr("Settings", "Ayarlar")) {
    // the Linux desktops have their own Settings Manager (Appearance, Desktop, Panel ...), in the distribution's colours, not Windows' Personalization
    if (LauncherPrefs.look in LINUX_LOOKS && LauncherPrefs.windowedApps && cat.isEmpty()) { DesktopWindows.open("linux:settings", com.umutk.pulse.tr("Settings Manager", "Ayarlar Yöneticisi")); return }
    if (LauncherPrefs.look in WINDOWED_LOOKS && LauncherPrefs.windowedApps) DesktopWindows.open(if (cat.isEmpty()) "win:lsettings" else "win:lsettings:$cat", title)
    else runCatching { ctx.startActivity(Intent(ctx, LauncherSettingsActivity::class.java).putExtra("cat", cat).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** The desktop shortcuts: This PC, Recycle Bin, File Explorer, Paint, the command prompt and the Task Manager. Drawn through the look's own icon set. */
internal fun desktopItems(): List<LaunchApp> = listOf(
    LaunchApp(tr("This PC", "Bu bilgisayar"), "pulse:pc", null, iconKey = if (android.content.res.Resources.getSystem().configuration.smallestScreenWidthDp >= 600) "tablet" else "phone"),
    LaunchApp(tr("Recycle Bin", "Geri Dönüşüm Kutusu"), "pulse:recycle", null, iconKey = "recycle"),
    LaunchApp(tr("File Explorer", "Dosya Gezgini"), "pulse:files", null, iconKey = "folder"),
    LaunchApp(tr("Paint", "Paint"), "pulse:paint", null, iconKey = "palette"),
    LaunchApp(tr("Command Prompt", "Komut İstemi"), "pulse:cmd", null, iconKey = "run"),
    LaunchApp("Terminal", "pulse:terminal", null, iconKey = "run"),
    LaunchApp(tr("Task Manager", "Görev Yöneticisi"), "pulse:taskmgr", null, iconKey = "processes"),
    LaunchApp(tr("Control Panel", "Denetim Masası"), "pulse:settings", null, iconKey = "settings"),
    LaunchApp(tr("Settings", "Ayarlar"), "pulse:winsettings", null, iconKey = "settings"),
    LaunchApp("Microsoft Store", "pulse:store", null, iconKey = "download"),
    LaunchApp(tr("Control Center", "Denetim Merkezi"), "pulse:control", null, iconKey = "performance"),
    LaunchApp(tr("Performance", "Performans"), "pulse:perf", null, iconKey = "performance"),
    LaunchApp(tr("Services", "Hizmetler"), "pulse:services", null, iconKey = "services"),
    LaunchApp(tr("Startup apps", "Başlangıç uygulamaları"), "pulse:startup", null, iconKey = "startup"),
    LaunchApp(tr("Programs", "Programlar"), "pulse:apps", null, iconKey = "apps"),
    LaunchApp(tr("Games", "Oyunlar"), "pulse:games", null, iconKey = "gridView"),
    LaunchApp(tr("Minesweeper", "Mayın Tarlası"), "pulse:mines", null, iconKey = "gridView"),
    LaunchApp(tr("Solitaire", "Solitaire"), "pulse:solitaire", null, iconKey = "heart"),
    LaunchApp(tr("FreeCell", "FreeCell"), "pulse:freecell", null, iconKey = "heart"),
    // Pulse's own apps, off until they are switched on in the launcher settings
    LaunchApp(tr("Music player", "Müzik çalar"), "pulse:x:music", null, iconKey = "music"),
    LaunchApp(tr("Video", "Video"), "pulse:x:video", null, iconKey = "video"),
    LaunchApp(tr("Notes", "Notlar"), "pulse:x:notes", null, iconKey = "notes"),
    LaunchApp(tr("Weather", "Hava durumu"), "pulse:x:weather", null, iconKey = "weather"),
    LaunchApp(tr("Calculator", "Hesap makinesi"), "pulse:x:calculator", null, iconKey = "calc"),
    LaunchApp(tr("Voice recorder", "Ses kaydedici"), "pulse:x:voice", null, iconKey = "voice"),
    LaunchApp(tr("White noise", "Beyaz gürültü"), "pulse:x:whitenoise", null, iconKey = "volume"),
    LaunchApp(tr("Screen recorder", "Ekran kaydı"), "pulse:x:screenrec", null, iconKey = "record"),
    LaunchApp(tr("Notification history", "Bildirim geçmişi"), "pulse:x:notifhist", null, iconKey = "bell"),
    LaunchApp(tr("Messages", "Mesajlar"), "pulse:x:messages", null, iconKey = "chat"),
    LaunchApp(tr("Toolkit", "Araç kutusu"), "pulse:x:toolkit", null, iconKey = "settings"),
    // small apps in the manner of the old desktops, drawn by Pulse itself
    LaunchApp(tr("Notepad", "Not Defteri"), "pulse:x:win:notepad", null, iconKey = "notes"),
)  // (the games are not on the desktop any more: they stay in the app list)

/**
 * The desktop: icons run down the left edge and start a new column when the screen is full, like a real Windows desktop. A long press picks an icon up and it
 * snaps to the grid where it is put down (unless the layout is locked); the places are kept per shortcut.
 */
private const val SHOW_DRAG_BIN = false

@Composable
private fun DesktopIcons(look: LauncherLook, state: LauncherState, items: List<LaunchApp>, iconDp: Int, edge: androidx.compose.ui.unit.Dp, open: (LaunchApp) -> Unit) {
    // the desktop's own icons keep the launcher's choice (Fluent colour by default), not the Pulse app's line style
    androidx.compose.runtime.CompositionLocalProvider(com.umutk.pulse.LocalIconStyleOverride provides LauncherPrefs.deskIcons) { DesktopIconsBody(look, state, items, iconDp, edge, open) }
}

@Composable
private fun DesktopIconsBody(look: LauncherLook, state: LauncherState, items: List<LaunchApp>, iconDp: Int, edge: androidx.compose.ui.unit.Dp, open: (LaunchApp) -> Unit) {
    val ctx = LocalContext.current
    val d = LocalDensity.current.density
    val w = LocalWindowLook.current
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = maxOf(8.dp, edge), vertical = 8.dp)) {
        var trashDrag by remember { mutableStateOf(false) }
        var trashHot by remember { mutableStateOf(false) }
        // on the grid (the default) the screen is cut into the columns and rows set for this way of holding the phone; free placement keeps the spaced cells
        val land = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val snap = LauncherPrefs.snapIcons
        val gridCols = if (land) LauncherPrefs.deskColsLand else LauncherPrefs.deskColsPort
        val gridRows = if (land) LauncherPrefs.deskRowsLand else LauncherPrefs.deskRowsPort
        val cellW = if (snap) maxWidth.value / gridCols else 92f * LauncherPrefs.iconSpace / 100f
        val cellH = if (snap) maxHeight.value / gridRows else (iconDp + 48).toFloat() * LauncherPrefs.iconSpace / 100f
        val perColumn = if (snap) gridRows else (maxHeight.value / cellH).toInt().coerceAtLeast(1)
        val cols = if (snap) gridCols else (maxWidth.value / cellW).toInt().coerceAtLeast(1)
        // the icon's box is centred in its cell
        val boxW = minOf(88f, cellW)
        val inset = if (snap) (cellW - boxW) / 2f else 0f
        // the cell (column, row) of each shortcut: the one it was put down on, else the next free place down the left edge
        val cells = HashMap<String, Pair<Int, Int>>()
        // a kept cell outside a smaller grid is placed again
        items.forEach { a -> LauncherPrefs.iconPos[a.pkg]?.split(',')?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 2 && it[0] < cols && it[1] < perColumn && (it[0] to it[1]) !in cells.values }?.let { cells[a.pkg] = it[0] to it[1] } }
        // with gap filling off (the default) an icon without a place goes after the last cell in use, never into a hole an icon was moved out of
        var next = if (LauncherPrefs.fillGaps || !snap) 0 else (cells.values.maxOfOrNull { it.first * perColumn + it.second } ?: -1) + 1
        items.forEach { a ->
            if (a.pkg !in cells) {
                while (cells.values.contains((next / perColumn) to (next % perColumn))) next++
                cells[a.pkg] = (next / perColumn) to (next % perColumn)
            }
        }
        // the places given to the icons that had none are kept, so they stay where they were put when another icon moves away
        androidx.compose.runtime.LaunchedEffect(items.map { it.pkg }, snap, LauncherPrefs.fillGaps, cols, perColumn) {
            if (snap && !LauncherPrefs.fillGaps) {
                val missing = items.filter { it.pkg !in LauncherPrefs.iconPos && cells[it.pkg] != null }
                if (missing.isNotEmpty()) { LauncherPrefs.iconPos = LauncherPrefs.iconPos + missing.associate { it.pkg to "${cells.getValue(it.pkg).first},${cells.getValue(it.pkg).second}" }; LauncherPrefs.save(ctx) }
            }
        }
        // a slide on the empty desktop draws a see-through blue box and picks the icons it touches; a tap on the empty desktop clears the pick
        var picked by remember { mutableStateOf(setOf<String>()) }
        var box by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
        fun boundsOf(app: LaunchApp): androidx.compose.ui.geometry.Rect {
            val (c, r) = cells.getValue(app.pkg)
            val free = if (!LauncherPrefs.snapIcons) LauncherPrefs.iconFree[app.pkg]?.split(',')?.mapNotNull { it.toFloatOrNull() }?.takeIf { it.size == 2 } else null
            val x = (free?.get(0) ?: (c * cellW + inset)) * d; val y = (free?.get(1) ?: (r * cellH)) * d
            return androidx.compose.ui.geometry.Rect(x, y, x + boxW * d, y + cellH * d)
        }
        Box(Modifier.fillMaxSize().pointerInput(items.size) {
            var start = androidx.compose.ui.geometry.Offset.Zero
            detectDragGestures(
                onDragStart = { o -> start = o; box = androidx.compose.ui.geometry.Rect(o, o) },
                onDrag = { c, _ -> c.consume(); val r = androidx.compose.ui.geometry.Rect(minOf(start.x, c.position.x), minOf(start.y, c.position.y), maxOf(start.x, c.position.x), maxOf(start.y, c.position.y)); box = r; picked = items.filter { boundsOf(it).overlaps(r) }.map { it.pkg }.toSet() },
                onDragEnd = { box = null }, onDragCancel = { box = null },
            )
        }.pointerInput(Unit) {
            // a plain tap on the empty desktop drops the picked icons. The press is NOT consumed here (detectTapGestures consumes it), or the long press behind it, which opens the
            // desktop's right-click menu, would never see the touch.
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                val up = waitForUpOrCancellation()
                if (up != null) picked = emptySet()
            }
        })
        box?.let { r -> Box(Modifier.offset((r.left / d).dp, (r.top / d).dp).size((r.width / d).dp, (r.height / d).dp).background(Color(0x553E8BFF)).border(1.dp, Color(0xCC9CC8FF))) }
        // no bin pops up at the bottom while an icon is held: Delete is in its menu
        if (SHOW_DRAG_BIN && trashDrag) Box(Modifier.align(Alignment.BottomEnd).padding(12.dp).size(82.dp, 74.dp)
            .background(Color.Transparent)
            .border(1.dp, if (trashHot) w.accent else w.line.copy(alpha = .55f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center) {
            PIcon("recycle", if (trashHot) w.accent else w.text.copy(alpha = .8f), 42.dp)
        }
        items.forEach { app ->
            val (col, row) = cells.getValue(app.pkg)
            var drag by remember(app.pkg) { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
            // the long press moves the icon; lifting the finger without having moved it opens its menu (where the icon is, at the finger)
            var origin by remember(app.pkg) { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
            var downAt by remember(app.pkg) { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
            var movedPx by remember(app.pkg) { mutableStateOf(0f) }
            // free placement (snap off): the place is the exact spot it was put down at; else the cell of the grid
            val free = if (!LauncherPrefs.snapIcons) LauncherPrefs.iconFree[app.pkg]?.split(',')?.mapNotNull { it.toFloatOrNull() }?.takeIf { it.size == 2 } else null
            val x = drag?.x ?: (free?.get(0) ?: (col * cellW + inset)); val y = drag?.y ?: (free?.get(1) ?: (row * cellH))
            Box(
                Modifier.offset(x.dp, y.dp).width(boxW.dp).zIndex(if (drag != null) 2f else 0f).onGloballyPositioned { origin = it.positionInRoot() }
                    // a little smaller and a touch see-through while it is carried
                    .graphicsLayer { val moving = drag != null && movedPx > 12f * d; val k = if (moving) .9f else 1f; scaleX = k; scaleY = k; alpha = if (moving) .85f else 1f }
                    // a mouse's right button opens the icon's menu at once, as on a computer (the long press stays for the finger)
                    .pointerInput(app.pkg) {
                        awaitPointerEventScope {
                            while (true) {
                                val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                if (e.type == androidx.compose.ui.input.pointer.PointerEventType.Press && e.buttons.isSecondaryPressed) {
                                    e.changes.forEach { it.consume() }
                                    LauncherSession.pressAt = origin + (e.changes.firstOrNull()?.position ?: androidx.compose.ui.geometry.Offset.Zero); state.longPress(app)
                                }
                            }
                        }
                    }
                    .pointerInput(app.pkg, LauncherPrefs.lockLayout, LauncherPrefs.snapIcons, LauncherPrefs.iconFree[app.pkg], col, row, cellW, cellH, inset) {
                        if (!LauncherPrefs.lockLayout) detectDragGesturesAfterLongPress(
                            onDragStart = { o -> downAt = o; movedPx = 0f; drag = androidx.compose.ui.geometry.Offset(free?.get(0) ?: (col * cellW + inset), free?.get(1) ?: (row * cellH)); trashDrag = true },
                            onDrag = { c, dr ->
                                c.consume(); movedPx += dr.getDistance()
                                drag = drag?.let { it + androidx.compose.ui.geometry.Offset(dr.x / d, dr.y / d) }?.also { p ->
                                    trashHot = p.x + boxW / 2f >= maxWidth.value - 106f && p.y + cellH / 2f >= maxHeight.value - 98f
                                }
                            },
                            onDragEnd = {
                                val p = drag; drag = null
                                if (movedPx < 12f * d) { LauncherSession.pressAt = origin + downAt; state.longPress(app) }
                                else if (SHOW_DRAG_BIN && p != null && p.x + boxW / 2f >= maxWidth.value - 106f && p.y + cellH / 2f >= maxHeight.value - 98f) {
                                    if (app.pkg.startsWith("pulse:")) LauncherPrefs.desktopOn = LauncherPrefs.desktopOn - app.pkg
                                    else {
                                        LauncherPrefs.links = LauncherPrefs.links.filterNot { it == "app:${app.pkg}" }
                                        LauncherPrefs.homeHidden = LauncherPrefs.homeHidden + app.pkg
                                    }
                                    LauncherPrefs.iconPos = LauncherPrefs.iconPos - app.pkg
                                    LauncherPrefs.iconFree = LauncherPrefs.iconFree - app.pkg
                                    LauncherPrefs.save(ctx)
                                }
                                else if (p != null && !LauncherPrefs.snapIcons) {
                                    LauncherPrefs.iconFree = LauncherPrefs.iconFree + (app.pkg to "${p.x.coerceAtLeast(0f)},${p.y.coerceAtLeast(0f)}"); LauncherPrefs.save(ctx)
                                } else if (p != null) {
                                    var nc = Math.round((p.x - inset) / cellW).coerceIn(0, cols - 1); var nr = Math.round(p.y / cellH).coerceIn(0, perColumn - 1)
                                    // a taken cell: the nearest free one down that column, then the next columns
                                    val taken = cells.filterKeys { it != app.pkg }.values.toSet()
                                    var guard = 0
                                    while ((nc to nr) in taken && guard++ < cols * perColumn) { nr++; if (nr >= perColumn) { nr = 0; nc = (nc + 1) % cols } }
                                    LauncherPrefs.iconPos = LauncherPrefs.iconPos + (app.pkg to "$nc,$nr"); LauncherPrefs.save(ctx)
                                }
                                trashDrag = false; trashHot = false
                            },
                            onDragCancel = { drag = null; trashDrag = false; trashHot = false },
                        )
                    },
                        ) { look.IconCell(app, iconDp, Modifier.fillMaxWidth().then(if (app.pkg in picked) Modifier.background(Color(0x443E8BFF)).border(1.dp, Color(0x889CC8FF)) else Modifier).tapOnly({ open(app) }, if (LauncherPrefs.lockLayout) ({ LauncherSession.pressAt = origin + androidx.compose.ui.geometry.Offset(40f * d, 40f * d); state.longPress(app) }) else null)); ShortcutArrow(app, iconDp, Modifier.align(Alignment.TopCenter)) }
        }
    }
}

/**
 * Starts an app, in a window when asked: a window in the middle of the screen, four fifths wide and seven tenths high.
 * That needs the system's freeform windows (developer option or desktop mode); without them the bounds are ignored and the app opens full screen.
 */
internal fun startApp(ctx: Context, intent: Intent, windowed: Boolean) {
    // a locked app asks for the lock first, here in the launcher: nothing of it shows before that
    val pkg = intent.`package` ?: intent.component?.packageName
    if (pkg != null && pkg != ctx.packageName && com.umutk.pulse.applock.AppLockGate.start(ctx, pkg, intent, windowed)) return
    startAppNow(ctx, intent, windowed)
}

internal fun startAppNow(ctx: Context, intent: Intent, windowed: Boolean) {
    // the Windows and Linux desktops' cursor turns busy for a moment, as a program starts
    DeskPointer.busy()
    // the app comes up from slightly smaller and the home screen fades back, like a phone launcher
    if (!windowed) {
        val anim = runCatching { android.app.ActivityOptions.makeCustomAnimation(ctx, com.umutk.pulse.R.anim.launcher_open, com.umutk.pulse.R.anim.launcher_hold).toBundle() }.getOrNull()
        runCatching { ctx.startActivity(intent, anim) }.onFailure { ctx.startActivity(intent) }
        return
    }
    // with root or Shizuku the window is one of the desktop's (the look's title bar and frame); else Android's own pop-up window
    if (AppWindows.running() && AppWindows.launch(ctx, intent)) return
    val dm = ctx.resources.displayMetrics
    val w = (dm.widthPixels * .8f).toInt(); val h = (dm.heightPixels * .7f).toInt()
    val left = (dm.widthPixels - w) / 2; val top = (dm.heightPixels - h) / 3
    if (android.os.Build.VERSION.SDK_INT < 24) { ctx.startActivity(intent); return }
    val options = android.app.ActivityOptions.makeBasic().setLaunchBounds(android.graphics.Rect(left, top, left + w, top + h))
    runCatching { android.app.ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType).invoke(options, 5) }
    runCatching { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), options.toBundle()) }.onFailure { ctx.startActivity(intent) }
}

/** Whether [ctx] is the desktop itself (or belongs to no screen), not another screen of Pulse. */
internal fun onDesktop(ctx: Context): Boolean {
    var c: Context? = ctx
    while (c is android.content.ContextWrapper) { if (c is android.app.Activity) return c is LauncherActivity; c = c.baseContext }
    return true
}

/** What a desktop shortcut opens: Pulse's own pages and apps. */
internal fun openDesktopItem(ctx: Context, id: String, lookId: String = "") {
    LauncherSounds.click(lookId)
    // Windows looks show Pulse's own pages in a window of that Windows
    if (id.startsWith("pulse:x:")) {
        val route = id.removePrefix("pulse:x:")
        if (route == "undercover") { Undercover.toggle(ctx); return }
        // Kali itself: its shell, and its own kali-tweaks (the prompt, the login shell, the repositories, the hardening)
        if (route == "kaliroot") { KaliBook.kali(ctx); return }
        // Kali's own desktop on the X screen, the same one the launcher is dressed as
        if (route == "kalidesk") { com.umutk.pulse.features.pendingDesk = LauncherPrefs.lxStr("kaliDesk", "xfce").let { if (it == "kde") "kde" else "xfce" }; openDesktopItem(ctx, "pulse:x:linux:x", lookId.ifEmpty { "kali" }); return }
        if (route == "kalitweaks") { KaliBook.kali(ctx, com.umutk.pulse.features.KaliRoot.script("Kali Tweaks", "kali-tweaks", "kali-tweaks", false)); return }
        val title = (desktopItems() + LinuxApps.entries(lookId)).firstOrNull { it.pkg == id }?.label ?: route
        if (VirtualPc.take(route, title)) return
        // (asked from another screen, such as Pulse's settings, a window of the desktop would open out of sight)
        if (lookId in WINDOWED_LOOKS && LauncherPrefs.windowedApps && onDesktop(ctx)) DesktopWindows.open(route, title)
        // the app opens in the look that is on in the launcher (when it has that look)
        else runCatching { ctx.startActivity(Intent(ctx, ExtraToolActivity::class.java).putExtra("route", route).putExtra("look", lookId).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        return
    }
    if (lookId in WINDOWED_LOOKS) {
        val r = when (id) { "pulse:pc" -> "page:device" to tr("This PC", "Bu bilgisayar"); "pulse:recycle" -> "page:recycle" to tr("Recycle Bin", "Geri Dönüşüm Kutusu")
            "pulse:paint" -> "paint" to "Paint"; "pulse:taskmgr" -> "page:taskmgr" to tr("Task Manager", "Görev Yöneticisi"); "pulse:cmd" -> "page:cmd" to tr("Command Prompt", "Komut İstemi"); "pulse:terminal" -> "page:terminal" to "Terminal"
            "pulse:settings" -> "controlpanel" to tr("Control Panel", "Denetim Masası"); "pulse:winsettings" -> (if (lookId == "win7" || lookId == "xp" || lookId == "win95") "controlpanel" to tr("Control Panel", "Denetim Masası") else "winsettings" to tr("Settings", "Ayarlar")); "pulse:perf" -> "page:performance" to tr("Performance", "Performans")
            "pulse:regedit" -> "win:regedit" to tr("Registry Editor", "Kayıt Defteri Düzenleyicisi"); "pulse:services" -> "page:services" to tr("Services", "Hizmetler"); "pulse:startup" -> "page:startup" to tr("Startup apps", "Başlangıç uygulamaları")
            "pulse:apps" -> "page:apps" to tr("Programs", "Programlar"); "pulse:files" -> "page:filestabs" to tr("File Explorer", "Dosya Gezgini")
            "pulse:mines" -> "game:minesweeper" to tr("Minesweeper", "Mayın Tarlası"); "pulse:solitaire" -> "game:solitaire" to tr("Solitaire", "Solitaire")
            "pulse:store" -> "store:launcher" to "Microsoft Store"; "pulse:control" -> "controlcenter" to tr("Control Center", "Denetim Merkezi")
            "pulse:freecell" -> "game:freecell" to tr("FreeCell", "FreeCell"); "pulse:games" -> "game:hub" to tr("Games", "Oyunlar"); else -> null }
        if (r != null) {
            if (VirtualPc.take(r.first, r.second)) return
            // a window of the desktop itself: dragged, several at once, the launcher stays behind (or, with windows turned off, an app of its own)
            if (LauncherPrefs.windowedApps) DesktopWindows.open(r.first, r.second)
            else runCatching { ctx.startActivity(Intent(ctx, ExtraToolActivity::class.java).putExtra("route", r.first).putExtra("look", lookId).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            return
        }
    }
    val i = when (id) {
        "pulse:pc" -> Intent(ctx, MainActivity::class.java).putExtra("start", "device")
        "pulse:recycle" -> Intent(ctx, MainActivity::class.java).putExtra("start", "recycle")
        "pulse:files" -> Intent(ctx, FilesActivity::class.java)
        "pulse:paint" -> Intent(ctx, ExtraToolActivity::class.java).putExtra("route", "paint")
        "pulse:taskmgr" -> Intent(ctx, MainActivity::class.java).putExtra("start", "processes")
        "pulse:settings" -> Intent(ctx, MainActivity::class.java).putExtra("start", "settings")
        "pulse:perf" -> Intent(ctx, MainActivity::class.java).putExtra("start", "performance")
        "pulse:services" -> Intent(ctx, MainActivity::class.java).putExtra("start", "services")
        "pulse:startup" -> Intent(ctx, MainActivity::class.java).putExtra("start", "startup")
        "pulse:apps" -> Intent(ctx, MainActivity::class.java).putExtra("start", "apps")
        "pulse:mines" -> Intent(ctx, ExtraToolActivity::class.java).putExtra("route", "game:minesweeper")
        "pulse:solitaire" -> Intent(ctx, ExtraToolActivity::class.java).putExtra("route", "game:solitaire")
        "pulse:freecell" -> Intent(ctx, ExtraToolActivity::class.java).putExtra("route", "game:freecell")
        "pulse:games" -> Intent(ctx, ExtraToolActivity::class.java).putExtra("route", "game:hub")
        else -> Intent(ctx, MainActivity::class.java).putExtra("start", "terminal")
    }
    runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** Counts the installs, updates and removals of apps while the launcher lives, so the list is read again at once; what is removed leaves the desktop, the dock and the folders too. */
@Composable
private fun rememberInstalls(ctx: Context): Int {
    var n by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.DisposableEffect(ctx) {
        val service = ctx.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? android.content.pm.LauncherApps
        val watch = object : android.content.pm.LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: android.os.UserHandle) {
                val gone = user == android.os.Process.myUserHandle() && runCatching { ctx.packageManager.getApplicationInfo(packageName, 0) }.isFailure
                if (gone) DeskPins.forget(ctx, packageName)
                n++
            }
            override fun onPackageAdded(packageName: String, user: android.os.UserHandle) { n++ }
            override fun onPackageChanged(packageName: String, user: android.os.UserHandle) { n++ }
            override fun onPackagesAvailable(packageNames: Array<out String>, user: android.os.UserHandle, replacing: Boolean) { n++ }
            override fun onPackagesUnavailable(packageNames: Array<out String>, user: android.os.UserHandle, replacing: Boolean) { n++ }
        }
        runCatching { service?.registerCallback(watch, android.os.Handler(android.os.Looper.getMainLooper())) }
        onDispose { runCatching { service?.unregisterCallback(watch) } }
    }
    return n
}

/** Every launchable app, one entry per package, sorted by label; Pulse's own apps come as its \"pulse:x:\" entries. */
internal fun loadApps(ctx: Context): List<LaunchApp> {
    val pm = ctx.packageManager
    val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val pack = LauncherPrefs.iconPack
    val builtin = PulseIconPacks.isBuiltin(pack)
    val packMap = if (pack.isNotBlank() && !builtin) IconPacks.filter(ctx, pack) else emptyMap()
    val found = pm.queryIntentActivities(main, 0)
        .filter { it.activityInfo.packageName != ctx.packageName }
        .distinctBy { it.activityInfo.packageName }
    // a pack inside Pulse draws all the icons in one go
    val drawn = if (builtin) PulseIconPacks.render(ctx, pack, found.map { Triple(it.activityInfo.packageName, it.activityInfo.name, it.loadLabel(pm).toString()) }, ICON_PX) else emptyList()
    return found.withIndex()
        .map { (i, ri) ->
            val pkg = ri.activityInfo.packageName
            LaunchApp(LauncherPrefs.names[pkg] ?: ri.loadLabel(pm).toString(), pkg,
                (if (builtin) drawn.getOrNull(i) else null) ?: runCatching { (IconPacks.icon(ctx, pack, packMap, pkg, ri.activityInfo.name) ?: com.umutk.pulse.extras.gamehub.GameHubIcon.of(ctx, pkg, ri.activityInfo.name) ?: ri.loadIcon(pm)).toBitmap(ICON_PX, ICON_PX).asImageBitmap() }.getOrNull(),
                installed = runCatching { pm.getPackageInfo(pkg, 0).firstInstallTime }.getOrDefault(0L),
                system = (ri.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                category = ri.activityInfo.applicationInfo.category)
        }
        // Pulse's own apps (Music player, Notes, Video, Weather...) are in the list too, so they can be opened, hidden and put on the home screen or the dock like any other app
        // the joke apps belong to the Windows desktops only (their Programs list and Start menu); the phone looks' app list leaves them out
        .let { it + desktopItems().filter { d -> d.pkg.startsWith("pulse:x:") && (LauncherPrefs.look in WINDOWS_LOOKS || !d.pkg.startsWith("pulse:x:win:fun:")) } }
        // a Linux desktop comes with its own apps (the terminal, the file manager, the system monitor, Kali's tools), in its own names
        .let { base -> base.filter { b -> LinuxApps.entries(LauncherPrefs.look).none { it.pkg == b.pkg } } + LinuxApps.entries(LauncherPrefs.look) }
        // every extra app of Pulse (Files, Photos, Calendar, Contacts, Code, YTXTube ...) is in the list of this launcher, though the phone's own launchers do not show them (their entries are off
        // by default); one that is in the list already (the music player, notes ...) is not added twice
        .let { base ->
            val have = base.map { it.label.lowercase() }.toSet()
            base + com.umutk.pulse.AppPlace.all.filter { a -> tr(a.en, a.trName).lowercase() !in have && a.en.lowercase() !in have }
                .map { a -> LaunchApp(tr(a.en, a.trName), "pulse:extra:" + a.alias, null, iconKey = a.key) }
        }
        .sortedBy { it.label.lowercase() }
}

@Composable
private fun LauncherRoot(look: LauncherLook, apps: List<LaunchApp>) {
    val ctx = LocalContext.current
    val edge = LocalLauncherEdge.current
    LaunchedVisible(Unit) { while (true) { LauncherBadges.read(ctx); delay(2500) } }
    val vertical = LauncherPrefs.vertical
    // turned sideways, the same few columns would sit far apart: the columns follow the width (about one per 100 dp)
    val screenCfg = androidx.compose.ui.platform.LocalConfiguration.current
    val columns = if (screenCfg.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) (if (LauncherPrefs.landColumns > 0) LauncherPrefs.landColumns.coerceIn(2, 12) else maxOf(LauncherPrefs.columns.coerceIn(2, 12), (screenCfg.screenWidthDp / 100).coerceIn(4, 10))) else LauncherPrefs.columns.coerceIn(2, 12)
    // a tablet's screen is far bigger than a phone's: the same icon size left the icons tiny between wide gaps, so they are drawn a third bigger there
    val tabletScale = if (androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp >= 600) 1.35f else 1f
    val baseIcon = (LauncherPrefs.iconDp.coerceIn(24, 64) * tabletScale).toInt()
    // turned sideways the icons were left at the portrait size between wide cells: they grow to about 58% of a cell (never smaller than set, at most 80 dp)
    val landscape = screenCfg.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val iconDp = if (landscape) maxOf(baseIcon, minOf((screenCfg.screenWidthDp / columns * .58f).toInt(), (screenCfg.screenHeightDp / 6.5f).toInt(), 80)) else baseIcon
    val hidden = LauncherPrefs.hidden
    val homeHidden = LauncherPrefs.homeHidden
    val sort = LauncherPrefs.sort
    val usage = LauncherPrefs.usage
    // the games Game Hub holds (also those shown again there) stay out of the launcher's own list: the two share what is a game
    val gameCtx = LocalContext.current
    val gameSet = remember(apps) { runCatching { SupernovaBridge.games(gameCtx) }.getOrDefault(emptySet()) }
    val visible = remember(apps, hidden, sort, usage, gameSet) {
        // apps not opened for a number of days (a setting) are left out of the list; one installed lately is not counted as unused
        val limit = if (LauncherPrefs.hideUnusedDays > 0) System.currentTimeMillis() - LauncherPrefs.hideUnusedDays * 86_400_000L else 0L
        val list = apps.filter { it.pkg !in hidden && it.pkg !in gameSet && (limit == 0L || it.pkg.startsWith("pulse:") || (usage[it.pkg] ?: it.installed) >= limit) }
        when (sort) {
            "installed" -> list.sortedWith(compareByDescending<LaunchApp> { it.installed }.thenBy { it.label.lowercase() })
            "opened" -> list.sortedWith(compareByDescending<LaunchApp> { usage[it.pkg] ?: 0L }.thenBy { it.label.lowercase() })
            // Smart Launcher's way: the apps go together by what they are (games, media, communication, ...), A to Z inside
            "category" -> list.sortedWith(compareBy<LaunchApp> { startGroup(it).ordinal }.thenBy { it.label.lowercase() })
            else -> list
        }
    }
    val autoDock = remember(visible) { visible.take(3).map { it.pkg } }
    val homeVisible = remember(visible, homeHidden) { visible.filter { it.pkg !in homeHidden } }
    // the dock may hold folders too (a folder's menu: Add to dock)
    val dock = dockApps(visible + LauncherFolders.fold(emptyList(), apps), LauncherPrefs.dock)
    var query by remember { mutableStateOf("") }
    LaunchedEffect(LauncherSession.startOpen) { if (!LauncherSession.startOpen) query = "" }
    // "keep the screen on at home"
    val hostActivity = LocalContext.current as? android.app.Activity
    androidx.compose.runtime.SideEffect { hostActivity?.window?.let { w -> if (LauncherPrefs.keepOn) w.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) } }
    val folderRows = LauncherPrefs.folders
    val drawerBase = remember(visible, folderRows, LauncherPrefs.smartFolders, LauncherPrefs.folderStyle) { LauncherFolders.fold(visible, apps) }
    val drawer = remember(drawerBase, visible, query) {
        if (query.isBlank()) drawerBase else visible.filter { it.label.contains(query.trim(), ignoreCase = true) }
    }
    var actionFor by remember { mutableStateOf<LaunchApp?>(null) }
    var deskItemFor by remember { mutableStateOf<LaunchApp?>(null) }
    val launchNow: (LaunchApp) -> Unit = { app ->
        // the look's click when anything opens (the desktop shortcuts played it already)
        if (!app.pkg.startsWith("pulse:")) { LauncherSounds.prepare(ctx, look.id); LauncherSounds.click(look.id) }
        if (isFolder(app)) FolderUi.open = app.pkg.removePrefix(FOLDER_PREFIX)
        else if (app.pkg.startsWith("url:")) runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(app.pkg.removePrefix("url:"))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        // on a Windows desktop a file opens in a window of its own (the picture, the text, the PDF); a folder and the other looks go to the system
        else if (app.pkg.startsWith("file:") && look.id in WINDOWED_LOOKS && LauncherPrefs.windowedApps && java.io.File(app.pkg.removePrefix("file:")).isFile) DesktopWindows.open("view:" + app.pkg.removePrefix("file:"), app.label)
        else if (app.pkg.startsWith("file:")) openLink(ctx, app.pkg.removePrefix("file:"), look.id)
        else if (app.pkg.startsWith("pulse:extra:")) {
            // an extra app of Pulse: in a window of the desktop on the Windows looks (when it has a page that can sit in a window), else as the app of its own
            val alias = app.pkg.removePrefix("pulse:extra:")
            val route = EXTRA_ROUTES[alias]
            if (route != null && look.id in WINDOWED_LOOKS && LauncherPrefs.windowedApps) DesktopWindows.open(route, app.label, if (LauncherPrefs.windowLook == "own") com.umutk.pulse.ExtraToolLook.extraToolSavedLook(ctx, route) else null)
            else com.umutk.pulse.AppPlace.byAlias(alias)?.run?.invoke(ctx) { }
        }
        else if (app.pkg.startsWith("pulse:")) openDesktopItem(ctx, app.pkg, look.id)
        else ctx.packageManager.getLaunchIntentForPackage(app.pkg)?.let { startApp(ctx, it, LauncherPrefs.windowed && look.id in WINDOWED_LOOKS && (AppWindows.running() || FreeformSetup.isOn(ctx))); LauncherPrefs.touch(ctx, app.pkg) }
    }
    // on a Linux desktop a satellite goes to the app first and opens it (when that is on); a folder just opens
    val open: (LaunchApp) -> Unit = { app -> if (isFolder(app) || !SatSys.intercept(look.id, app.pkg.contains("terminal") || app.label.contains("terminal", true)) { launchNow(app) }) launchNow(app) }
    // what was put on the home screen by hand: files, pictures, folders, apps
    val linkItems = remember(LauncherPrefs.links, apps, homeHidden) { LauncherPrefs.links.mapNotNull { linkApp(it, apps) }.filter { it.pkg !in homeHidden } }
    val state = LauncherState(drawer, vertical, LauncherPrefs.drawerColumns.coerceIn(2, 8), LauncherPrefs.drawerIconDp.takeIf { it > 0 }?.coerceIn(24, 72) ?: iconDp, dock, open) {
        // a long press opens the menu of the thing: an app has its own, a desktop shortcut, a file, a picture or a web address has one too (Open, Remove, Properties)
        if (it.pkg.startsWith("file:") || it.pkg.startsWith("url:") || it.pkg.startsWith("pulse:")) deskItemFor = it
        else actionFor = it
    }

    // the home screen is a desktop, not an app grid: the Windows looks show the desktop shortcuts, the others show no icons (the apps list holds every app); a setting brings the app grid back
    val desktop = look.id in WINDOWS_LOOKS
    // the ring takes the place of the panel at the foot; a bar at the top stays
    val panelShown = LauncherPrefs.dockShown && (look.taskbarTop || !RingBar.alone(look.id)) && !FloatBar.on(look.id)
    // Windows 10 / 11 have the Settings app, the older ones the Control Panel: each look shows its own of the two
    val newWin = look.id in setOf("win11", "win10", "win10black")
    val shortcuts = remember(desktop, LauncherPrefs.desktopOn, newWin) { if (desktop) desktopItems().filter { it.pkg in LauncherPrefs.desktopOn && !(newWin && it.pkg == "pulse:settings") && !(!newWin && it.pkg == "pulse:winsettings") } else emptyList() }
    val home = if (LauncherPrefs.homeApps || look.id.startsWith("winphone")) (homeVisible + linkItems).distinctBy { it.pkg } else if (desktop) shortcuts + linkItems else linkItems
    val grid = rememberLazyGridState()
    val pages = home.chunked(columns * PAGE_ROWS)
    val pager = rememberPagerState(pageCount = { pages.size.coerceAtLeast(1) })
    LaunchedEffect(LauncherSession.pageMove) {
        val d = LauncherSession.pageMove
        if (d != 0) { LauncherSession.pageMove = 0; pager.animateScrollToPage((pager.currentPage + d).coerceIn(0, (pager.pageCount - 1).coerceAtLeast(0))) }
    }
    LaunchedEffect(LauncherSession.homeTick) {
        if (LauncherSession.homeTick > 0) { grid.scrollToItem(0); pager.scrollToPage(0) }
    }

    look.Background(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            if (!look.id.startsWith("winphone") || LauncherPrefs.wpSideDock) look.SideDock(state, Modifier.fillMaxHeight())
        Column(Modifier.weight(1f).fillMaxHeight()) {
            if (LauncherPrefs.clock) ClockHeader(Modifier.fillMaxWidth())
            if (!((desktop || look.id in LINUX_LOOKS) && !LauncherPrefs.homeApps)) { if (LauncherPrefs.widgetPages) LauncherWidgetPages(Modifier.fillMaxWidth()) else LauncherWidgetStrip(Modifier.fillMaxWidth()) }
            // the taskbar: a long press opens its own menu (Task Manager, auto-hide, settings); hidden, a thin edge strip brings it back for a moment
            if (look.taskbarTop && panelShown) {
                val hide = (look.id in WINDOWS_LOOKS && LauncherPrefs.taskbarAutoHide || E17.hides(look.id)) && !LauncherSession.taskbarPeek && !LauncherSession.startOpen && !LauncherSession.clockOpen
                if (!hide) look.Taskbar(state, Modifier.fillMaxWidth().birdPlace("panel").height(look.taskbarHeight).then(if (look.id in WINDOWS_LOOKS) Modifier.homeLongPress { HomeSheetState.taskbar = true } else Modifier))
                else Box(Modifier.fillMaxWidth().height(14.dp).pointerInput(Unit) { detectTapGestures(onTap = { LauncherSession.taskbarPeek = true }, onLongPress = { HomeSheetState.taskbar = true }) }.pointerInput("drag") { detectVerticalDragGestures { _, d -> if (d > 4f) LauncherSession.taskbarPeek = true } })
            }
            // a long press on an empty part of the home opens the Settings / Widgets sheet
            // (a Linux desktop opens its own desktop menu there, and a swipe across it goes to the next workspace)
            val linuxDesk = look.id in LINUX_LOOKS && !LauncherPrefs.homeApps
            Box(Modifier.weight(1f).fillMaxWidth().homeLongPress { if (linuxDesk) LinuxDesk.deskMenu = true else HomeSheetState.sheet = true }.then(if (linuxDesk) Modifier.workspaceSwipe() else Modifier)) {
                if (desktop && !LauncherPrefs.homeApps) {
                    LabelScale { DesktopIcons(look, state, shortcuts + linkItems, iconDp, edge, open) }
                    // the clock gadget of the desktop, in the look's own style, top right
                    MovableDesktopClock(look.id)
                    DesktopWidgetLayer()
                }
                else if (look.id in LINUX_LOOKS && !LauncherPrefs.homeApps) {
                    // a Linux desktop: its icons down the left, and the widgets placed freely, moved and resized like on the Windows desktops
                    if (LauncherPrefs.lxOn("matrix", false) && !LauncherPrefs.lxOn("lite", false)) MatrixRain(distro(look.id).accent.takeIf { look.id != "kali" } ?: Color(0xFF00FF66))
                    DiscPlayer(look.id)
                    LabelScale { LinuxDesktopIcons(look, E17.icon(look.id, iconDp), linkItems, open) }
                    DesktopWidgetLayer()
                }
                else if (look.id == "winphone" && LauncherPrefs.phoneTiles) WinPhoneTiles(state, homeVisible, edge)
                else if (vertical) {
                    LazyVerticalGrid(GridCells.Fixed(columns), Modifier.fillMaxSize().padding(horizontal = maxOf(8.dp, edge), vertical = 8.dp), state = grid) {
                        items(home, key = { it.pkg }) { app ->
                            look.IconCell(app, iconDp, Modifier.fillMaxWidth().appTap(state, app) { open(app) })
                        }
                    }
                } else if (LauncherPrefs.homeApps || look.id.startsWith("winphone") || linkItems.isNotEmpty()) LabelScale { HomeGrid(look, state, (if (LauncherPrefs.homeApps || look.id.startsWith("winphone")) homeVisible + linkItems else linkItems).distinctBy { it.pkg }, columns, iconDp, edge, open) }
            }
            // the taskbar: a long press opens its own menu (Task Manager, auto-hide, settings); hidden, a thin edge strip brings it back for a moment
            if (!look.taskbarTop && panelShown) {
                val hide = (look.id in WINDOWS_LOOKS && LauncherPrefs.taskbarAutoHide || E17.hides(look.id)) && !LauncherSession.taskbarPeek && !LauncherSession.startOpen && !LauncherSession.clockOpen
                if (!hide) look.Taskbar(state, Modifier.fillMaxWidth().birdPlace("panel").height(look.taskbarHeight).then(if (look.id in WINDOWS_LOOKS) Modifier.homeLongPress { HomeSheetState.taskbar = true } else Modifier))
                else Box(Modifier.fillMaxWidth().height(14.dp).pointerInput(Unit) { detectTapGestures(onTap = { LauncherSession.taskbarPeek = true }, onLongPress = { HomeSheetState.taskbar = true }) }.pointerInput("drag") { detectVerticalDragGestures { _, d -> if (d < -4f) LauncherSession.taskbarPeek = true } })
            }
        }
        }
        // the bottom panel reaches the screen's bottom edge: the strip under the navigation bar is the panel's colour, not the wallpaper
        look.navFill?.takeIf { !look.taskbarTop && panelShown }?.let { fill ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                Box(Modifier.fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars).background(fill))
            }
        }
        // settings and (with the dock hidden) the apps list stay reachable from the home screen
        if (!LauncherSession.startOpen && (LauncherPrefs.topChips || !LauncherPrefs.dockShown)) Box(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = maxOf(8.dp, edge), vertical = 8.dp), contentAlignment = Alignment.TopEnd) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!LauncherPrefs.dockShown) { HomeChip("apps") { LauncherSession.startOpen = true }; Spacer(Modifier.width(8.dp)) }
                if (LauncherPrefs.topChips && !desktop) { HomeChip("processes") { openDesktopItem(ctx, "pulse:taskmgr", look.id) }; Spacer(Modifier.width(8.dp)) }
                if (LauncherPrefs.topChips) HomeChip("settings") { openLauncherSettings(ctx) }
            }
        }
        // the ring lies at the foot, under the windows: they pass in front of it, and one that fills the desktop has it to itself
        if (RingBar.on(look.id) && !deskCovered(look.id)) Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = if (panelShown && !look.taskbarTop) look.taskbarHeight else 0.dp), contentAlignment = Alignment.BottomCenter) { RingTaskbar(state, look.id, Modifier) }
        if (FloatBar.on(look.id) && !deskCovered(look.id)) Box(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) { FloatTaskbar(state, look.id) }
        val helperNote = Holo.on(look.id) && LauncherPrefs.lxOn("holo.note", false)
        androidx.compose.runtime.LaunchedEffect(helperNote) { HoloNote.show(ctx, helperNote) }
        if (Holo.on(look.id) && !deskCovered(look.id) && !FocusMode.on(look.id)) Box(Modifier.fillMaxSize().statusBarsPadding()) {
            HoloAssistant(state, look.id, Modifier.align(Alignment.Center))
            HoloMonitor(Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 40.dp))
            HoloKeys(look.id, Modifier.align(Alignment.CenterEnd).padding(end = 8.dp))
        }
        // focus: the key that starts it (with the voice helper or the living sky), and its still page
        if (FocusMode.on(look.id)) FocusLayer(state, look.id)
        else if ((Holo.on(look.id) || SkyLife.on() && look.id in LINUX_LOOKS) && !deskCovered(look.id)) Box(Modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.TopEnd) {
            val fctx = androidx.compose.ui.platform.LocalContext.current
            Box(Modifier.padding(top = 40.dp, end = 10.dp).size(38.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(0x99101A28)).clickable { FocusMode.set(fctx, true) }, contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon("target", Color.White, 20.dp) }
        }
        val pcUp = VirtualPc.cover() != null
        if (pcUp && linuxDockOn(look.id) && !LauncherSession.startOpen) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { KaliXfceDock(state, look.id, Modifier) }
        // the Linux looks open windows too (with their own decorations); a top bar (GNOME) keeps the windows under it
        if (desktop || (look.id in WINDOWED_LOOKS && LauncherPrefs.windowedApps)) Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(top = if (!desktop && panelShown && look.taskbarTop) look.taskbarHeight else 0.dp)) {
            DesktopWindowLayer(look.id, (if (panelShown && !look.taskbarTop) look.taskbarHeight else 0.dp) + linuxDockH(look.id))
        }
        // Kali Xfce's bottom dock stays over the windows, as an Xfce panel does
        if (!pcUp && linuxDockOn(look.id) && !LauncherSession.startOpen) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { KaliXfceDock(state, look.id, Modifier) }
        // the floating menu lies over the windows
        FloatMenuLayer(state, look.id)
        if (look.id in LINUX_LOOKS) LinuxDeskOverlays(look.id)
        // the Office Assistant keeps the old Windows desktops company, at the bottom right above the taskbar
        if (desktop && LauncherPrefs.clippy && look.id in setOf("win95", "xp")) {
            LaunchedEffect(Unit) { com.umutk.pulse.ClippyPrefs.load(ctx) }
            Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                com.umutk.pulse.ClippyView(Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = (if (panelShown && !look.taskbarTop) look.taskbarHeight else 0.dp) + 6.dp))
            }
        }
        if (desktop) ClockFlyout(look.id, if (panelShown && !look.taskbarTop) look.taskbarHeight else 0.dp, state)
        // Windows 10 Mobile looks: the action center comes down from the top edge
        if (look.id.startsWith("winphone")) Box(Modifier.fillMaxSize()) {
            ActionCenterHandle(Modifier.align(Alignment.TopStart))
            ActionCenterPanel()
        }
        // Windows looks: the menu sits above the taskbar, which is inside the navigation-bar inset
        // an app carried out of the drawer (the home's drag): the drawer stays composed so the finger's gesture goes on, but see-through and over nothing
        val drawerAlpha = Modifier.graphicsLayer { alpha = if (HomeDrag.drawerHidden) 0f else 1f }
        if (LauncherSession.startOpen && look.ownSearch) look.StartMenu(state, { LauncherSession.startOpen = false }, Modifier.fillMaxSize().then(drawerAlpha).navigationBarsPadding())
        else if (LauncherSession.startOpen) Column(Modifier.fillMaxSize().then(drawerAlpha).background(T.bg)) {
            Box(Modifier.statusBarsPadding()) { DrawerSearch(query) { query = it } }
            Box(Modifier.weight(1f).fillMaxWidth()) { look.StartMenu(state, { LauncherSession.startOpen = false }, Modifier.fillMaxSize()) }
        }
        // the Windows Phone glance page; "all apps" on it opens the apps list
        if (LauncherSession.feedOpen && look.id.startsWith("winphone")) WinPhoneFeed({ LauncherSession.feedOpen = false; LauncherSession.startOpen = true }) { LauncherSession.feedOpen = false }
        HomeSheet()
        FolderDialogs(apps, open) { actionFor = it }
        if (LauncherSession.searchOpen) QuickSearch(state) { LauncherSession.searchOpen = false }
        actionFor?.let { app -> AppActionDialog(app, autoDock) { actionFor = null } }
        ExtraActsDialog()
        deskItemFor?.let { app -> DesktopItemMenu(app, open) { deskItemFor = null } }
        HomeDragLayer(iconDp)
    }
}


/** The icon label size of the home screen (Settings > Home screen): only the text scale changes inside. */
@Composable
internal fun LabelScale(content: @Composable () -> Unit) {
    val d = androidx.compose.ui.platform.LocalDensity.current
    val k = LauncherPrefs.labelScale / 100f
    if (k == 1f) content()
    else androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, d.fontScale * k)) { content() }
}


/** A thing put on the home screen: its name, and the picture of the look's own icon set (a folder, a picture, a document) or the app itself. */
internal fun linkApp(link: String, apps: List<LaunchApp>): LaunchApp? {
    if (link.startsWith("app:")) return apps.firstOrNull { it.pkg == link.removePrefix("app:") }
    // a web address put on the home screen: its host is the name, the globe its picture
    if (link.startsWith("url:")) return LaunchApp(link.removePrefix("url:").removePrefix("https://").removePrefix("http://").removePrefix("www.").trimEnd('/').take(28), link, null, iconKey = "globe")
    val path = link.removePrefix("file:")
    val f = java.io.File(path)
    if (!f.exists()) return null
    val key = if (f.isDirectory) "folder" else if (f.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic")) "image" else "document"
    return LaunchApp(f.name.ifEmpty { path }, link, null, iconKey = key)
}

/** Opens a file with whatever handles it, a picture in the gallery, a folder in Pulse Files. */
internal fun openLink(ctx: Context, path: String, lookId: String = "") {
    val f = java.io.File(path)
    if (f.isDirectory) {
        com.umutk.pulse.features.ExNav.lastHere = f.path
        if (lookId in WINDOWED_LOOKS && LauncherPrefs.windowedApps) {
            DesktopWindows.open("page:filestabs", tr("File Explorer", "Dosya Gezgini"))
        } else {
            runCatching { ctx.startActivity(Intent().setClassName(ctx, "com.umutk.pulse.FilesActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    } else com.umutk.pulse.files.home.openFileWithSystem(ctx, f)
}

/** The small arrow in the corner of a shortcut on the Windows desktops (an app of the phone, not one of the desktop's own items), as Windows draws it. */
@Composable
private fun ShortcutArrow(app: LaunchApp, iconDp: Int, modifier: Modifier) {
    if (!LauncherPrefs.shortcutArrows || app.icon == null || app.pkg.startsWith("pulse:") || com.umutk.pulse.T.id !in setOf("win95", "xp", "win7", "win10", "win11")) return
    val s = (iconDp * .34f).coerceAtLeast(12f)
    Box(modifier.offset(x = (iconDp / 2f - s * .72f).dp, y = (iconDp - s * .72f).dp).size(s.dp).background(Color.White).border(.5.dp, Color(0xFF7A7A7A)), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.size((s * .78f).dp)) {
            val w = size.width
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * .18f, w * .92f); cubicTo(w * .18f, w * .45f, w * .42f, w * .34f, w * .62f, w * .34f)
                lineTo(w * .62f, w * .14f); lineTo(w * .95f, w * .46f); lineTo(w * .62f, w * .78f); lineTo(w * .62f, w * .58f)
                cubicTo(w * .45f, w * .58f, w * .3f, w * .66f, w * .18f, w * .92f); close()
            }
            drawPath(p, Color(0xFF1E5BC6))
        }
    }
}


/** The extra apps of Pulse that have a page which can sit in a window of the desktop: the entry's alias and its page. (Calendar, Contacts and YTXTube keep to their own screens: each has its own look or its own process.) */
private val EXTRA_ROUTES = mapOf(
    "FilesLauncher" to "page:filestabs", "PhotosLauncher" to "win:gallery", "HealthLauncher" to "health", "CodeLauncher" to "code", "CalculatorLauncher" to "calculator",
    "PhotoCraftLauncher" to "studio:photo", "FilmCraftLauncher" to "studio:film", "SoundCraftLauncher" to "studio:sound", "StudioLauncher" to "studio", "MusicLauncher" to "music", "VideoLauncher" to "video", "WhiteNoiseLauncher" to "whitenoise", "VoiceLauncher" to "voice", "NotesLauncher" to "notes", "WeatherLauncher" to "weather",
    "MessagesLauncher" to "messages", "ScreenRecLauncher" to "screenrec", "NotifHistLauncher" to "notifhist", "BrowserLauncher" to "browser", "OfficeLauncher" to "office",
    "GameHubLauncher" to "gamehub", "LocalSendLauncher" to "localsend", "KeyboardLauncher" to "keyboard", "PaintLauncher" to "paint", "EbookLauncher" to "ebook",
    "UcuzBulLauncher" to "ucuzbul", "RotaBulLauncher" to "rotabul", "RoutineLauncher" to "routines", "TtLiteLauncher" to "ttlite", "TcMiniLauncher" to "tcmini",
    "TempMailLauncher" to "tempmail", "ClockLauncher" to "clock", "AiLauncher" to "ai", "CameraLauncher" to "camera", "MapsLauncher" to "maps",
)
