package com.umutk.pulse

import androidx.compose.ui.graphics.toArgb
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.core.content.IntentCompat
import java.io.File
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.IntSize
import com.umutk.pulse.features.Backdrop
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.umutk.pulse.features.Downloads
import com.umutk.pulse.features.Installer
import com.umutk.pulse.features.InstallState
import com.umutk.pulse.features.InstallWindow
import com.umutk.pulse.ui.MaxWidthBox

/** Saved choices. */
object Cfg {
    var interval by mutableLongStateOf(1000L)
    var confirmKill by mutableStateOf(true)

    private fun sp(c: Context) = ownPrefs(c, "pulse_settings")

    fun load(c: Context) {
        // a service (an overlay, the app lock) that loads the settings leaves the look of the app on the screen alone
        if (c !is android.app.Activity && LookKeeper.taken) return
        val p = sp(c)
        Look.theme = Themes.firstOrNull { it.id == p.getString("theme", "amoled") } ?: Themes[0]
        Look.accentIdx = p.getInt("accent2", -1)
        Look.mode = p.getString("mode", "system") ?: "system"
        Look.effect = p.getString("effect", "mica") ?: "mica"
        Look.winIconLine = p.getBoolean("winIconLine", false)
        Look.winIconColor = p.getBoolean("winIconColor", false)
        IconStyle.load(p)
        Look.windowTheme = p.getString("windowTheme", "win") ?: "win"
        Look.blurDp = p.getFloat("blurDp2", 8f); Look.blurTint = p.getFloat("blurTint2", .1f)
        Look.seeThrough = p.getBoolean("seeThrough", false)
        Look.dynamic = p.getBoolean("dynamic", true); Look.corner = p.getString("corner", "medium") ?: "medium"
        interval = p.getLong("interval", 1000L); Sampler.interval = interval
        confirmKill = p.getBoolean("confirm", true)
    }
    // the widget redraw renders every placed widget (skin bitmaps), so it runs off the main thread: the look switch itself stays instant
    fun setTheme(c: Context, id: String) { Look.theme = Themes.first { it.id == id }; sp(c).edit().putString("theme", id).apply(); val app = c.applicationContext; Thread { com.umutk.pulse.widgets.WidgetData.refreshNow(app) }.start() }
    fun setMode(c: Context, v: String) { Look.mode = v; sp(c).edit().putString("mode", v).apply() }
    fun setEffect(c: Context, v: String) { Look.effect = v; sp(c).edit().putString("effect", v).apply() }
    fun setWinIconLine(c: Context, v: Boolean) { Look.winIconLine = v; sp(c).edit().putBoolean("winIconLine", v).apply() }
    fun setIconStyle(c: Context, cat: IconCat, v: String) { IconStyle.map[cat.id] = v; sp(c).edit().putString("icon_${cat.id}", v).apply() }
    fun setWinIconColor(c: Context, v: Boolean) { Look.winIconColor = v; sp(c).edit().putBoolean("winIconColor", v).apply() }
    fun setBlur(c: Context) { sp(c).edit().putFloat("blurDp2", Look.blurDp).putFloat("blurTint2", Look.blurTint).apply() }
    fun setWindowTheme(c: Context, v: String) { Look.windowTheme = v; sp(c).edit().putString("windowTheme", v).apply() }
    fun setAccent(c: Context, i: Int) { Look.accentIdx = i; sp(c).edit().putInt("accent2", i).apply(); com.umutk.pulse.widgets.WidgetData.refreshNow(c) }
    fun setInterval(c: Context, v: Long) { interval = v; Sampler.interval = v; sp(c).edit().putLong("interval", v).apply() }
    fun setConfirm(c: Context, v: Boolean) { confirmKill = v; sp(c).edit().putBoolean("confirm", v).apply() }
    fun setDynamic(c: Context, v: Boolean) { Look.dynamic = v; sp(c).edit().putBoolean("dynamic", v).apply(); com.umutk.pulse.widgets.WidgetData.refreshNow(c) }
    /** The wallpaper behind the Material looks: on, the phone wallpaper becomes the backdrop (when no picture is chosen) and the background goes see-through. */
    fun setSeeThrough(c: Context, v: Boolean) {
        Look.seeThrough = v; sp(c).edit().putBoolean("seeThrough", v).apply()
        if (v && com.umutk.pulse.features.Backdrop.mode == "off") Thread { com.umutk.pulse.features.Backdrop.set(c.applicationContext, "phone") }.start()
    }
    fun setCorner(c: Context, v: String) { Look.corner = v; sp(c).edit().putString("corner", v).apply() }
    /** True when the shared Look is not Pulse's own saved look (an extra app in the same process wrote its look after Pulse came back). */
    fun differs(c: Context): Boolean {
        val p = sp(c)
        return Look.theme.id != (Themes.firstOrNull { it.id == p.getString("theme", "amoled") } ?: Themes[0]).id ||
            Look.mode != (p.getString("mode", "system") ?: "system") || Look.windowTheme != (p.getString("windowTheme", "win") ?: "win") ||
            Look.accentIdx != p.getInt("accent2", -1) || Look.dynamic != p.getBoolean("dynamic", true)
    }
}

