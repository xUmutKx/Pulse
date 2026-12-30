package com.umutk.pulse

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A store's own preference file. Its keys are copied once from the shared "p" file, then only this file is written:
 * other processes (Files, Photos, Office) hold a stale copy of "p" and would write old look keys back to disk.
 */
@Suppress("DEPRECATION")
fun ownPrefs(c: Context, name: String, keep: (String) -> Boolean = { true }): android.content.SharedPreferences {
    // MODE_MULTI_PROCESS: every open reads the file again if another process (Files, Photos, Office, Pulse) changed it, so a process never writes its old copy back over
    // what another one saved (that is what moved the theme of Pulse when Files saved a setting)
    val own = c.getSharedPreferences(name, Context.MODE_PRIVATE or Context.MODE_MULTI_PROCESS)
    if (own.getBoolean("_moved", false)) return own
    val e = own.edit()
    for ((k, v) in c.getSharedPreferences("p", Context.MODE_PRIVATE).all) if (keep(k)) when (v) {
        is Boolean -> e.putBoolean(k, v); is Int -> e.putInt(k, v); is Long -> e.putLong(k, v); is Float -> e.putFloat(k, v)
        is String -> e.putString(k, v); is Set<*> -> e.putStringSet(k, v.filterIsInstance<String>().toSet())
    }
    e.putBoolean("_moved", true).apply()
    return own
}

/**
 * The Files app's own preference file: the ex_* options, the recent files and folders, the tree view. Files runs in a process of its own and Pulse runs in another, and
 * both used to write the one shared "p" file from their own (stale) copy, so the one wiped what the other had just saved (the recent files, the look keys).
 * MODE_MULTI_PROCESS makes every open read the file again if it changed.
 */
@Suppress("DEPRECATION")
fun filesPrefs(c: Context): android.content.SharedPreferences {
    ownPrefs(c, "files_data") { it.startsWith("ex_") || it.startsWith("tree_") || it == "tmp_copy_min" }
    return c.getSharedPreferences("files_data", Context.MODE_PRIVATE or Context.MODE_MULTI_PROCESS)
}

/** The look of the music player, video player, white noise and playlists when opened from their own launcher icon: AMOLED black until the user picks another. */
object ExtraToolLook {
    val ids = listOf("amoled", "material", "win11", "win10", "win7", "xp", "win95")
    private fun p(c: Context) = c.getSharedPreferences("extra_tool_look", Context.MODE_PRIVATE)
    fun get(c: Context): String = p(c).getString("look", "amoled")?.takeIf { it in ids } ?: "amoled"
    fun set(c: Context, id: String) { p(c).edit().putString("look", id).apply() }
    fun name(id: String) = when (id) {
        "amoled" -> "AMOLED"; "material" -> "Material"; "win11" -> "Windows 11"; "win10" -> "Windows 10"; "win7" -> "Windows 7"; "xp" -> "Windows XP"; "win95" -> "Windows 95"; else -> id
    }

    /** The look saved for a standalone extra app; launcher windows use this instead of Pulse's active look. */
    fun extraToolSavedLook(c: Context, start: String): String = when (start) {
        "voice" -> VoiceLook.get(c); "notes" -> NotesLook.get(c); "bookmarks" -> BookmarksLook.get(c); "weather" -> WeatherLook.get(c); "ai" -> AiLook.get(c)
        "paint" -> PaintLook.get(c); "calculator" -> CalculatorLook.get(c); "localsend" -> LocalSendLook.get(c)
        "keyboard" -> KeyboardLook.get(c); "goodlock" -> GoodLockLook.get(c); "browser" -> BrowserLook.get(c)
        "office" -> OfficeLook.get(c); "panels" -> PanelsLook.get(c); else -> ExtraToolLook.get(c)
    }
}

/**
 * The own look store of one newer standalone tool (Voice, Notes, Weather): Material until the user picks another.
 * [apply] puts it on the shared Look before the first frame; AppLookGuard.leave restores Pulse's look.
 */