open class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { com.umutk.pulse.features.PortalLogin.watch(this) }
        // Pulse Files as every app's file picker: on by default with root (Files settings turns it off)
        if (BuildConfig.ROOT_ALLOWED) com.umutk.pulse.features.PickerTakeover.autoOnce(this)
        com.umutk.pulse.features.PickerTakeover.cover(this)
        if (com.umutk.pulse.StandaloneSetup.gate(this)) return
        // the system's own start screen stays until Pulse has composed its first frame (up to 2.5 s): the first draw waits, so there is no blank window in between
        if (this !is FilesActivity) run {
            val t0 = android.os.SystemClock.uptimeMillis()
            val content = findViewById<android.view.View>(android.R.id.content)
            content.viewTreeObserver.addOnPreDrawListener(object : android.view.ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    if (!MainReady.ready && android.os.SystemClock.uptimeMillis() - t0 < 2500L) return false
                    content.viewTreeObserver.removeOnPreDrawListener(this)
                    return true
                }
            })
        }
        Cfg.load(this); Opt.load(this); ToolPlace.attach(this); Downloads.load(this); Installer.load(this); SplashPic.load(this); com.umutk.pulse.features.GlassPrefs.load(this); Thread { com.umutk.pulse.features.Backdrop.load(this) }.start(); com.umutk.pulse.features.initThemeWall(this); Shell.watchShizuku()
        com.umutk.pulse.extras.messages.MsgNotifier.forgetOldShortcuts(this)
        // installer copies from an earlier run are dead weight: a fresh start clears them (a restored instance keeps its window)
        if (savedInstanceState == null && this !is FilesActivity) com.umutk.pulse.features.AppsSearch.clear() // removed from recents and opened again
        if (savedInstanceState == null) com.umutk.pulse.extras.store.StoreInstaller.sweep(this)
        disableExtraAppsOnFreshInstall(this)
        com.umutk.pulse.extras.store.LauncherGlass.startOnce(this) // a tablet's home-screen icons become glass, once
        // a force-stopped Pulse Keyboard is set back as the default when Pulse opens (root or Shizuku)
        Thread { runCatching { com.umutk.pulse.extras.keyboard.KeyboardDefault.restore(applicationContext) } }.start()
        Watchdog.sync(this)
        // coming back to a process Android restarted: the saved page and scroll are restored, so the opening screen is not played again
        // a fresh start plays the opening screen again, even when the process was still alive (back out, then open)
        SplashGate.splashed = savedInstanceState != null || this is FilesActivity // the standalone Files app has no opening screen
        WindowCompat.setDecorFitsSystemWindows(window, false)
        beforeContent()
        setContent { if (this is FilesActivity) FilesRoot() else if (BuildConfig.APP_CORE) Root() }
        if (savedInstanceState == null) handleShare(intent)
    }

    /** Runs before the first composition: a subclass sets its own look and window colour here. */
    protected open fun beforeContent() {}

    override fun onStart() { super.onStart(); if (this !is FilesActivity) { Cfg.load(this); Opt.load(this) } }

    // the standalone tools in Pulse's own process (ExtraToolActivity) write the global Look.resolved while they are in front
    private var pulseResolved: PTheme? = null
    override fun onPause() { super.onPause(); pulseResolved = Look.resolved; Thread { runCatching { AutoBackup.maybeRun(applicationContext) } }.start() }

    /** True once this activity has been on screen: a tile long press that only resets the counter then leaves it open. */
    private var resumedOnce = false

    override fun onResume() {
        super.onResume()
        // downloads that stopped after their tries go on now that Pulse is open (when there is internet)
        if (this !is FilesActivity) runCatching { com.umutk.pulse.features.Downloads.wakeParked(this) }
        resumedOnce = true
        // Pulse always comes back in its own saved look (Files, same process, swaps colours / language in while it is open)
        if (this !is FilesActivity) { Cfg.load(this); Opt.load(this) }
        // the look is worked out again from Pulse's own saved choices (a look kept from before the pause could be another app's, or out of date,
        // and drew a dark grey sheet over the Windows 11 glass until a setting was changed): LookHost recomposes on the tick and writes it
        LookTick.n++
        if (this !is FilesActivity) window.decorView.postDelayed({ if (!isFinishing) LookTick.n++ }, 450L)
        // every app keeps its own look: an extra app in Pulse's process that wrote its look late (while it was closing) is undone here, so Pulse never stays in another app's look
        if (this !is FilesActivity) for (d in longArrayOf(900L, 2000L, 4500L)) window.decorView.postDelayed({
            if (!isFinishing && lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) && Cfg.differs(this)) { Cfg.load(this); Opt.load(this); LookTick.n++ }
        }, d)
        // another launcher is the home app now: the wallpaper the phone had before Pulse comes back
        if (this !is FilesActivity) com.umutk.pulse.extras.launcher.PhoneWall.restoreIfLeft(this)
        // privileged pm calls: once per process, queued behind the start-up so they never land on top of an opening app
        if (this !is FilesActivity) { val a = applicationContext; com.umutk.pulse.features.StartupQueue.laterOnce("unhide") { com.umutk.pulse.extras.gamehub.unhideTools(a, wait = true) } }
        // Folder tree and File types read the same walk of the storage: start it at launch so they open with the numbers ready
        com.umutk.pulse.features.StorageScan.dir = filesDir
        // Folder tree and File types still ask for it themselves when opened sooner
        if (com.umutk.pulse.Compat.isStorageManager()) com.umutk.pulse.features.StartupQueue.laterOnce("storage-scan") { com.umutk.pulse.features.StorageScan.ensure(android.os.Environment.getExternalStorageDirectory()) }
        Shell.refreshShizuku()
        // with root the permissions Pulse needs (notifications first) are granted by Pulse itself, once root is known
        val app = applicationContext
        Thread {
            if (Shell.root != true) Shell.detectRoot()
            SelfGrant.run(app)
            // the per-app internet cuts (iptables) are gone after a restart of the phone: set again once root is known
            runCatching { com.umutk.pulse.features.NetPolicy.reapplyOnce(app) }
            // no root: the notification permission is asked once (Android 13+), so the progress notifications can show
            val sp = getSharedPreferences("p", MODE_PRIVATE)
            if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED && !sp.getBoolean("asked_notif", false)) {
                sp.edit().putBoolean("asked_notif", true).apply()
                runOnUiThread { runCatching { requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 71) } }
            }
        }.start()
    }

    // no sound plays on these screens: volume up opens the left panel, volume down the ⋮ menu, and the system volume stays untouched
    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        // a physical keyboard: Esc, or Alt + Left, is Back in every screen
        if (keyCode == android.view.KeyEvent.KEYCODE_ESCAPE || (keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT && event?.isAltPressed == true)) { onBackPressedDispatcher.onBackPressed(); return true }
        // something is playing: the volume keys are the volume keys (they only open the panels when it is quiet)
        if ((keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP || keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN) && mediaPlaying()) return super.onKeyDown(keyCode, event)
        if (keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP || keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN) {
            if ((event?.repeatCount ?: 0) == 0) { if (keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP) ChromeKeys.leftTick++ else ChromeKeys.moreTick++ }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
    override fun onKeyUp(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        if ((keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP || keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN) && !mediaPlaying()) return true
        return super.onKeyUp(keyCode, event)
    }
    /** True while any app (this one too) is playing sound on the media stream. */
    protected fun mediaPlaying() = MediaNow.playing(this)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShare(intent)
    }

    /** Starts the last track again: the queue still in the player if there is one, else the saved file. */
    private fun resumeLastPlayed() {
        val last = com.umutk.pulse.extras.watchdog.QuickTileContract.load(this) ?: return
        val engine = com.umutk.pulse.extras.music.MusicPlayerEngine.get(this)
        if (engine.player.mediaItemCount > 0) engine.play()
        else if (last.kind == com.umutk.pulse.extras.watchdog.QuickTileContract.Kind.TRACK && last.ref.isNotEmpty())
            engine.playQueue(listOf(com.umutk.pulse.extras.music.Track(last.ref, last.name)))
    }

    /** Copies an APK from another app to the cache off the main thread, then the install window shows it. */
    private fun handleApk(uri: Uri) {
        Thread {
            val f = File(cacheDir, "open/open.apk").apply { parentFile?.mkdirs() }
            try { contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { i.copyTo(it) } } ?: throw java.io.IOException("no content") }
            catch (e: Exception) { runOnUiThread { Toast.makeText(this, "Could not read the APK: ${e.message ?: e.javaClass.simpleName}", Toast.LENGTH_LONG).show() }; return@Thread }
            runOnUiThread { InstallState.file = f }
        }.start()
    }

    /** A link shared from another app (browser "Share") starts a download right away. */
    private fun handleShare(i: Intent?) {
        // Pulse Files (own launcher entry and task) always opens on the Files page
        if (this is FilesActivity) { com.umutk.pulse.features.FilesLaunch.full = true; return }
        // Quick panel "last played" tile
        if (i?.action == com.umutk.pulse.extras.watchdog.QuickTileContract.ACTION_RESUME) { resumeLastPlayed(); return }
        i?.getStringExtra("start")?.let { com.umutk.pulse.widgets.WidgetOpen.page = it }
        // YTXTube's "Series and movies" card: the downloads page with the Series and movies page open
        // YTXTube's Downloads page, "All downloads": the downloads page of Pulse
        if (i?.getBooleanExtra("downloads", false) == true) com.umutk.pulse.features.Downloads.wanted = true
        if (i?.getBooleanExtra("series", false) == true) { com.umutk.pulse.features.Downloads.wanted = true; com.umutk.pulse.features.SeasonDl.pageOpen = true }
        // a long-pressed Quick Settings tile: open the page of that tile instead of the app info screen
        if (i?.action == android.service.quicksettings.TileService.ACTION_QS_TILE_PREFERENCES)
            IntentCompat.getParcelableExtra(i, Intent.EXTRA_COMPONENT_NAME, android.content.ComponentName::class.java)?.let {
                // long press on the counter tile: back to nought, nothing opens
                if (it.className.endsWith(".CounterTile")) {
                    com.umutk.pulse.features.FunTools.setCount(this, 0)
                    runCatching { android.service.quicksettings.TileService.requestListeningState(this, it) }
                    // the system folded the panel up to open this: it is opened again, so the reset tile stays in view and Back does not leave it
                    com.umutk.pulse.features.FunTools.reopenQuickPanel(this)
                    // Pulse already open (a new intent on the running page) stays as it was; a start made only for this closes again
                    if (!resumedOnce) finish()
                    return
                }
                // long press on the rotation tile: Off, the system's own rotation setting back, nothing opens
                if (it.className.endsWith(".RotationTile")) {
                    com.umutk.pulse.features.TileActions.turnOff(this)
                    runCatching { android.service.quicksettings.TileService.requestListeningState(this, it) }
                    com.umutk.pulse.features.FunTools.reopenQuickPanel(this)
                    if (!resumedOnce) finish()
                    return
                }
                if (it.className.endsWith("ScreenRecTile")) {
                    // long press on the screenshot / record tile: the video recorder
                    startActivity(Intent(this, com.umutk.pulse.extras.screenrec.ScreenRecActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    finish(); return
                }
                com.umutk.pulse.widgets.WidgetOpen.page = tilePage(it.className)
            }
        // Pulse chosen as the file manager: a folder VIEW opens Files full screen
        if (i?.action == Intent.ACTION_VIEW && (i.type == "resource/folder" || i.type == "vnd.android.document/directory")) {
            com.umutk.pulse.features.FilesLaunch.full = true; com.umutk.pulse.widgets.WidgetOpen.page = "files"; return
        }
        if (i?.getBooleanExtra("downloads", false) == true) { Downloads.wanted = true; return }
        if (i?.type == "application/vnd.android.package-archive" && (BuildConfig.APK_INSTALL && !BuildConfig.SAFE)) {
            val uri = IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri::class.java)
            if (uri != null) handleApk(uri)
            return
        }
        if (i?.action != Intent.ACTION_SEND || i.type != "text/plain") return
        val url = Regex("https?://\\S+").find(i.getStringExtra(Intent.EXTRA_TEXT).orEmpty())?.value ?: return
        Downloads.add(this, url)
        Downloads.wanted = true
    }
}

/** The Material looks follow the system dark mode, the wallpaper colours (Android 12+, when Material You is on), the chosen accent and corner size. */
@Composable
fun effective(t: PTheme): PTheme {
    val sysDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = when (Look.mode) { "dark" -> true; "light" -> false; else -> sysDark }
    if (t.id == "mica2" || t.id == "acrylic2") return glassTwin(t, dark)
    if (!t.material) return if (dark) darkTwin(t) ?: t else if (t.id == "win11") lightTwin(t) else t
    if (t.id == "oneui" || t.id == "coloros") {
        val one = t.id == "oneui"
        return if (!dark) PTheme(t.id, t.name, false, t.bg, t.panel, t.text, t.sub, t.accent, t.line, t.radius, material = true, glassA = t.glassA)
        else if (one) PTheme(t.id, t.name, true, Color(0xFF000000), Color(0xFF161618), Color(0xFFF2F2F2), Color(0xFF9A9AA0), t.accent, Color(0xFF262628), t.radius, material = true, glassA = t.glassA)
        else PTheme(t.id, t.name, true, Color(0xFF0B1210), Color(0xFF16211D), Color(0xFFEEF6F1), Color(0xFF8FA79B), Color(0xFF2EDC8E), Color(0xFF24342D), t.radius, material = true, glassA = t.glassA)
    }
    val amoled = t.id == "amoled"
    val dynamic = materialYou(t, dark)
    // AMOLED is white until a swatch is picked (the picked one then applies on every page). Material: a picked swatch wins (the colours stay the person's to set), then the wallpaper's
    // colour (Material You, when turned on), then one accent: white on black, black on light; never two accents at once.
    val accent = when {
        Look.matIdx >= 0 -> MaterialAccents.getOrNull(Look.matIdx) ?: MaterialDefaultAccent
        amoled -> Color.White
        dynamic != null -> dynamic.primary
        t.id == "material" -> if (dark) MaterialDefaultAccent else Color(0xFF111111)
        else -> t.accent
    }
    val r = Look.cornerDp
    return materialTheme(t, dark, dynamic, amoled, accent, r).let { m ->
        // see-through: the page background is a thin veil over the wallpaper, the cards a stronger one (text stays readable)
        if (!Look.seeThrough || com.umutk.pulse.features.Backdrop.image == null) m
        else PTheme(m.id, m.name, m.dark, m.bg.copy(alpha = if (m.dark) .45f else .55f), m.panel.copy(alpha = if (m.dark) .72f else .8f), m.text, m.sub, m.accent, m.line, m.radius, material = true, glassA = m.glassA)
    }
}