class ToolLook(private val file: String, private val default: String = "amoled") {
    fun get(c: Context): String = c.getSharedPreferences(file, Context.MODE_PRIVATE).getString("look", default)?.takeIf { it in ExtraToolLook.ids } ?: default
    fun set(c: Context, id: String) { c.getSharedPreferences(file, Context.MODE_PRIVATE).edit().putString("look", id).apply(); apply(c) }
    fun apply(c: Context) {
        // AMOLED is not one of Themes: Material underneath, dark, with the black windows (LookHost draws the black page)
        val id = get(c)
        Look.theme = Themes.firstOrNull { it.id == id } ?: Themes.first { it.id == "material" }
        Look.mode = if (id == "amoled") "dark" else "system"; Look.windowTheme = if (id == "amoled") "amoled" else "win"; // the accent follows Pulse's own setting: white unless the system palette was switched on there, so it no longer jumps back to orange
        Look.dynamic = id != "amoled" && com.umutk.pulse.ownPrefs(c, "pulse_settings").getBoolean("dynamic", true); Look.accentIdx = -1
    }
}
val VoiceLook = ToolLook("voice_look")
// Notes opens black (AMOLED) until another look is picked
val NotesLook = ToolLook("notes_look", "amoled")
val BookmarksLook = ToolLook("bookmarks_look", "amoled")
val WeatherLook = ToolLook("weather_look")
val AiLook = ToolLook("ai_look")
val PaintLook = ToolLook("paint_look")
// the calculator opens in the Windows 11 look until another is picked
val CalculatorLook = ToolLook("calculator_look", "amoled")
// LocalSend opens in Material until another look is picked (AMOLED is in the look list)
val LocalSendLook = ToolLook("localsend_look")
// the keyboard's settings open in Material until another look is picked (the keyboard's own theme is chosen inside)
val KeyboardLook = ToolLook("keyboard_look")
/** Good Lock modules: Material until another look is picked. */
val GoodLockLook = ToolLook("goodlock_look")
// Browser opens AMOLED black until another look is picked, like the media players (the chrome, not the web content: that is just whatever the page itself looks like)
val BrowserLook = ToolLook("browser_look", "amoled")
// Maps keeps a look of its own (AMOLED until another is picked): the shared look of the players turned its icons Fluent after a Windows look was used elsewhere
val MapsLook = ToolLook("maps_look", "amoled")
// Office opens Material until another look is picked; the documents themselves keep their own separate Office look (OfficePrefs / OfTheme)
val OfficeLook = ToolLook("office_look", "material")
// Panels (the edge panels and gesture navigation) opens black (AMOLED) until another look is picked
val PanelsLook = ToolLook("panels_look", "amoled")

/** Present only inside [ExtraToolActivity]: the page can offer the look choice, inside Pulse itself it is null. */
class ExtraLookControl(val id: String, val set: (String) -> Unit)

val LocalExtraLook = staticCompositionLocalOf<ExtraLookControl?> { null }

/** A settings row "App look" that opens the look picker; draws nothing outside the standalone tools. */
@Composable
fun ExtraLookRow(ink: Color = T.text) {
    AppIconRow(ink)
    val c = LocalExtraLook.current ?: return
    var open by remember { mutableStateOf(false) }
    if (open) SetLookDialog(tr("Look", "Görünüm"), ExtraToolLook.ids, c.id, { ExtraToolLook.name(it) }, { c.set(it) }) { open = false }
    Row(Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon("palette", ink, 22.dp)
        Spacer(Modifier.width(12.dp))
        Text(tr("App look", "Uygulama görünümü"), color = ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Text(ExtraToolLook.name(c.id), color = ink.copy(alpha = .6f), fontSize = 14.sp)
    }
}

/** The launcher entry of the extra app on this screen: a standalone app's own one, else the one of the window it runs in; null on Pulse's own pages. */
@Composable
internal fun iconAliasHere(): String? {
    com.umutk.pulse.Standalone.ALIAS?.let { a -> return a.takeIf { com.umutk.pulse.Standalone.on && it in com.umutk.pulse.extras.store.LauncherGlass.ALIASES } }
    var c: android.content.Context? = androidx.compose.ui.platform.LocalContext.current
    while (c != null && c !is android.app.Activity) c = (c as? android.content.ContextWrapper)?.baseContext
    val a = c as? android.app.Activity ?: return null
    val cls = a.componentName.className.substringAfterLast('.')
    if (cls == "MainActivity") return null
    val route = a.intent?.getStringExtra("route")?.substringBefore(':')
    return com.umutk.pulse.extras.store.LauncherGlass.ALIASES.firstOrNull { al ->
        cls.endsWith(al) || cls == al.removeSuffix("Launcher") + "Activity" || route.equals(al.removeSuffix("Launcher"), true)
    }
}

@Composable
private fun AppIconDialog(alias: String, onDone: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var look by remember { mutableStateOf(com.umutk.pulse.extras.store.LauncherGlass.lookOf(ctx, alias)) }
    WinAlert(onDismissRequest = onDone, title = { Text(tr("App icon", "Uygulama ikonu")) },
        text = { com.umutk.pulse.extras.store.HomeIconLooks(alias, look) { l -> look = l; com.umutk.pulse.extras.store.LauncherGlass.apply(ctx, alias, l) } },
        confirmButton = { androidx.compose.material3.TextButton(onDone) { Text(tr("Close", "Kapat")) } })
}

/** A settings row "App icon" of an extra app: the home-screen icon, changed at any time (not only at the first start). */
@Composable
fun AppIconRow(ink: Color = T.text, alias: String? = iconAliasHere()) {
    if (alias == null) return
    var open by remember { mutableStateOf(false) }
    if (open) AppIconDialog(alias) { open = false }
    Row(Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon("apps", ink, 22.dp)
        Spacer(Modifier.width(12.dp))
        Text(tr("App icon", "Uygulama ikonu"), color = ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
        PIcon("forward", ink.copy(alpha = .6f), 14.dp)
    }
}

/** The page behind the "App icon" shortcut of a standalone app (a long press on its icon). */
@Composable
fun AppIconPage(back: () -> Unit) {
    androidx.activity.compose.BackHandler { back() }
    val alias = iconAliasHere()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var look by remember { mutableStateOf(alias?.let { com.umutk.pulse.extras.store.LauncherGlass.lookOf(ctx, it) }) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable { back() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
            Text(tr("App icon", "Uygulama ikonu"), color = T.text, fontSize = 20.sp, modifier = Modifier.padding(start = 8.dp))
        }
        if (alias != null) com.umutk.pulse.extras.store.HomeIconLooks(alias, look) { l -> look = l; com.umutk.pulse.extras.store.LauncherGlass.apply(ctx, alias, l) }
    }
}

/** One settings button for the header of a small tool that has no settings page: its look and its icon are inside; draws nothing inside Pulse. */
@Composable
fun ExtraLookIcon(tint: Color = T.text) {
    if (LocalExtraLook.current == null && iconAliasHere() == null) return
    var open by remember { mutableStateOf(false) }
    if (open) WinAlert(onDismissRequest = { open = false }, title = { Text(tr("Settings", "Ayarlar")) }, text = { Column { ExtraLookRow() } },
        confirmButton = { androidx.compose.material3.TextButton({ open = false }) { Text(tr("Close", "Kapat")) } })
    Box(Modifier.size(40.dp).clickable { open = true }, contentAlignment = Alignment.Center) { PIcon("settings", tint, 22.dp) }
}

/**
 * One activity behind launcher entries (MusicLauncher, VideoLauncher, WhiteNoiseLauncher). The entry it was
 * started through picks the page, so it always knows where it was opened from. Back from the page closes it.
 */
/** A page of an extra app can take the volume keys: it returns true when it used one (true = volume up). */
object ExtraKeys { var volume: ((Boolean) -> Boolean)? = null }

open class ExtraToolActivity : ComponentActivity() {

    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        // a physical keyboard: Esc, or Alt + Left, is Back in every screen
        if (keyCode == android.view.KeyEvent.KEYCODE_ESCAPE || (keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT && event?.isAltPressed == true)) { onBackPressedDispatcher.onBackPressed(); return true }
        if ((keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP || keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN) && ExtraKeys.volume?.invoke(keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP) == true) return true
        return super.onKeyDown(keyCode, event)
    }

    // same process as Pulse: LookHost writes the one global Look.resolved, so this tool keeps its own across pause / resume and Pulse keeps its own (MainActivity)
    private var ownResolved: PTheme? = null
    // no hand-back on pause: the tool is still on screen (the recents list, split screen), and Pulse's look with Pulse's accent put over it turned
    // Good Lock orange there; Pulse loads its own look itself when it comes back (MainActivity.onResume), so nothing is late
    override fun onPause() { super.onPause(); ownResolved = Look.resolved }
    override fun onResume() { enter(); super.onResume(); Look.resolved = ownResolved }
    // every tool gives Pulse its own look back when it stops, not only the ones with their own look store
    override fun onStop() { super.onStop(); AppLookGuard.leave(this) }
    override fun onDestroy() { super.onDestroy(); if (toolLook != null) AppLookGuard.leave(this) }

    // Voice, Notes and Weather have their own look store; the other tools keep ExtraToolLook
    private var toolLook: ToolLook? = null
    private fun enter() { toolLook?.apply(this) }

    // the own look store of each tool (null: the shared ExtraToolLook)
    internal fun storeOf(start: String): ToolLook? = when (start) { "voice" -> VoiceLook; "notes" -> NotesLook; "bookmarks" -> BookmarksLook; "weather" -> WeatherLook; "ai" -> AiLook; "paint" -> PaintLook; "calculator" -> CalculatorLook; "localsend" -> LocalSendLook; "keyboard" -> KeyboardLook; "goodlock" -> GoodLockLook; "browser" -> BrowserLook; "office" -> OfficeLook; "panels" -> PanelsLook; "maps" -> MapsLook; else -> null }

    private val plainPage get() = this::class == ExtraToolActivity::class || this is MapsActivity

    // Windows 11: the window is see-through and blurs what is behind it, in every tool (the theme is fixed at start; a look change restarts the page)
    private var glass = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // the first start of a standalone app: its own setup screen comes first
        // Maps has a process and a window of its own: whatever asks for it here (menu, store, launcher, shortcut) gets that one
        if (this::class == ExtraToolActivity::class && intent.getStringExtra("frame") == null && routeOf(intent) == "maps") {
            super.onCreate(savedInstanceState)
            runCatching { startActivity(Intent(this, MapsActivity::class.java).also { i -> intent.extras?.let { i.putExtras(it) } }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            finishAndRemoveTask(); return
        }
        if (plainPage && com.umutk.pulse.Standalone.on && !com.umutk.pulse.StandaloneSetup.done(this)) { super.onCreate(savedInstanceState); com.umutk.pulse.StandaloneSetup.gate(this); return }
        if (plainPage && intent.getStringExtra("frame") == null) {
            val r0 = routeOf(intent)
            // a look handed over by the launcher (the look that is on there) wins over the app's own saved one for this start
            val l0 = intent.getStringExtra("look")?.takeIf { it in ExtraToolLook.ids } ?: storeOf(r0)?.get(this) ?: ExtraToolLook.get(this)
            if (l0 == "win11") { glass = true; setTheme(R.style.Theme_Pulse_Files_Glass) }
        }
        super.onCreate(savedInstanceState)
        // App info is one card in the recent apps: opening it for another app closes the earlier App info window
        if (savedInstanceState == null && intent.getStringExtra("route").orEmpty().startsWith("app:")) runCatching {
            getSystemService(android.app.ActivityManager::class.java).appTasks.forEach { t ->
                val info = runCatching { t.taskInfo }.getOrNull() ?: return@forEach
                val id = if (android.os.Build.VERSION.SDK_INT >= 29) info.taskId else @Suppress("DEPRECATION") info.persistentId
                if (id != taskId && info.baseIntent.component?.className == ExtraToolActivity::class.java.name && info.baseIntent.getStringExtra("route").orEmpty().startsWith("app:")) runCatching { t.finishAndRemoveTask() }
            }
        }
        // the clock's status bar is the same black as the screen behind it, with light icons
        if (intent.getStringExtra("route") == "clock") {
            window.statusBarColor = 0xFF020205.toInt()
            androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        }
        // every tool is one card in the recent apps: a second start of the same plain tool (any entry: menu, store, launcher, widget) brings the open one forward
        // a notification's request for a page of the music player is handed to the window in the process
        // several APKs picked in Files: the installer opens with them already read
        if (savedInstanceState == null) intent.getStringArrayListExtra("apks")?.let { com.umutk.pulse.features.InstallerPreload.paths = it }
        if (savedInstanceState == null) intent.getStringExtra("notif_open")?.let { if (routeOf(intent) == "music") com.umutk.pulse.extras.music.MusicNav.request = it }
        // Download manager's "open in Browser instead" hands the page it could not find a download link on
        if (savedInstanceState == null) intent.getStringExtra("browser_url")?.let { com.umutk.pulse.extras.browser.BrowserNav.pendingUrl = it }
        if (savedInstanceState == null && this::class == ExtraToolActivity::class && intent.getStringExtra("frame") == null &&
            intent.extras?.keySet().orEmpty().all { it == "route" || it == "notif_open" || it == "look" }) {
            val mine = routeOf(intent)
            val other = runCatching { getSystemService(android.app.ActivityManager::class.java).appTasks.firstOrNull { t ->
                t.taskInfo.taskId != taskId && (android.os.Build.VERSION.SDK_INT < 29 || t.taskInfo.numActivities > 0) && t.taskInfo.baseIntent.let { b -> b.component?.className.orEmpty().endsWith("ExtraToolActivity") || b.component?.className.orEmpty().endsWith("Launcher") }
                    && routeOf(t.taskInfo.baseIntent) == mine && t.taskInfo.baseIntent.getStringExtra("frame") == null
            } }.getOrNull()
            // the older card goes and this start stays in front: moving the old task forward from here is refused on newer Android
            // (it stayed only in the recent apps and a tap seemed to open nothing, App info most of all)
            if (other != null) runCatching { other.finishAndRemoveTask() }
        }
        // Cfg / Opt are process-wide; this loads the saved ones before the first frame. The look itself is this tool's own (ExtraToolLook or a ToolLook).
        Cfg.load(this); Opt.load(this)
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        // an archive handed to Code (it came as octet-stream, the type of an unknown file) is not text: Files opens it instead
        if (routeOf(intent) == "code" && intent.data != null && archiveIntent(intent)) {
            runCatching { startActivity(Intent(Intent.ACTION_VIEW).setClassName(packageName, "com.umutk.pulse.FilesActivity").setDataAndType(intent.data, intent.type)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)) }
            finish(); return
        }
        // a file handed to Code by "Open with": the editor opens it
        if (routeOf(intent) == "code") intent.data?.let { com.umutk.pulse.extras.code.CodeIntake.uri = it }
        // a picture or clip sent to the Studio from another process (Photos, the video player): opened here
        if (savedInstanceState == null) intent.getStringExtra("studio_uri")?.let { runCatching { com.umutk.pulse.extras.studio.studioOpen(this, android.net.Uri.parse(it)); com.umutk.pulse.extras.studio.StudioFile.direct = true } }
        val start = routeOf(intent)
        taskRoute = start
        taskLook(start)
        val store = storeOf(start)
        toolLook = store
        if (glass) {
            window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0))
        }
        enter()
        // Good Lock's opening waits for its list of modules
        com.umutk.pulse.extras.ui.Opening.ready.value = start != "goodlock"
        setContent {
            var look by remember { mutableStateOf(intent.getStringExtra("look")?.takeIf { it in ExtraToolLook.ids } ?: store?.get(this@ExtraToolActivity) ?: ExtraToolLook.get(this@ExtraToolActivity)) }
            var route by rememberSaveable(start) { mutableStateOf(start) }
            val back: () -> Unit = { if (route != start) route = start else finish() }
            val control = remember(look) {
                ExtraLookControl(look) { look = it; intent.removeExtra("look"); if (store != null) store.set(this@ExtraToolActivity, it) else ExtraToolLook.set(this@ExtraToolActivity, it)
                    if (plainPage && (it == "win11") != glass) recreate()
                }
            }
            CompositionLocalProvider(LocalExtraLook provides control) {
                // started from the launcher in a Windows look: the page sits in that look's window, with the same look inside
                val frame = intent.getStringExtra("frame")
                val shown = if (frame != null && frame.removeSuffix("black") in ExtraToolLook.ids) frame.removeSuffix("black") else look
                LookHost(lookId = shown) { th ->
                    CrashReportPrompt()
                    // outside the Windows looks every extra app draws the plain line icons: the Windows 11 pack and the Fluent pictures stay in Pulse's own Windows looks
                    val winLook = shown in setOf("win11", "win10", "win7", "xp", "win95")
                    val iconOverride = if (winLook) com.umutk.pulse.LocalIconStyleOverride.current else "line"
                    CompositionLocalProvider(LocalOpenTool provides { id -> if (id.isNotEmpty()) route = id else back() },
                        com.umutk.pulse.LocalIconStyleOverride provides iconOverride, com.umutk.pulse.LocalFluentIcons provides (if (winLook) com.umutk.pulse.LocalFluentIcons.current else false)) {
                        if (frame != null) com.umutk.pulse.extras.launcher.FramedWindow(frame, intent.getStringExtra("title") ?: route.substringAfter(':').replaceFirstChar { it.uppercase() }, { finish() }, if (route != start) back else null) {
                            Box(Modifier.fillMaxSize().background(th.bg)) { SubScreen(route, back) }
                        }
                        else Box(Modifier.fillMaxSize().background(if (glass && shown == "win11") th.bg.copy(alpha = th.glassA) else th.bg).statusBarsPadding().navigationBarsPadding()
                            // Game Hub's page is not squeezed by the keyboard: it was resized on every frame of the keyboard's slide (its 3D shelf froze), and its search sits at the top anyway
                            // (the music player keeps its size too: MusicHub makes room for the keyboard only in its lists)
                            .then(if (route.substringBefore(':') in setOf("gamehub", "music") || com.umutk.pulse.ImeFree.on) Modifier else Modifier.imePadding())) {
                            // the app's first screen, once, when it is started on its own (a recent file opens in the app)
                            AppIntroGate(start, th, onRecent = { u ->
                                if (start.startsWith("studio")) com.umutk.pulse.extras.studio.studioOpen(this@ExtraToolActivity, u)
                                else runCatching { startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, u).setPackage(packageName).addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
                            }) { SubScreen(route, back) }
                            // Good Lock and Game Hub open like YTXTube: their picture and a filling line cover the page until it is drawn (it showed half-loaded for a moment)
                            var opening by rememberSaveable { mutableStateOf(savedInstanceState == null && openingIcon(start) != 0) }
                            if (opening) com.umutk.pulse.extras.ui.OpeningCover(openingIcon(start), th, com.umutk.pulse.extras.ui.Opening.ready.value) { opening = false }
                        }
                    }
                }
            }
            if (glass && android.os.Build.VERSION.SDK_INT >= 31 && getSystemService(android.view.WindowManager::class.java).isCrossWindowBlurEnabled) {
                window.decorView.post {
                    if (!isFinishing && !isDestroyed) {
                        try {
                            window.setBackgroundBlurRadius(40)
                        } catch (e: NullPointerException) {
                            android.util.Log.w("ExtraToolActivity", "Window blur is unavailable before the decor view is ready", e)
                        }
                    }
                }
            }
        }
    }

    // the route this window shows: its name and icon are given to the recent apps again each time it comes to the front (some phones kept "Pulse"
    // when the card was made before the description was set, or after the window was brought back from the background)
    private var taskRoute = ""
    override fun onPostResume() { super.onPostResume(); if (taskRoute.isNotEmpty()) taskLook(taskRoute) }

    /** The picture of an app that opens with [com.umutk.pulse.extras.ui.OpeningCover] (0: it opens straight away). */
    // Game Hub opens straight away (its opening is kept for starting a game, and only when that game is slow to draw)
    private fun openingIcon(route: String): Int = when (route) { "goodlock" -> R.drawable.gl_goodlock; else -> 0 }

    /** The recent apps show each tool with its own name and the picture of its launcher entry, not Pulse's logo (all tools are this one activity). */
    private fun taskLook(route: String) {
        val (res, label) = when (route) {
            "music" -> "launch_music" to tr("Music player", "Müzik çalar")
            "video" -> "launch_video" to tr("Video player", "Video oynatıcı")
            "whitenoise" -> "launch_noise" to tr("White noise", "Beyaz gürültü")
            "voice" -> "launch_voice" to tr("Voice recorder", "Ses kaydedici")
            "notes" -> "launch_notes" to tr("Notes", "Notlar")
            "weather" -> "launch_weather" to tr("Weather", "Hava durumu")
            "ai" -> "launch_ai" to "Pulse AI"
            "paint" -> "launch_paint" to "Paint"
            "browser" -> "launch_browser" to tr("Browser", "Tarayıcı")
            "office" -> "launch_office" to "Office"
            "calculator" -> "launch_calc" to tr("Calculator", "Hesap makinesi")
            "terminal" -> "launch_terminal" to "Terminal"
            "code" -> "launch_code" to tr("Code", "Kod")
            "clock" -> "launch_clock" to tr("Clock", "Saat")
            "tempmail" -> "launch_tempmail" to "TempMail"
            "ucuzbul" -> "launch_ucuzbul" to "Ucuz Bul"
            "rotabul" -> "launch_rotabul" to "Rota Bul"
            "routines" -> "launch_routine" to tr("Routines", "Rutinler")
            "ttlite" -> "launch_ttlite" to "TT Lite"
            "tcmini" -> "launch_tcmini" to "TC mini"
            "bookmarks" -> "launch_bookmarks" to tr("Bookmarks", "Yer imleri")
            "ebook" -> "launch_books" to tr("Books", "Kitaplar")
            "messages" -> "launch_messages" to tr("Messages", "Mesajlar")
            "screenrec" -> "launch_screenrec" to tr("Screen recorder", "Ekran kaydı")
            "notifhist" -> "launch_notifhist" to tr("Notification history", "Bildirim geçmişi")
            "series" -> "ytx_ic_brand" to "YTXTube"
            "extrastore" -> "launch_store" to tr("Store", "Mağaza")
            "localsend" -> "launch_localsend" to tr("Share", "Paylaş")
            "palette" -> "launch_palette" to "Palette"
            "blackout" -> "launch_blackout" to "BlackOut"
            "panels" -> "launch_panels" to tr("Panels", "Paneller")
            "gamehub" -> "launch_gamehub" to "Game Hub"
            "widgets" -> "launch_widgets" to tr("Widgets", "Widget'lar")
            "toolkit" -> "launch_toolkit" to tr("Toolkit", "Araç kutusu")
            "island" -> "launch_island" to "Island"
            "keyboard" -> "launch_keyboard" to tr("Keyboard", "Klavye")
            "studio:photo" -> "launch_photocraft" to "PhotoCraft"
            "studio:film" -> "launch_filmcraft" to "FilmCraft"
            "studio:sound" -> "launch_soundcraft" to "SoundCraft"
            "studio" -> "launch_studio" to "Studio"
            "camera" -> "launch_camera" to tr("Camera", "Kamera")
            "maps" -> "launch_maps" to tr("Maps", "Haritalar")
            // SetEdit's own white gear on black in recents (it showed a dark Fluent picture)
            "setedit" -> "launch_setedit" to "SetEdit"
            else -> return
        }
        val id = resources.getIdentifier(res, "drawable", packageName)
        runCatching {
            // the icon of the tool's launcher entry that is switched on (the icon set picked for it: glass, colours...), else its own picture;
            // vector pictures are drawn into a bitmap too (BitmapFactory read them as nothing, so Office and Studio showed Pulse's logo)
            val pm = packageManager
            val entry = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(packageName), 0)
                .firstOrNull { it.activityInfo.targetActivity?.let { t -> t.endsWith("ExtraToolActivity") || t.endsWith("MapsActivity") } == true && routeOf(Intent().setClassName(packageName, it.activityInfo.name)) == route }
            val dr = com.umutk.pulse.extras.gamehub.GameHubIcon.of(this, packageName, entry?.activityInfo?.name ?: if (route == "gamehub") ".GameHubLauncher" else null) ?: entry?.loadIcon(pm) ?: (if (id != 0) androidx.core.content.ContextCompat.getDrawable(this, id) else null) ?: return
            val bmp = android.graphics.Bitmap.createBitmap(192, 192, android.graphics.Bitmap.Config.ARGB_8888)
            dr.setBounds(0, 0, 192, 192); dr.draw(android.graphics.Canvas(bmp))
            @Suppress("DEPRECATION") setTaskDescription(android.app.ActivityManager.TaskDescription(label, bmp))
        }
    }

    /** An archive (zip, 7z, rar, tar and the compressed tars) by its type or by its name. */
    private fun archiveIntent(i: Intent): Boolean {
        val t = i.type.orEmpty().lowercase()
        if (t.contains("zip") || t.contains("7z") || t.contains("rar") || t.contains("tar") || t.contains("gzip") || t.contains("bzip") || t.contains("x-xz") || t.contains("zstd") || t.contains("lzma")) return true
        val u = i.data ?: return false
        val name = (if (u.scheme == "content") runCatching {
            contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull() else null) ?: u.lastPathSegment.orEmpty()
        val n = name.lowercase()
        return listOf(".zip", ".7z", ".rar", ".tar", ".gz", ".tgz", ".bz2", ".xz", ".zst", ".7z.001", ".zip.001").any { n.endsWith(it) }
    }

    private fun routeOf(i: Intent): String {
        val n = i.component?.className.orEmpty()
        return when {
            n.endsWith("MusicLauncher") -> "music"
            n.endsWith("VideoLauncher") -> "video"
            n.endsWith("WhiteNoiseLauncher") -> "whitenoise"
            n.endsWith("VoiceLauncher") -> "voice"
            n.endsWith("NotesLauncher") -> "notes"
            n.endsWith("WeatherLauncher") -> "weather"
            n.endsWith("AiLauncher") -> "ai"
            n.endsWith("PaintLauncher") -> "paint"
            n.endsWith("BrowserLauncher") -> "browser"
            n.endsWith("OfficeLauncher") -> "office"
            n.endsWith("CalculatorLauncher") -> "calculator"
            n.endsWith("TerminalLauncher") -> "terminal"
            n.endsWith("CodeLauncher") || n.endsWith("CodeOpenActivity") -> "code"
            n.endsWith("ClockLauncher") -> "clock"
            n.endsWith("UcuzBulLauncher") -> "ucuzbul"
            n.endsWith("RotaBulLauncher") -> "rotabul"
            n.endsWith("RoutineLauncher") -> "routines"
            n.endsWith("TtLiteLauncher") -> "ttlite"
            n.endsWith("TcMiniLauncher") -> "tcmini"
            n.endsWith("TempMailLauncher") -> "tempmail"
            n.endsWith("BookmarksLauncher") -> "bookmarks"
            n.endsWith("EbookLauncher") -> "ebook"
            n.endsWith("MessagesLauncher") || n.endsWith("MsgComposeLauncher") || n.endsWith("MsgComposeActivity") || n.endsWith("MsgBubbleActivity") -> "messages"
            n.endsWith("AiBubbleActivity") || n.endsWith("AiFloatChatActivity") -> "ai"
            n.endsWith("ScreenRecLauncher") -> "screenrec"
            n.endsWith("NotifHistLauncher") -> "notifhist"
            n.endsWith("ExtraStoreLauncher") -> "extrastore"
            n.endsWith("LocalSendLauncher") -> "localsend"
            n.endsWith("PaletteLauncher") -> "palette"
            n.endsWith("BlackOutLauncher") -> "blackout"
            n.endsWith("PanelsLauncher") -> "panels"
            n.endsWith("GameHubLauncher") -> "gamehub"
            n.endsWith("HealthLauncher") -> "health"
            n.endsWith("WidgetsLauncher") -> "widgets"
            n.endsWith("ToolkitLauncher") -> "toolkit"
            n.endsWith("IslandLauncher") -> "island"
            n.endsWith("SetEditLauncher") -> "setedit"
            n.endsWith("KeyboardLauncher") || n.endsWith("KeyboardSettingsActivity") -> "keyboard"
            n.endsWith("PhotoCraftLauncher") -> "studio:photo"
            n.endsWith("FilmCraftLauncher") -> "studio:film"
            n.endsWith("SoundCraftLauncher") -> "studio:sound"
            n.endsWith("StudioLauncher") -> "studio"
            n.endsWith("YtxSeriesActivity") -> "series"
            n.endsWith("CameraLauncher") || n.endsWith("CameraActivity") -> "camera"
            n.endsWith("MapsLauncher") || n.endsWith("MapsActivity") -> "maps"
            // another app's launcher entry (Files, Calendar, Contacts, Photos...) is never the music player: it must not match the "already open" check
            n.endsWith("Launcher") -> n.substringAfterLast('.')
            else -> i.getStringExtra("route") ?: "music"
        }
    }
}