private fun materialTheme(t: PTheme, dark: Boolean, dynamic: androidx.compose.material3.ColorScheme?, amoled: Boolean, accent: Color, r: androidx.compose.ui.unit.Dp): PTheme {
    return when {
        dynamic != null -> PTheme(t.id, t.name, dark, if (dark) Color.Black else dynamic.surface, dynamic.surfaceContainer,
            dynamic.onBackground, dynamic.onSurfaceVariant, accent, dynamic.outlineVariant, r, material = true, glassA = t.glassA)
        amoled -> PTheme(t.id, t.name, true, t.bg, t.panel, t.text, t.sub, accent, t.line, r, material = true, glassA = t.glassA)
        // Material You off: AMOLED black with the one accent like the other looks, light when the phone (or the Light choice) is light; neutral greys, no lilac
        dark -> PTheme(t.id, t.name, true, Color(0xFF000000), Color(0xFF111111), Color(0xFFF2F2F2), Color(0xFF9E9E9E), accent, Color(0xFF262626), r, material = true, glassA = t.glassA)
        else -> PTheme(t.id, t.name, false, t.bg, t.panel, t.text, t.sub, accent, t.line, r, material = true, glassA = t.glassA)
    }
}

/** Material You's scheme from the wallpaper (Android 12+), when it is on and the look is Material; null otherwise. */
@Composable
fun materialYou(t: PTheme, dark: Boolean): androidx.compose.material3.ColorScheme? =
    if (t.material && t.id == "material" && Look.dynamic && android.os.Build.VERSION.SDK_INT >= 31) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    } else null

/** The opening screen plays once per start of the app: not on a look change, not when the app comes back from the background. */
object MainReady { @Volatile var ready = false }
object SplashGate { var splashed by mutableStateOf(false); var soundDone = false }

class Pg(val id: String, val label: String, val icon: String)

/** Pages that are opened from one place only (Device > Overview > Security), not from the side menu or the settings lists. */
val SecurityOnly = setOf("history")

val Pages = listOf(
    Pg("processes", "Processes", "processes"),
    Pg("performance", "Performance", "performance"),
    Pg("history", "App history", "history"),
    Pg("startup", "Startup apps", "startup"),
    Pg("details", "Details", "details"),
    Pg("services", "Services", "services"),
    Pg("apps", "Apps", "apps"),
    Pg("downloads", "Downloads", "download"),
    Pg("files", "Files", "folder"),
    Pg("office", "Office", "office"),
    Pg("recycle", "Recycle bin", "recycle"),
    Pg("device", "Device", "phone"),
    Pg("health", "Health", "heart"),
    Pg("terminal", "Terminal", "run"),
)
// the built-in pages (Settings > Pages) plus the optional tools placed on the side (Settings > Tool places)
private val visible get() = Pages.filter { it.id !in Opt.hidden && it.id !in SecurityOnly && (it.id != "recycle" || Opt.recycle) } + ToolPlace.sidePages() + AppPlace.sidePages()
private val SettingsPg = Pg("settings", "Settings", "settings")