/** The keyboard's settings, started by the system's keyboard list (the gear of the input method). */
class KeyboardSettingsActivity : ExtraToolActivity()

/**
 * A page of Pulse opened from YTXTube (Series and movies): it sits in YTXTube's own task (same affinity, no document of its own), so Back returns to YTXTube
 * and the recent apps show one YTXTube card, not a separate Pulse one.
 */
class YtxSeriesActivity : ExtraToolActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        takeShow(intent)
        super.onCreate(savedInstanceState)
    }
    override fun onNewIntent(intent: android.content.Intent) { super.onNewIntent(intent); takeShow(intent) }
    /** A title chosen in YTXTube's Downloads page: the page opens on its seasons (or its Watch button for a film). */
    private fun takeShow(i: android.content.Intent?) {
        val id = i?.getStringExtra("showId") ?: return
        com.umutk.pulse.features.SeasonDl.pendingShow = com.umutk.pulse.features.SeasonDl.Show(id, i.getStringExtra("showName").orEmpty(), i.getStringExtra("showYear").orEmpty(), i.getStringExtra("showPoster").orEmpty(), i.getStringExtra("showKind") ?: "series")
    }
}

/**
 * Camera as the phone's camera app: another app's "take a photo / record a clip" request, the camera key and the double press of the power key land here.
 * It is not a document of its own, so a capture request returns its picture to the app that asked.
 */
class CameraActivity : ExtraToolActivity()

/**
 * The street seen from the ground (the game above all) in a process of its own: all the memory a process may have is the street's alone, the map with its tiles
 * keeps none of it back, and what goes wrong in one does not take the other along.
 */
class StreetActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Cfg.load(this); Opt.load(this); androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0xFF000000.toInt()))
        val at = intent.getDoubleExtra("lat", Double.NaN) to intent.getDoubleExtra("lon", Double.NaN); if (at.first.isNaN() || at.second.isNaN()) { finish(); return }
        runCatching { com.umutk.pulse.extras.maps.Tekulas.init(applicationContext); com.umutk.pulse.extras.maps.MapKeys.init(applicationContext); com.umutk.pulse.extras.maps.Iett.init(applicationContext) }
        MapsLook.apply(this)
        setContent { LookHost(lookId = MapsLook.get(this)) {
            androidx.activity.compose.BackHandler { finish() }
            com.umutk.pulse.extras.maps.MapStreet.View(at) { finish() }
        } }
    }
    companion object {
        /** Opens it over the map; false when it could not be. */
        fun open(c: android.content.Context, at: Pair<Double, Double>): Boolean = runCatching { c.startActivity(Intent(c, StreetActivity::class.java).putExtra("lat", at.first).putExtra("lon", at.second).also { if (c !is android.app.Activity) it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }) }.isSuccess
    }
}