@Composable
private fun Root() = LookHost(transparent = FilesGlass.on) { th ->
    LaunchedEffect(Unit) { MainReady.ready = true }
    // Windows 11 with a picture chosen: the app background is see-through and the picture shows behind everything
    // Windows 11 with the whole-app scope: the picture is the app background, blurred and tinted blue; the panels sit on top
    val pic = if (th.id == "win11" && com.umutk.pulse.features.Backdrop.mode != "off") com.umutk.pulse.features.Backdrop.image else null
    // landscape notch / cutout: the shells pad the top and bottom bars only, so the sides are kept clear here
    // the strip the cut-out padding leaves (at the top upright, at the side turned) is the page's own colour, not the window's: it read as a separate band
    val strip = if (pic == null && !FilesGlass.on) th.bg else null
    Surface(Modifier.fillMaxSize().drawBehind { strip?.let { drawRect(it) } }.displayCutoutPadding(), color = if (pic != null || FilesGlass.on) androidx.compose.ui.graphics.Color.Transparent else th.bg) {
        if (pic != null) {
            // drawn with the crop from the background editor (position and zoom)
            // the blurred copy is rendered once (off the main thread) when the choice changes; here it is only drawn
            com.umutk.pulse.features.BackdropLayer(pic, th.bg)
        }
        val wctx = androidx.compose.ui.platform.LocalContext.current
        com.umutk.pulse.TabletLayout.load(wctx)
        // the welcome shows on the first start and again after every update (its "What's new" card is the update notes)
        var setupDone by remember { mutableStateOf(wctx.getSharedPreferences("p", android.content.Context.MODE_PRIVATE).getBoolean("setup_done", false)) }
        var welcomed by remember { mutableStateOf(wctx.getSharedPreferences("p", android.content.Context.MODE_PRIVATE).let { it.getBoolean("welcomed", false) && it.getString("seen_version", "") == com.umutk.pulse.appVersionName(wctx) }) }
        // the open page lives here, not in App: App is remounted when the theme changes dark/light, and that must not close the page
        var appPage by rememberSaveable { mutableStateOf(if (wctx is FilesActivity) "files" else if (Opt.startPage in Pages.map { it.id }) Opt.startPage else "processes") }
        var appSub by rememberSaveable { mutableStateOf("") }
        // every page / tool change (store included) re-reads Pulse's own look: an extra app's apply() may have replaced the process-wide Look while Pulse was open
        val restoreLook = { Cfg.load(wctx); Opt.load(wctx) }
        // the look's sign-in screen only when the setting is on, otherwise the Pulse splash
        // the opening animation can be switched off in Settings: Pulse then opens straight to its first page
        // the look's start-up sound, once per start of the app and only when the option is on
        androidx.compose.runtime.LaunchedEffect(Unit) {
            if (Opt.startSound && !SplashGate.soundDone && wctx !is FilesActivity && th.id in loginLooks) { SplashGate.soundDone = true; com.umutk.pulse.extras.launcher.LauncherSounds.play(wctx, th.id) }
        }
        // the setup (terms, root and Shizuku) comes first, once; the Files app has none of it
        if (!setupDone && wctx !is FilesActivity) SetupScreen { setupDone = true }
        else if (!SplashGate.splashed && wctx !is FilesActivity && Opt.splash) { if (Opt.signIn && th.id in loginLooks) LoginScreen(th) { SplashGate.splashed = true } else Splash(th) { SplashGate.splashed = true } }
        // the full welcome only on the very first start; after an update just what is new (no permissions or setup again)
        // Files is an app of its own: it never shows Pulse's welcome or what is new (it flashed behind the explorer as it opened)
        else if (!welcomed && wctx !is FilesActivity) { if (wctx.getSharedPreferences("p", android.content.Context.MODE_PRIVATE).getBoolean("welcomed", false)) WhatsNew { welcomed = true } else Welcome { welcomed = true } }
        else key(th.dark) {
            // tablets and landscape: the pages are phone lists, so on a wide screen they keep a readable width in the middle instead of stretching edge to edge
            val cfgW = androidx.compose.ui.platform.LocalConfiguration.current
            // the minimal tablet mode: on a tablet (smallest side 600 dp or more) everything is drawn a fifth bigger, and the page keeps its readable width in the middle
            val tablet = cfgW.smallestScreenWidthDp >= 600
            val dens0 = androidx.compose.ui.platform.LocalDensity.current
            val zoom = if (tablet) 1.2f else 1f
            val wdp = (cfgW.screenWidthDp / zoom).toInt()
            // the ad banner sits at the bottom of the pages (play build only); the pages keep clear of it
            // the native ad: a small, see-through card at the very bottom of the home page (play build only); the page keeps clear of it
            val adPad = if (com.umutk.pulse.ads.PulseAds.ENABLED && !com.umutk.pulse.ads.PulseAds.off(wctx)) 78.dp else 0.dp
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(dens0.density * zoom, dens0.fontScale)) {
                // the tablet layout (Settings > General): centred, left, right, or the full width of the screen
                val tabletMode = com.umutk.pulse.TabletLayout.mode
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize(), contentAlignment = when (tabletMode) {
                    "left" -> androidx.compose.ui.Alignment.TopStart
                    "right" -> androidx.compose.ui.Alignment.TopEnd
                    else -> androidx.compose.ui.Alignment.TopCenter
                }) {
                    androidx.compose.foundation.layout.Box((if (wdp > 900 && tabletMode != "full") Modifier.widthIn(max = 900.dp).fillMaxHeight() else Modifier.fillMaxSize()).padding(bottom = adPad)) {
                        App(appPage, { restoreLook(); appPage = it }, appSub, { restoreLook(); appSub = it })
                    }
                    // the ad strip at the foot of every page (play build): see-through, with its own transparency button on top
                    if (com.umutk.pulse.ads.PulseAds.ENABLED && !com.umutk.pulse.ads.PulseAds.off(wctx)) {
                        androidx.compose.foundation.layout.Box(Modifier.align(androidx.compose.ui.Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                            androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().graphicsLayer { alpha = com.umutk.pulse.ads.AdBar.alpha }) {
                                com.umutk.pulse.ads.PulseAds.NativeCard(
                                    Modifier.fillMaxWidth(),
                                    bg = androidx.compose.ui.graphics.Color.Black.copy(alpha = .6f),
                                    text = androidx.compose.ui.graphics.Color.White,
                                    sub = androidx.compose.ui.graphics.Color.White.copy(alpha = .7f),
                                    accent = androidx.compose.ui.graphics.Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
        // after a crash: the offer to send a bug report; in the lite build: the old Pulse AI models, once
        if (SplashGate.splashed && welcomed && wctx !is FilesActivity) { CrashReportPrompt(); LiteModelsPrompt() }
        // the GitHub update window only in the foss build: the play build gets its updates from Google Play
        if (SplashGate.splashed && welcomed && wctx !is FilesActivity && (BuildConfig.APK_INSTALL && !BuildConfig.SAFE)) UpdatePrompt()
    }
}

/** One rule for the extra apps (Files, Photos, Calendar, Contacts): apply the app's own look + window colour on every start / resume, give Pulse its own back on stop. */
object AppLookGuard {
    /** The window that came up last in this process (Pulse, Circle to Search, Good Lock, Calendar ...): it put its own look on the shared Look. */
    private var top: java.lang.ref.WeakReference<android.app.Activity>? = null
    fun started(a: android.app.Activity) { top = java.lang.ref.WeakReference(a) }
    fun enter(apply: () -> Unit, paint: () -> Unit) { apply(); paint() }
    /** True when a window of Pulse's own stands visibly behind [a], a window one sees through: the shared look is that window's then and must stay as it is. */
    fun behind(a: android.app.Activity): Boolean { val t = top?.get() ?: return false
        return t !== a && !t.isFinishing && !t.isDestroyed && (t as? androidx.lifecycle.LifecycleOwner)?.lifecycle?.currentState?.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED) == true }
    /**
     * Gives Pulse its own look back when an app's window goes away. Only the window that came up last may do that: when another app of Pulse came
     * up after it (Circle to Search opened from Good Lock, Calendar from Contacts ...), that app already has its own look on, and putting Pulse's
     * look (with Pulse's accent) over it is what turned one app into another's theme.
     */
    fun leave(c: Context) {
        val now = top?.get()
        if (c is android.app.Activity && now != null && now !== c && !now.isFinishing && !now.isDestroyed && now !is MainActivity) return
        Cfg.load(c); Opt.load(c)
        // the look the last window resolved for itself (Material You colours, a dark twin) is not Pulse's: Pulse's window resolves its own again
        Look.resolved = null
        LookTick.n++
    }
}

/** The standalone Files app: only the Files page (and its settings) under the Files look, no Pulse shell, splash or pages. */
@Composable
private fun FilesRoot() = LookHost(transparent = FilesGlass.on) { th ->
    val ctx = androidx.compose.ui.platform.LocalContext.current as FilesActivity
    var sub by rememberSaveable { mutableStateOf("") }
    val back: () -> Unit = { InnerBack.steps.lastOrNull()?.invoke() ?: if (sub.isNotEmpty()) sub = "" else ctx.finish() }
    androidx.activity.compose.BackHandler { back() }
    // Windows 11: the picture chosen in Pulse's own backdrop setting is drawn behind the Files window (same as the Pulse app)
    val pic = if (th.id == "win11" && com.umutk.pulse.features.Backdrop.mode != "off") com.umutk.pulse.features.Backdrop.image else null
    // sideways the strip beside the camera is plain black (the page's colour, a blue one included, stops at the cut-out); upright the strip at the top is the
    // page's own colour (pure black in a dark Material look, as the page), never a band of its own; the glass looks keep it see-through
    val land = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val camStrip = if (pic != null || FilesGlass.on) null
        else if (land || (th.material && th.dark)) androidx.compose.ui.graphics.Color.Black else th.bg
    Surface(Modifier.fillMaxSize().drawBehind { camStrip?.let { drawRect(it) } }.displayCutoutPadding(), color = if (pic != null || FilesGlass.on) androidx.compose.ui.graphics.Color.Transparent else th.bg) {
        if (pic != null) {
            com.umutk.pulse.features.BackdropLayer(pic, th.bg)
        }
        androidx.compose.runtime.CompositionLocalProvider(LocalOpenTool provides { sub = it }) {
            // below the status bar and the clock, so the back arrow and title stay reachable
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clickable { back() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
                    if (sub.isEmpty()) Text("Files", color = T.text, fontSize = 17.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 4.dp))
                }
                Box(Modifier.weight(1f)) { if (sub.isNotEmpty()) SubScreen(sub) { sub = "" } else com.umutk.pulse.features.FilesPage() }
            }
            // the Office Assistant keeps the old Windows looks company in Files too (as in Office and on the desktop)
            if (com.umutk.pulse.features.FilesLook.theme in setOf("win95", "xp")) {
                androidx.compose.runtime.LaunchedEffect(Unit) { ClippyPrefs.load(ctx) }
                if (ClippyPrefs.on) Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                    ClippyView(Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 6.dp))
                }
            }
            com.umutk.pulse.features.FilesInstall.file?.let { f ->
                com.umutk.pulse.features.InstallWindow(f, com.umutk.pulse.features.FilesLook.theme) { com.umutk.pulse.features.FilesInstall.file = null }
            }
        }
    }
    // the app's first screen, once, when Files is started on its own
    AppIntroGate("files", th) {}
}

/** Bumped when an activity comes back: every LookHost works its look out again. */
object LookTick { var n by mutableIntStateOf(0) }

/** Resolves the look and provides it to the content: MainActivity and InstallActivity both use it. */
@Composable
fun LookHost(transparent: Boolean = false, lookId: String? = null, /** The look on the screen is read, never written: a window of Pulse's shows behind this one. */ keep: Boolean = false, content: @Composable (PTheme) -> Unit) {
    // the standalone Files app takes its own look here, whatever the process-wide Look.theme was reset to by other activities / services
    val files = androidx.compose.ui.platform.LocalContext.current is FilesActivity
    val fid = if (files) com.umutk.pulse.features.FilesLook.theme.let { if (it == "amoled") "material" else it } else lookId.orEmpty()
    val base = Themes.firstOrNull { it.id == fid } ?: Look.theme
    // Files' AMOLED has no entry in Themes: it is built here, so the page, its icons and its pop-ups all come from the same look
    // an extra app (or the text editor) asked for AMOLED: it has no entry in Themes either, so it is built here too
    val th = if (keep) Look.current else if ((files && com.umutk.pulse.features.FilesLook.theme == "amoled") || (!files && lookId == "amoled")) amoledWindow() else effective(base)
    // the rest of the UI reads Look.theme through T, so the resolved look is swapped in while composing
    // only the window in front writes it: a paused or stopped tool (same process) recomposes when Look.theme is handed back to Pulse,
    // and its Material look would overwrite Pulse's, so Pulse's Fluent icons turned into Material until the next recomposition
    @Suppress("UNUSED_EXPRESSION") LookTick.n
    val lc = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    val firstDraw = remember { booleanArrayOf(true) }
    val front = lc.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
    if (!keep && (front || firstDraw[0])) Look.resolved = if (th !== Look.theme) th else null
    if (front) firstDraw[0] = false
    // ... and the window that comes to the front works its look out again: one drawn before it was in front kept Pulse's own look for its icons (the coloured Windows ones in an AMOLED picker)
    androidx.compose.runtime.DisposableEffect(lc) {
        val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) LookTick.n++ }
        lc.addObserver(o); onDispose { lc.removeObserver(o) }
    }
    // pop-up windows take their own look: the app look, Material, or AMOLED black
    val wl = if (files) (com.umutk.pulse.features.filesLook() ?: th) else when (Look.windowTheme) { "material" -> monoWindow(effective(Themes.first { it.id == "material" })); "amoled" -> amoledWindow(); else -> th }
    val acc = Look.accent
    // Material You on and no swatch picked: the wallpaper's whole scheme; otherwise every role from the one accent (no baseline lilac)
    val cs = lookScheme(th, acc, if (Look.accentIdx == -1 || (th.material && Look.matIdx == -1)) materialYou(th, th.dark) else null)
    val view = androidx.compose.ui.platform.LocalView.current
    SideEffect { (view.context as? android.app.Activity)?.let { act -> WindowCompat.getInsetsController(act.window, view).apply { isAppearanceLightStatusBars = !th.dark; isAppearanceLightNavigationBars = !th.dark } } }
    SideEffect { val w = (view.context as? android.app.Activity)?.window ?: return@SideEffect; if (Opt.keepOn) w.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    val dens = androidx.compose.ui.platform.LocalDensity.current
    // a text field asks the clipboard if it can paste while the accessibility service reads the screen; a phone that denies the app the clipboard (Samsung, Android 17) threw
    // SecurityException there and ended the app: the clipboard the fields see answers "nothing to paste" instead
    val safeClip = androidx.compose.ui.platform.LocalClipboardManager.current.let { c -> remember(c) { SafeClipboard(c) } }
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(dens.density, dens.fontScale * Opt.fontScale), LocalWindowLook provides wl, androidx.compose.ui.platform.LocalClipboardManager provides safeClip) {
        MaterialTheme(colorScheme = cs) {
            // liquid glass: the wallpaper (or the theme's backdrop) is blurred behind the glass panels
            // the installer window (transparent): nothing is drawn behind it, the app behind shows through
            if (transparent) Box(Modifier.fillMaxSize()) { content(th) }
            else Box(Modifier.fillMaxSize()) {
                GlassRoot(wallpaperKey = th.id to Backdrop.image, wallpaper = {
                    val img = Backdrop.image
                    if (img != null) with(com.umutk.pulse.features.Backdrop) { drawBackdrop(img) }
                    else drawRect(th.wall ?: SolidColor(th.bg))
                }) { content(th) }
                // the optional old-monitor filter, drawn over everything; it takes no touches
                if (Opt.crt) CrtOverlay()
            }
        }
    }
}