/** Maps as the phone's map app: geo:, navigation and map links open here on their place or route. */
class MapsActivity : ExtraToolActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        if (savedInstanceState == null && intent.getBooleanExtra("autostart", false)) com.umutk.pulse.features.watch.MapWatch.autoStart = true
        super.onCreate(savedInstanceState)
    }
    /** Maps is open already and another place or route is asked for: the window starts over on it. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(com.umutk.pulse.extras.maps.MapNavNotif.SMALL, false)) { shrink = true; return }
        if (intent.getBooleanExtra(com.umutk.pulse.extras.maps.RideAlarm.WAKE, false)) { wake(); return }
        if (intent.data == null && intent.action != Intent.ACTION_SEND) return
        if (intent.getBooleanExtra("autostart", false)) com.umutk.pulse.features.watch.MapWatch.autoStart = true
        setIntent(intent); recreate()
    }
    /** The get-off alarm: the map with its card is seen on the locked phone as well, until it is answered. */
    @Suppress("DEPRECATION")
    private fun wake() { if (android.os.Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) } else window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON) }
    // asked for on the navigation's notification: the small window can only be made once Maps is in front
    private var shrink = false
    override fun onResume() {
        super.onResume()
        if (shrink) { shrink = false; window.decorView.post { if (com.umutk.pulse.extras.maps.MapNavNotif.active) onUserLeaveHint() } }
    }
    // a navigation in progress goes on in a small floating window when the person leaves, like Google Maps
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (com.umutk.pulse.extras.maps.MapNavNotif.active && android.os.Build.VERSION.SDK_INT >= 26) runCatching {
            enterPictureInPictureMode(android.app.PictureInPictureParams.Builder().setAspectRatio(android.util.Rational(3, 4)).build())
        }
    }
}