/** A page's own "one level up" (a Settings category, a tool inside Toolkit, Licences): the shared back arrow runs the newest
 *  one before leaving the page, so a page never draws a second arrow of its own. */
object InnerBack { val steps = androidx.compose.runtime.mutableStateListOf<() -> Unit>() }

/** Registers [onBack] with the shared back arrow and the back gesture while [enabled]. */
@Composable
fun InnerBackStep(enabled: Boolean, onBack: () -> Unit) {
    val cb by androidx.compose.runtime.rememberUpdatedState(onBack)
    if (enabled) androidx.compose.runtime.DisposableEffect(Unit) {
        val f = { cb() }
        InnerBack.steps.add(f)
        onDispose { InnerBack.steps.remove(f) }
    }
    androidx.activity.compose.BackHandler(enabled) { cb() }
}

/** Pages that read as a list or form: capped at 720 dp on wide screens (Settings, Files, Widgets). Apps caps itself: on tablets it splits list and details. */
private val CappedPages = setOf("settings", "files", "widgets")

@Composable
private fun App(page: String, onPage: (String) -> Unit, sub: String, onSub: (String) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // the pages visited, so the back arrow and the back gesture return to the previous one
    // not saved across a recreate: a List cannot go into the saved state bundle (the history restarts empty)
    var trail by remember { mutableStateOf(listOf<String>()) }
    val start = if (Opt.startPage in Pages.map { it.id }) Opt.startPage else "processes"
    // a tool opened from the Extra apps store returns to the store, not to the page behind it
    var subBack by rememberSaveable { mutableStateOf("") }
    // App lock and Passwords opened from an app's page return to that page
    val openSub: (String) -> Unit = { id -> subBack = if (sub == "extrastore" && id.isNotEmpty() && id != "extrastore") "extrastore" else if (sub.startsWith("app:") && id in setOf("applock", "vault")) sub else ""; onSub(id) }
    val closeSub: () -> Unit = { val to = subBack; subBack = ""; onSub(to) }
    val go: (String) -> Unit = { p ->
        // a tool placed on the left menu: a tool screen opens on top of the page, a page-based one opens its page
        val tool = if (p.startsWith("tool:")) ToolPlace.byId(p.removePrefix("tool:")) else null
        // a standalone app placed on the left menu starts its own window
        val app = if (p.startsWith("open:")) AppPlace.byAlias(p.removePrefix("open:")) else null
        if (app != null) app.run(ctx, openSub)
        else if (tool != null) { subBack = ""; if (tool.isTool) onSub(tool.target) else onPage(tool.target) }
        else { subBack = ""; onSub(""); if (p != page) trail = (trail + page).takeLast(20); onPage(p) }
    }
    val back: () -> Unit = {
        val inner = InnerBack.steps.lastOrNull()
        if (inner != null) inner()
        else if (sub.isNotEmpty()) closeSub()
        else if (ctx is FilesActivity && page == "files") ctx.finish()
        else {
            val prev = trail.lastOrNull { it != page }
            trail = if (prev == null) emptyList() else trail.subList(0, trail.lastIndexOf(prev))
            onPage(prev ?: start)
        }
    }
    // Back on the first page sends Pulse to the background (it keeps its state) instead of closing it
    androidx.activity.compose.BackHandler(sub.isEmpty()) { if (InnerBack.steps.isEmpty() && page == start && ctx !is FilesActivity) (ctx as? android.app.Activity)?.moveTaskToBack(true) else back() }
    LaunchedEffect(page) { if (page != "apps") com.umutk.pulse.features.AppsSearch.clear() }
    LaunchedEffect(Downloads.wanted) { if (Downloads.wanted) { go("downloads"); Downloads.wanted = false } }
    LaunchedEffect(com.umutk.pulse.widgets.WidgetOpen.page) {
        val p = com.umutk.pulse.widgets.WidgetOpen.page
        if (p.isNotEmpty()) { if (p == "toolkit" || p.startsWith("toolkit:")) { com.umutk.pulse.features.ToolkitOpen.tool = p.substringAfter(":", ""); onSub("toolkit") } else if (p == SettingsPg.id || Pages.any { it.id == p }) go(p) else if (p == "installer_settings" || p == "calculator" || p == "cover" || p == "studio") onSub(p); com.umutk.pulse.widgets.WidgetOpen.page = "" }
    }
    // the readings of the monitor run only while the app is on the screen, and every second only while a live graph is shown (see Visible.kt)
    LaunchedVisible(Unit) {
        withContext(Dispatchers.IO) {
            Shell.detectRoot()
            while (true) { Sampler.sample(ctx); delay(Sampler.wait()) }
        }
    }
    // tools that draw no back arrow of their own get the shared one; so does every page but the start page
    val bar = (sub.isEmpty() && (page != start || ctx is FilesActivity)) || sub in setOf("toolkit", "installer", "installer_settings", "downloads_settings", "crashlog", "files_settings", "ram", "dns", "fonts", "guide", "cover", "authenticator", "vault") || InnerBack.steps.isNotEmpty()
    val body: @Composable () -> Unit = { Column(Modifier.fillMaxSize()) {
        if (bar) Row(Modifier.padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable { back() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
            val pgName = if (sub.isEmpty()) Pages.firstOrNull { it.id == page }?.label else SUB_TITLES[sub]?.let { tr(it.first, it.second) }
            if (pgName != null) Text(pgName, color = T.text, fontSize = 17.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 4.dp))
        }
        Box(Modifier.weight(1f)) {
        // list-style pages are capped at 720 dp and centred on tablets; tables and charts keep the full width
        val content: @Composable () -> Unit = { if (sub.isNotEmpty()) SubScreen(sub, closeSub) else when (page) {
            "processes" -> ProcessesPage(); "performance" -> PerformancePage(); "history" -> HistoryPage(); "startup" -> StartupPage()
            "details" -> DetailsPage(); "services" -> ServicesPage(); "apps" -> AppsPage(); "applock" -> com.umutk.pulse.features.AppLockPage(); "widgets" -> com.umutk.pulse.widgets.WidgetsPage(); "downloads" -> com.umutk.pulse.features.DownloadsPage(); "files" -> com.umutk.pulse.features.FilesPage(); "office" -> OfficePage(); "recycle" -> com.umutk.pulse.features.RecycleBinPage(); "installer" -> com.umutk.pulse.features.InstallerPage(); "device" -> DeviceModule(); "toolkit" -> com.umutk.pulse.features.ToolkitPage(); "health" -> com.umutk.pulse.features.HealthScreen(ownHead = page == start && ctx !is FilesActivity) { go("processes") }; "ram" -> com.umutk.pulse.features.RamPage(); "terminal" -> com.umutk.pulse.features.TerminalPage(); else -> SettingsPage()
        } }
        if (sub.isEmpty() && page in CappedPages) MaxWidthBox { content() } else content()
        }
    } }
    androidx.compose.runtime.CompositionLocalProvider(LocalOpenTool provides openSub) {
        val menus = rememberMenus(go)
        if (T.id == "win10") Win10Shell(page, go, menus, body) else if (T.tabs) ClassicShell(page, go, menus, body) else ModernShell(page, go, menus, body)
        menus.dialogs()
    }
    InstallState.file?.let { f -> InstallWindow(f) { InstallState.file = null } }
}

/** The title next to the back arrow for the tools that open on top of a page (their own big heading is gone). */
private val SUB_TITLES = mapOf(
    "toolkit" to ("Toolkit" to "Araç kutusu"), "cover" to ("Screen cover" to "Ekran kapağı"), "installer" to ("Installer" to "Yükleyici"), "installer_settings" to ("Installer" to "Yükleyici"), "downloads_settings" to ("Download manager" to "İndirme yöneticisi"),
    "files_settings" to ("Files" to "Dosyalar"), "ram" to ("RAM" to "RAM"), "dns" to ("DNS" to "DNS"), "fonts" to ("System font" to "Sistem yazı tipi"),
    "guide" to ("Guide" to "Kılavuz"), "authenticator" to ("Authenticator" to "Kimlik doğrulayıcı"), "vault" to ("Passwords" to "Şifreler"),
)

// ---------------------------------------------------------------- Windows 11 / 10, Material, AMOLED: a sidebar on the left