/** The tool activity in a see-through window: the launcher's framed Pulse windows (see FramedWindow). */
class FramedToolActivity : ExtraToolActivity()

/**
 * Opens a tool page by its "route" extra. The tool pages start as documents of their own (each tap would add one more window to the recent apps), so
 * the one that is already open is brought to the front; only when there is none, a new one starts. A request for a sheet ("open") always starts a new one.
 */
class ToolOpenActivity : android.app.Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val route = intent.getStringExtra("route").orEmpty()
        val extras = intent.extras
        // a notification's request for a page of the music player is handed over in the process, so the open window is reused
        intent.getStringExtra("notif_open")?.let { if (route == "music") com.umutk.pulse.extras.music.MusicNav.request = it }
        val plain = extras == null || extras.keySet().all { it == "route" || (it == "notif_open" && route == "music") }
        val am = getSystemService(android.app.ActivityManager::class.java)
        // a card in the recents with no window left (the app was closed) is not brought forward: nothing would show, so a new one starts
        val open = if (plain && route.isNotEmpty()) am.appTasks.firstOrNull { t ->
            val b = t.taskInfo.baseIntent
            (android.os.Build.VERSION.SDK_INT < 29 || t.taskInfo.numActivities > 0) &&
            b.getStringExtra("route") == route || b.component?.className.orEmpty().let { n -> route == "music" && n.endsWith("MusicLauncher") }
        } else null
        if (open != null) open.moveToFront()
        else startActivity(Intent(this, ExtraToolActivity::class.java).also { i -> extras?.let { i.putExtras(it) } }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }
}