@Composable
private fun ModernShell(page: String, go: (String) -> Unit, menus: MenuHost, body: @Composable () -> Unit) {
    val t = T
    if (t.material) { MaterialRail(page, go, menus, body); return }
    var wide by rememberSaveable(t.id) { mutableStateOf(false) }
    // volume up folds the left panel open and closed, like the hamburger at its top
    var seenLeft by remember { mutableIntStateOf(ChromeKeys.leftTick) }
    LaunchedEffect(ChromeKeys.leftTick) { if (ChromeKeys.leftTick != seenLeft) { seenLeft = ChromeKeys.leftTick; wide = !wide } }
    val s by Sampler.snap.collectAsState()
    val fx = if (t.id == "win11") Look.effect else "none"
    Box(Modifier.fillMaxSize().backdrop(fx).statusBarsPadding().navigationBarsPadding().then(if (ImeFree.on) Modifier else Modifier.imePadding())) {
        Row(Modifier.fillMaxSize()) {
        Spacer(Modifier.width(52.dp))
        val corner = if (t.material) t.radius else if (t.radius > 0.dp) 8.dp else 0.dp
        Column(Modifier.weight(1f).fillMaxHeight().layer(fx, RoundedCornerShape(topStart = corner, bottomStart = corner)).then(if (!t.material && t.radius == 0.dp) Modifier.border(1.dp, t.line) else Modifier).padding(top = 12.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                MenuOverflow(menus, t.sub)
            }
            Box(Modifier.weight(1f)) { body() }
        }
        }
        // the menu: labelled by default like the real Task Manager, drawn over the content so the page keeps its width; the hamburger folds it to icons
        // open, the panel is a solid sheet: over the app's picture it draws the same blurred picture (no page showing through), otherwise the look's own colour
        val pane = Modifier.paneGlass()
        Column(Modifier.width(if (wide) 210.dp else 52.dp).fillMaxHeight().then(if (wide) (if (paneGlassOn()) pane else Modifier.background(t.bg.copy(alpha = .97f))).border(1.dp, t.line.copy(alpha = .5f)) else Modifier).padding(vertical = 8.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.Start) {
            NavItem("menu", "Pulse", false, wide) { wide = !wide }
            Spacer(Modifier.height(6.dp))
            visible.forEach { NavItem(it.icon, pageName(it.id, it.label), page == it.id, wide) { _ -> go(it.id); wide = false } }
            Spacer(Modifier.weight(1f).defaultMinSize(minHeight = 12.dp))
            NavItem(SettingsPg.icon, pageName("settings", SettingsPg.label), page == "settings", wide) { go("settings"); wide = false }
        }
    }
}

@Composable
private fun NavItem(icon: String, label: String, on: Boolean, wide: Boolean, onClick: (Unit) -> Unit) {
    val t = T
    val tint = if (on && t.material) Look.accent else t.text
    Row(Modifier.padding(horizontal = 6.dp, vertical = 1.dp).fillMaxWidth().height(40.dp)
        .background(if (on) (if (t.material) Look.accent.copy(alpha = .18f) else if (t.dark) Color.White.copy(alpha = .07f) else Color.Black.copy(alpha = .055f)) else Color.Transparent, RoundedCornerShape(if (t.material) 22.dp else t.radius.coerceAtMost(6.dp)))
        .clickable { onClick(Unit) }, verticalAlignment = Alignment.CenterVertically) {
        // Windows 11's little selection bar on the left edge
        Box(Modifier.width(3.dp).height(if (on) 18.dp else 0.dp).background(Look.accent, RoundedCornerShape(2.dp)))
        Box(Modifier.width(if (wide) 36.dp else 42.dp), contentAlignment = Alignment.Center) {
            // the sidebar's icons take the sidebar's own icon style
            androidx.compose.runtime.CompositionLocalProvider(LocalInSidebar provides true, LocalIconStyleOverride provides IconStyle.of(IconCat.SIDEBAR)) { PIcon(icon, tint, 21.dp) }
        }
        if (wide) Text(label, color = tint, fontSize = 14.sp, maxLines = 1)
    }
}

/** Material look: the M3 navigation rail on the left, and the page under a 64 dp small top app bar. */
@Composable
private fun MaterialRail(page: String, go: (String) -> Unit, menus: MenuHost, body: @Composable () -> Unit) {
    if (oneUi) { OneUiShell(page, go, menus, visible + SettingsPg, body); return }
    val t = T
    val s by Sampler.snap.collectAsState()
    Row(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().then(if (ImeFree.on) Modifier else Modifier.imePadding())) {
        NavigationRail(containerColor = t.bg) {
            Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                (visible + SettingsPg).forEach { p ->
                    val on = page == p.id
                    if (oem) { OemRailItem(p.icon, pageName(p.id, p.label), on) { go(p.id) }; return@forEach }
                    NavigationRailItem(selected = on, onClick = { go(p.id) },
                        icon = { PNavIcon(p.icon, if (on) Look.accent else t.sub, 22.dp) },
                        label = { Text(pageName(p.id, p.label), maxLines = 1) },
                        colors = NavigationRailItemDefaults.colors(selectedIconColor = Look.accent, selectedTextColor = Look.accent))
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                MenuOverflow(menus, t.sub)
            }
            Box(Modifier.weight(1f)) { body() }
        }
    }
}

// ---------------------------------------------------------------- Windows 7 / XP / 95: each with its own window, nav pane and status bar

/** A title-bar button in the look of its Windows version: Windows 95 a grey bevel, Windows 7 glossy Aero glass (close red), XP a Luna blue or red-orange square. */
@Composable
private fun ClassicCaption(glyph: String, id: String, modifier: Modifier) {
    val red = glyph == "×"
    val look = when (id) {
        "win95" -> Modifier.background(Color(0xFFC0C0C0)).bevel(true)
        // Windows 7: a hard gloss line at half height; the group around the three clips the outer corners
        "win7" -> Modifier.background(
            if (red) Brush.verticalGradient(0f to Color(0xFFEBA899), .5f to Color(0xFFD5715B), .5f to Color(0xFFC1432A), 1f to Color(0xFFE0745A))
            else Brush.verticalGradient(0f to Color(0xD9CFE0F2), .5f to Color(0xC8A9C2E0), .5f to Color(0xC86F8FBA), 1f to Color(0xD99CBBE0)))
        else -> Modifier.background(Brush.linearGradient(
            if (red) listOf(Color(0xFFF4A98C), Color(0xFFE2552A), Color(0xFFC3381A)) else listOf(Color(0xFF9CC1FF), Color(0xFF3A75F0), Color(0xFF2152D8))), RoundedCornerShape(3.dp))
            .border(1.dp, Color.White, RoundedCornerShape(3.dp))
    }
    Box(modifier.then(look).drawBehind {
        val px = 1.dp.toPx()
        val sw = when (id) { "win95" -> 1.5f * px; "xp" -> 2f * px; else -> 1.6f * px }
        val g = size.minDimension * if (id == "win95") .3f else .26f
        // Windows 7: the joined group gets a thin dark line between the buttons
        if (id == "win7" && !red) drawLine(Color(0xC0203A5C), Offset(size.width - px / 2, 0f), Offset(size.width - px / 2, size.height), px)
        fun glyphAt(c: Color, d: Float) {
            val x = center.x + d; val y = center.y + d
            when (glyph) {
                "–" -> drawRect(c, Offset(x - g, y + g - sw), Size(g * 1.4f, sw))
                "□" -> { drawRect(c, Offset(x - g, y - g), Size(2 * g, 2 * g), style = Stroke(px)); drawRect(c, Offset(x - g, y - g), Size(2 * g, sw)) }
                else -> { drawLine(c, Offset(x - g, y - g), Offset(x + g, y + g), sw); drawLine(c, Offset(x + g, y - g), Offset(x - g, y + g), sw) }
            }
        }
        if (id == "win7") glyphAt(Color(0xB0102030), px)
        glyphAt(if (id == "win95") Color.Black else Color.White, 0f)
    })
}

@Composable
private fun ClassicShell(page: String, go: (String) -> Unit, menus: MenuHost, body: @Composable () -> Unit) {
    val t = T
    if (win95Authentic) { Win95Shell(page, go, menus, visible + SettingsPg, body); return } // real 95 window; off keeps the shell below
    val s by Sampler.snap.collectAsState()
    val all = visible + SettingsPg
    val xp = t.id == "xp"; val w7 = t.id == "win7"; val w95 = t.id == "win95"
    val a7 = w7 && Opt.authentic // authentic Win7: wallpaper behind light Aero glass, menu bar, tabs, Task Manager status bar
    val axp = xp && Opt.authentic // authentic XP: Bliss behind a Luna window, menu bar, tab page, sunken status panes
    val memPct = if (s.ramTotalMb == 0) 0 else 100 * s.ramUsedMb / s.ramTotalMb
    val top8 = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
    val top6 = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
    // the window frame: Windows 7 Aero glass (see-through sky blue, a diagonal sheen, dark outer and white inner edge), XP the Luna blue frame, 95 a raised grey bevel
    val chrome = when {
        w7 -> Modifier.clip(top6).background(if (a7) Brush.verticalGradient(listOf(Color(0xA0BCD8F2), Color(0x8094BCE4), Color(0x90A9CAEC)))
            else Brush.verticalGradient(listOf(Color(0xC88DB7E2), Color(0xB06FA0D4), Color(0xC07FADDC))))
            .drawBehind {
                drawRect(Brush.linearGradient(0f to Color.Transparent, .38f to Color.Transparent, .44f to Color.White.copy(alpha = .22f), .5f to Color.Transparent,
                    .56f to Color.White.copy(alpha = .12f), .6f to Color.Transparent, start = Offset.Zero, end = Offset(size.width, size.width * .8f)))
            }
            .border(1.dp, Color(0xB0000000), top6).padding(2.dp).border(2.dp, Color.White.copy(alpha = .6f), RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)).padding(2.dp)
        // authentic: inset so Bliss shows round the window, Luna frame darker at the edges
        axp -> Modifier.padding(horizontal = 6.dp, vertical = 10.dp).background(Brush.horizontalGradient(listOf(Color(0xFF0831D9), Color(0xFF0054E3), Color(0xFF0054E3), Color(0xFF0831D9))), top8)
        // the Luna frame: a thick blue border round the body (the background is drawn under the padding)
        xp -> Modifier.background(Brush.verticalGradient(listOf(Color(0xFF0054E3), Color(0xFF0831D9))), top8).padding(horizontal = 5.dp, vertical = 0.dp)
        w95 -> Modifier.background(Color(0xFFC0C0C0)).bevel(true).padding(3.dp)
        else -> Modifier.background(t.bg)
    }
    val side = when { w7 -> 6.dp; xp -> 4.dp; else -> 0.dp }
    // the navigation pane: icons only, or wide with the menus and page names; the toggle at its top switches
    var navWide by rememberSaveable(t.id) { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
    // Aero: the glass shows the blurred desktop wallpaper behind the window
    if (a7) com.umutk.pulse.features.ThemeWallPicture("win7", Modifier.matchParentSize().blur(14.dp))
    if (axp) com.umutk.pulse.features.ThemeWallPicture("xp", Modifier.matchParentSize()) // Bliss
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().then(if (ImeFree.on) Modifier else Modifier.imePadding()).then(chrome)) {
        // title bar
        val titleBg = when {
            // Windows 7: the bar is the frame's glass, with the gloss over its top half
            w7 -> Modifier.drawBehind { drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = .5f), Color.Transparent), endY = size.height / 2), size = Size(size.width, size.height / 2)) }
            // XP Luna: a lighter line along the top, then the deep glossy blue
            xp -> Modifier.background(Brush.verticalGradient(0f to Color(0xFF5AA6FF), .08f to Color(0xFF1E6FF5), .2f to Color(0xFF0058EE), .7f to Color(0xFF0050E0), .9f to Color(0xFF0060F8), 1f to Color(0xFF0046C8)), top8)
            // Windows 95: solid navy (the gradient came with 98)
            else -> Modifier.background(Color(0xFF000080))
        }
        val bold = androidx.compose.ui.text.font.FontWeight.Bold
        val titleStyle = when {
            w7 -> androidx.compose.ui.text.TextStyle(color = Color.Black, fontSize = 13.sp, shadow = androidx.compose.ui.graphics.Shadow(Color.White, Offset.Zero, 12f))
            // authentic: Trebuchet MS is not on Android; condensed sans bold is the closest
            axp -> androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = bold, fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif, letterSpacing = (-0.2).sp, shadow = androidx.compose.ui.graphics.Shadow(Color(0xFF0F1089), Offset(2f, 2f), 1f))
            xp -> androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = bold, shadow = androidx.compose.ui.graphics.Shadow(Color(0xFF0A1A5C), Offset(1.5f, 1.5f), 1.5f))
            else -> androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = bold, fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif)
        }
        Row(Modifier.fillMaxWidth().height(if (w95) 22.dp else 30.dp).then(titleBg).padding(start = 6.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("performance", if (w7) Color(0xFF1E5AA8) else Color.White, if (w95) 14.dp else 16.dp); Spacer(Modifier.width(6.dp))
            Text(if (a7 || axp) t.titleName else t.titleName + " — Pulse", style = titleStyle, modifier = Modifier.weight(1f), maxLines = 1)
            // Windows 7: one joined group hanging from the top edge; XP: separate squares; 95: close set 2 px apart
            val cap7 = RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp)
            Row(if (w7) Modifier.align(Alignment.Top).clip(cap7).border(1.dp, Color(0xD0203A5C), cap7) else Modifier.padding(start = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(if (xp) 2.dp else 0.dp)) {
                listOf("–", "□", "×").forEach { g ->
                    if (w95 && g == "×") Spacer(Modifier.width(2.dp))
                    if (axp) Box(Modifier.size(21.dp).drawBehind { xpCaption(g == "×", g == "□") }) // the Luna bitmaps, as on the dialogs
                    else ClassicCaption(g, t.id, when { w7 -> Modifier.size(if (g == "×") 40.dp else 24.dp, 19.dp); xp -> Modifier.size(21.dp); else -> Modifier.size(16.dp, 14.dp) })
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().padding(start = side, end = side, bottom = side, top = if (w95) 2.dp else 0.dp)) {
        // XP menu bar on the beige window body
        if (axp) Row(Modifier.fillMaxWidth().height(32.dp).background(Color(0xFFECE9D8)).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) { MenuBar(menus, Color.Black, 13.sp) }
        if (a7) Aero7Client(page, all, go, menus, Modifier.weight(1f), body)
        else Row(Modifier.weight(1f).fillMaxWidth().background(if (w7) Color.White else t.bg)) {
            // navigation pane, one design per Windows version
            val paneBg: androidx.compose.ui.graphics.Brush = when {
                xp -> androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF7BA2E7), Color(0xFF6375D6)))
                w7 -> androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE3EDF9)))
                else -> androidx.compose.ui.graphics.SolidColor(t.bg)
            }
            Column(Modifier.width(if (navWide) 172.dp else 44.dp).fillMaxHeight().background(paneBg).then(if (w7) Modifier.border(1.dp, Color(0xFFB4C8E0)) else Modifier).padding(if (xp && !axp) 8.dp else 4.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(if (w95) 3.dp else if (xp) 0.dp else 2.dp)) {
                // collapse toggle, then the menus (File, Options, View, Help) as a list; wide shows the words
                // XP: the toggle is the task pane's group header, white to pale blue with rounded top corners
                val head = if (xp) Color(0xFF215DC6) else t.text
                Row(Modifier.fillMaxWidth().then(if (xp) Modifier.background(Brush.horizontalGradient(listOf(Color.White, Color(0xFFC6D3F7))), RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)) else Modifier)
                    .clickable { navWide = !navWide }.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    // the hamburger, as in the modern pane; expanded it shows the word, and the menus sit below it
                    PIcon("menu", head, 20.dp)
                    if (navWide) Text("Pulse", color = head, fontSize = 13.sp, fontWeight = if (xp) androidx.compose.ui.text.font.FontWeight.Bold else null, modifier = Modifier.padding(start = 8.dp))
                }
                if (navWide && !axp) PaneMenus(menus, t.text, true) // authentic XP has the menu bar
                all.forEach { p ->
                    val on = page == p.id
                    when {
                        // authentic: 40 dp rows, the 24 dp icon fills the 36 dp cell, centred when narrow
                        axp -> Row(Modifier.fillMaxWidth().height(40.dp).background(if (on) Color.White else Color(0xFFD6DFF7)).then(if (on) Modifier.border(1.dp, Color(0xFF7F9DB9)) else Modifier).clickable { go(p.id) }.padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = if (navWide) Arrangement.Start else Arrangement.Center) {
                            PIcon(p.icon, Color(0xFF215DC6), 24.dp); if (navWide) Text(p.label, color = if (on) Color.Black else Color(0xFF215DC6), fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
                        }
                        xp -> Row(Modifier.fillMaxWidth().background(if (on) Color(0xFFFFFFFF) else Color(0xFFD6DFF7)).clickable { go(p.id) }.padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon(p.icon, Color(0xFF215DC6), 16.dp); if (navWide) Text(p.label, color = t.text, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
                        }
                        w7 -> Row(Modifier.fillMaxWidth().then(if (on) Modifier.background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFEAF3FD), Color(0xFFC9DDF3))), RoundedCornerShape(3.dp)).border(1.dp, Color(0xFF7DA2CE), RoundedCornerShape(3.dp)) else Modifier)
                            .clickable { go(p.id) }.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon(p.icon, Color(0xFF1E5AA8), 17.dp); if (navWide) Text(p.label, color = t.text, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
                        }
                        else -> Row(Modifier.fillMaxWidth().background(t.bg).then(Modifier.bevel(!on)).clickable { go(p.id) }.padding(horizontal = 6.dp, vertical = 7.dp).offset(x = if (on) 1.dp else 0.dp, y = if (on) 1.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon(p.icon, Color.Black, 15.dp); if (navWide) Text(p.label, color = t.text, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
            // authentic XP: a tab control, the current page as the white front tab with the orange hot line on top
            if (axp) Column(Modifier.weight(1f).fillMaxHeight().padding(start = 4.dp, top = 6.dp, end = 3.dp, bottom = 3.dp)) {
                val tabShape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                Column(Modifier.padding(start = 2.dp).offset(y = 1.dp).zIndex(1f).width(IntrinsicSize.Max).clip(tabShape).background(Color(0xFFFCFCFE)).border(1.dp, Color(0xFF919B9C), tabShape)) {
                    Box(Modifier.fillMaxWidth().height(3.dp).background(Brush.verticalGradient(listOf(Color(0xFFFFC83C), Color(0xFFE68B2C)))))
                    Text(all.firstOrNull { it.id == page }?.let { pageName(it.id, it.label) } ?: "", color = Color.Black, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
                }
                Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFFFCFCFE)).border(1.dp, Color(0xFF919B9C)).padding(top = 8.dp)) { body() }
            }
            else Box(Modifier.weight(1f).fillMaxHeight().padding(if (w7) 0.dp else 3.dp).background(t.panel).then(if (w95) Modifier.bevel(false) else if (xp) Modifier.border(1.dp, Color(0xFF7F9DB9)) else Modifier).padding(top = 8.dp)) { body() }
        }
        // status bar
        // Win7 Task Manager status bar: three panes split by etched lines on the light grey face
        if (a7) Row(Modifier.fillMaxWidth().background(Color(0xFFF0F0F0)).padding(horizontal = 2.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("Processes: ${s.procs}", "CPU Usage: ${s.cpu}%", "Physical Memory: $memPct%").forEachIndexed { i, txt ->
                if (i > 0) Box(Modifier.width(1.dp).height(16.dp).background(Color(0xFFA0A0A0)))
                FitText(txt, Color.Black, 12.sp, Modifier.weight(1f).padding(horizontal = 6.dp, vertical = 2.dp))
            }
        }
        // XP status bar: three sunken panes on the beige face
        else if (axp) Row(Modifier.fillMaxWidth().background(Color(0xFFECE9D8)).padding(horizontal = 2.dp, vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            listOf("Processes: ${s.procs}", "CPU Usage: ${s.cpu}%", "Commit Charge: $memPct%").forEach { txt ->
                FitText(txt, Color.Black, 12.sp, Modifier.weight(1f).border(1.dp, Color(0xFFACA899)).padding(horizontal = 5.dp, vertical = 2.dp))
            }
        }
        else Row(Modifier.fillMaxWidth().background(if (w7) Brush.verticalGradient(listOf(Color(0xFFF4F4F4), Color(0xFFDADADA))) else SolidColor(t.bg)).padding(horizontal = 4.dp, vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Processes: ${s.procs}", "CPU: ${s.cpu}%", "Memory: $memPct%").forEach { txt ->
                Text(txt, color = t.text, fontSize = 12.sp, modifier = Modifier.weight(1f).then(if (w95) Modifier.bevel(false).padding(horizontal = 4.dp, vertical = 2.dp) else Modifier.padding(horizontal = 4.dp)))
            }
        }
        }
    }
    }
}

/** Authentic Windows 7 Task Manager client: menu bar, the tab control and the white page joined to the selected tab. */
@Composable
private fun Aero7Client(page: String, all: List<Pg>, go: (String) -> Unit, menus: MenuHost, modifier: Modifier, body: @Composable () -> Unit) {
    val edge = Color(0xFF898C95)
    Column(modifier.fillMaxWidth().background(Color(0xFFF0F0F0))) {
        Row(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.White, Color(0xFFE5ECF6)))).padding(horizontal = 8.dp, vertical = 6.dp)) {
            MenuBar(menus, Color.Black, 13.sp)
        }
        // the strip's bottom line is the page's top edge; the white selected tab paints over it so the two join
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 4.dp).drawBehind { val px = 1.dp.toPx(); drawLine(edge, Offset(0f, size.height - px / 2), Offset(size.width, size.height - px / 2), px) }
            .horizontalScroll(rememberScrollState()).padding(horizontal = 2.dp), verticalAlignment = Alignment.Bottom) {
            all.forEach { p ->
                val on = page == p.id
                val tab = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                Box(Modifier.height(if (on) 40.dp else 37.dp).clip(tab)
                    .background(if (on) SolidColor(Color.White) else Brush.verticalGradient(0f to Color(0xFFF2F2F2), .5f to Color(0xFFEBEBEB), .5f to Color(0xFFDDDDDD), 1f to Color(0xFFCFCFCF)))
                    .drawBehind {
                        val px = 1.dp.toPx()
                        // left, top and right edge; the stroke runs past the bottom so only unselected tabs get a bottom line
                        drawRoundRect(edge, Offset(px / 2, px / 2), Size(size.width - px, size.height + 4 * px), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()), style = Stroke(px))
                        if (!on) drawLine(edge, Offset(0f, size.height - px / 2), Offset(size.width, size.height - px / 2), px)
                    }
                    .clickable { go(p.id) }.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                    Text(pageName(p.id, p.label), color = Color.Black, fontSize = 12.sp, maxLines = 1)
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 6.dp).background(Color.White).drawBehind {
            val px = 1.dp.toPx(); val r = size.width - px / 2; val b = size.height - px / 2
            drawLine(edge, Offset(px / 2, 0f), Offset(px / 2, b), px); drawLine(edge, Offset(r, 0f), Offset(r, b), px); drawLine(edge, Offset(0f, b), Offset(size.width, b), px)
        }.padding(top = 8.dp, start = 1.dp, end = 1.dp, bottom = 1.dp)) { body() }
    }
}


// ---------------------------------------------------------------- Windows 10: white window, menu bar and a strip of tabs, as Task Manager had them

@Composable
private fun Win10Shell(page: String, go: (String) -> Unit, menus: MenuHost, body: @Composable () -> Unit) {
    val t = T
    val s by Sampler.snap.collectAsState()
    val all = visible + SettingsPg
    val memPct = if (s.ramTotalMb == 0) 0 else 100 * s.ramUsedMb / s.ramTotalMb
    val stripBg = if (t.dark) Color(0xFF121212) else Color(0xFFF1F1F1)
    Column(Modifier.fillMaxSize().background(t.bg).statusBarsPadding().navigationBarsPadding().then(if (ImeFree.on) Modifier else Modifier.imePadding())) {
        // title bar: icon, name, the three caption buttons
        Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(10.dp)); PIcon("performance", Look.accent, 15.dp); Spacer(Modifier.width(8.dp))
            Text("Task Manager", color = t.text, fontSize = 12.sp, modifier = Modifier.weight(1f))
            listOf("\u2500", "\u25A1", "\u2715").forEach { g -> Box(Modifier.width(44.dp).fillMaxHeight(), contentAlignment = Alignment.Center) { Text(g, color = t.text, fontSize = 12.sp) } }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            MenuBar(menus, t.text, 12.sp)
        }
        Row(Modifier.fillMaxWidth().background(stripBg).horizontalScroll(rememberScrollState()).padding(start = 6.dp, top = 4.dp)) {
            all.forEach { p ->
                val on = page == p.id
                Box(Modifier.then(if (on) Modifier.background(t.panel).border(1.dp, t.line) else Modifier).clickable { go(p.id) }.padding(horizontal = 12.dp, vertical = 7.dp)) {
                    FitText(p.label, t.text, 12.sp)
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().border(1.dp, t.line).padding(top = 8.dp)) { body() }
        Row(Modifier.fillMaxWidth().background(stripBg).padding(horizontal = 10.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Processes: ${s.procs}", color = t.sub, fontSize = 11.sp); Text("CPU: ${s.cpu}%", color = t.sub, fontSize = 11.sp); Text("Memory: $memPct%", color = t.sub, fontSize = 11.sp)
        }
    }
}


/** An old CRT screen over the app: scan lines, a faint RGB dot mask and darker corners. Settings > General, off by default. */
@Composable
private fun CrtOverlay() {
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
        val line = 3.dp.toPx()
        var y = 0f
        while (y < size.height) { drawRect(androidx.compose.ui.graphics.Color.Black.copy(alpha = .16f), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Size(size.width, line / 3f)); y += line }
        // the shadow mask: thin red, green and blue columns
        val dot = 1.dp.toPx()
        val rgb = listOf(androidx.compose.ui.graphics.Color(0x14FF0000), androidx.compose.ui.graphics.Color(0x1400FF00), androidx.compose.ui.graphics.Color(0x140000FF))
        var x = 0f; var i = 0
        while (x < size.width) { drawRect(rgb[i % 3], androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Size(dot, size.height)); x += dot; i++ }
        drawRect(androidx.compose.ui.graphics.Brush.radialGradient(
            listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color.Black.copy(alpha = .35f)),
            center = center, radius = size.maxDimension * .75f))
    }
}

/** Window background (shown before the first frame) in the colour the app is about to draw, so no wrong colour flashes at start. */
internal fun android.app.Activity.paintWindow(dark: Boolean, amoled: Boolean, themed: PTheme? = null) {
    val c = when {
        amoled && dark -> 0xFF000000.toInt()
        themed != null && !themed.material -> themed.bg.toArgb()
        dark -> 0xFF141218.toInt()
        else -> 0xFFFEF7FF.toInt()
    }
    window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(c))
    // AMOLED: the status bar strip is black too, not the see-through system default
    if (amoled && dark) window.statusBarColor = 0xFF000000.toInt()
}

/** While a page that must not be squeezed by the keyboard is open (Game Hub's 3D shelf: a resize on every frame of the keyboard's slide froze it), the keyboard lays over the page. */
object ImeFree { var on by androidx.compose.runtime.mutableStateOf(false) }


/** The clipboard of the text fields, safe against a phone that denies the app the clipboard: reading it then answers "empty" instead of throwing. */
class SafeClipboard(private val d: androidx.compose.ui.platform.ClipboardManager) : androidx.compose.ui.platform.ClipboardManager by d {
    override fun hasText(): Boolean = try { d.hasText() } catch (_: SecurityException) { false }
    override fun getText(): androidx.compose.ui.text.AnnotatedString? = try { d.getText() } catch (_: SecurityException) { null }
}
