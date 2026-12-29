package com.umutk.pulse.extras.launcher

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.umutk.pulse.Look
import com.umutk.pulse.Themes
import java.io.File
import java.util.Properties

/**
 * The launcher's own settings. Never written to Pulse's Cfg / Opt.
 * Kept in a plain file, not SharedPreferences: the launcher runs in its own process and keeps its SharedPreferences
 * cached, so a change saved from Pulse's process would never reach it (the look "did not change").
 */
object LauncherPrefs {
    var look by mutableStateOf("material")
    var vertical by mutableStateOf(false)
    var columns by mutableStateOf(5)
    var iconDp by mutableStateOf(48)
    /** Package names pinned to the dock, max 5. Empty = automatic (first 3 apps). */
    var dock by mutableStateOf<List<String>>(emptyList())
    var dockShown by mutableStateOf(true)
    var drawerIconDp by mutableStateOf(0)    // 0 = the home screen size
    var labelScale by mutableStateOf(100)    // icon label size on the home screen, percent
    var drawerColumns by mutableStateOf(5)
    /** "name" (A-Z), "installed" (newest first) or "opened" (last opened first; the only mode that records launches). */
    var sort by mutableStateOf("name")
    var hidden by mutableStateOf<Set<String>>(emptySet())
    /** Apps removed from the home screen/grid, kept visible in the app drawer. */
    var homeHidden by mutableStateOf<Set<String>>(emptySet())
    /** The icons of the Windows 7 notification area the person switched off (Control Panel > Notification Area Icons). */
    var trayHidden by mutableStateOf<Set<String>>(emptySet())
    var clock by mutableStateOf(false)
    /** The clock widget on the Windows desktops (on at first; the cross on it turns it off). */
    var desktopClock by mutableStateOf(false)
    /** A small shortcut arrow on desktop app icons (off by default). */
    var shortcutArrows by mutableStateOf(false)
    /** Windows 11 start button: the blue Windows 11 mark (false) or its four panes in the launcher's accent colour. */
    var startLogoAccent by mutableStateOf(false)
    /** The Windows 7 style notes gadget on the desktop (off at first). */
    var desktopNote by mutableStateOf(false)
    /** Off (the default): the home screen shows no app grid. Windows looks show the desktop shortcuts, the other looks the clock, widgets and dock; the apps are in the apps list. */
    var homeApps by mutableStateOf(false)
    /** Apps open in a window of their own on the Windows looks (the system's freeform windows); without that mode they open full screen as usual. */
    var windowed by mutableStateOf(true)
    var lockPortrait by mutableStateOf(false)
    var fullScreen by mutableStateOf(false)
    /** The Windows Phone look's dock on the left edge (off by default: the tiles cover the whole screen). */
    var wpSideDock by mutableStateOf(false)
    /** Linux looks: the panels, menus and windows let the wallpaper show through (off: solid dark grey, the default). */
    var linuxGlass by mutableStateOf(false)
    /** Package -> time of the last launch; only filled while [sort] is "opened". */
    var usage by mutableStateOf<Map<String, Long>>(emptyMap())
    /** Wallpaper picked per look: index into Pulse's stock pictures for that look (see [LauncherWallpaper]). */
    var walls by mutableStateOf<Map<String, Int>>(emptyMap())
    /** Widgets on the home screen, one "id|package|class" each (see LauncherWidgets). */
    var widgets by mutableStateOf<List<String>>(emptyList())
    private const val WALL = "wall."
    val DESKTOP_DEFAULT = setOf("pulse:pc", "pulse:recycle", "pulse:files", "pulse:settings", "pulse:winsettings")

    /** The desktop shortcuts that show on the Windows desktops: This PC, Recycle Bin and File Explorer until others are switched on in the settings. */
    /** The round buttons at the top right of the home screen (apps, task manager, settings); off by default: the settings are in the long press menu. */
    var topChips by mutableStateOf(false)
    /** Windows Phone looks: true = coloured live tiles, false (default) = plain icons with the name under them. */
    var phoneTiles by mutableStateOf(true)
    // ---- more things to set (Launcher settings > Extras) ----
    /** Double tap on an empty part of the home locks the screen. */
    var gestureLock by mutableStateOf(false)
    /** Swipe down on the home opens the notification shade. */
    var swipeDownShade by mutableStateOf(false)
    /** Swipe up on the home opens the apps list. */
    var swipeUpApps by mutableStateOf(false)
    /** Shape of the app pictures: squircle (default), circle, rounded, square. */
    var iconShape by mutableStateOf("oneui")
    /** Wallpaper: darkening 0..70 percent, blur 0..24 dp, and a different stock picture each day. */
    var wallDim by mutableStateOf(0)
    /** How see-through the Windows 11 taskbar and Start menu are, 0 (solid) to 80 percent. */
    var glass by mutableStateOf(0)
    var wallBlur by mutableStateOf(0)
    /** Sound effects: the look's start-up chime and a click when something opens. */
    var sounds by mutableStateOf(true)
    var wallDaily by mutableStateOf(false)
    /** A wallpaper file chosen from the "more wallpapers" packs (path); empty: the look's stock pictures. */
    var wallFile by mutableStateOf("")
    /** The person's own picture for the turned phone (the one in [wallFile] is for the phone held upright); with only one chosen, it serves both. */
    var wallFileLand by mutableStateOf("")
    /** A moving wallpaper (a video or a GIF the person picked), copied into the launcher's files; it takes the place of the picture while it is set. */
    var wallLive by mutableStateOf("")
    /** The screen stays on while the home is shown. */
    var keepOn by mutableStateOf(false)
    /** A short tick on a long press. */
    var haptic by mutableStateOf(true)
    /** The apps list opens with the keyboard on its search field. */
    var searchFocus by mutableStateOf(false)
    /** The taskbar clock: 24-hour or 12-hour, and the date as dmy / mdy / ymd. */
    var clock24 by mutableStateOf(true)
    var dateFmt by mutableStateOf("dmy")
    /** The desktop clock card shows seconds. */
    var clockSeconds by mutableStateOf(false)
    /** The desktop gadgets (clock, notes, widgets) cannot be moved or removed by accident. */
    var lockLayout by mutableStateOf(false)
    /** Where each widget sits on the Windows desktops: "x,y,w,h" in dp, by widget id. */
    var widgetPos by mutableStateOf<Map<Int, String>>(emptyMap())
    var desktopOn by mutableStateOf(DESKTOP_DEFAULT)
    // ---- the home screen in the way Nova Launcher sets it up ----
    /** Rows of the home grid (the columns are [columns]). */
    var rows by mutableStateOf(4)
    /** How the pages move: "simple", "cube", "zoom", "stack" or "flip". */
    var pageEffect by mutableStateOf("simple")
    /** The dots under the home pages. */
    var pageDots by mutableStateOf(true)
    /** Icons the dock can hold, 3..7. */
    var dockCount by mutableStateOf(5)
    /** A folder's picture: "grid" (2x2), "line" (three in a row), "stack" (piled up). */
    var folderStyle by mutableStateOf("grid")
    /** Badges: "number" (the count) or "dot" (a plain dot). */
    var badgeStyle by mutableStateOf("number")
    /** The names under the home icons and folders. */
    var labels by mutableStateOf(true)
    /** The Office Assistant (Clippy) sits at the bottom right of the Windows 95 and XP desktops. */
    var clippy by mutableStateOf(true)
    /** The Windows looks show their own boot screen and sign-in screen when the launcher starts (both on by default, with the look's start-up sound). */
    var bootScreen by mutableStateOf(true)
    /** True: the boot and sign-in screens show at every start; false (default): only now and then, so they stay a surprise. */
    var bootEvery by mutableStateOf(false)
    var loginScreen by mutableStateOf(true)
    /** Swipe down on the home opens the quick search (when the shade is not set for it). */
    var swipeDownSearch by mutableStateOf(false)
    /** The surprise screens of the start: now and then a BIOS screen, very rarely a fake blue screen (only with the boot screen on). */
    var bootEggs by mutableStateOf(true)
    /** The order of the actions in the menu of an app (empty: the default order) and the ones switched off. */
    var menuOrder by mutableStateOf<List<String>>(emptyList())
    var menuOff by mutableStateOf<Set<String>>(emptySet())
    /** The "At a glance" line under the home clock: next alarm, next calendar event, battery. */
    var glance by mutableStateOf(true)
    /** Windows: the taskbar hides itself and comes back from the screen edge, as "Automatically hide the taskbar". */
    var taskbarAutoHide by mutableStateOf(false)
    /** The apps list of the phone looks as one A-Z list with a letter strip at the edge (off: the store groups). */
    var drawerAz by mutableStateOf(true)
    /** What a double tap, a long swipe up and a long swipe down on the home do: one of [GESTURE_ACTIONS]. */
    var gDouble by mutableStateOf("none")
    /** Two-finger gestures of the home (Smart Launcher's): pinch in and pinch out. */
    var gPinchIn by mutableStateOf("none")
    var gPinchOut by mutableStateOf("none")
    /** More gestures by name: three fingers (tri_up/down/left/right) and a drag on the home clock (clock_up/down/left/right, clock_tap): one of [GESTURE_ACTIONS] each. */
    var gx by mutableStateOf<Map<String, String>>(emptyMap())
    /** The page the home opens on and goes back to with the home button (0 = the first). */
    // ---- Nova- and Smart Launcher-style extras ----
    /** Each placed widget has a page of its own on the home screen (swipe between them), instead of one scrolling row. */
    var widgetPages by mutableStateOf(false)
    /** The pages of widgets (and the home pages) go round: after the last one comes the first. */
    var loopScroll by mutableStateOf(false)
    /** Alt+Tab of a keyboard is taken by the launcher's own window switcher (Android's app switch is blocked while the launcher is in front). On by default. */
    var blockAltTab by mutableStateOf(true)
    /** A window dragged to the side edge snaps to a half of the screen (the top edge maximises it). Off by default; Settings turns it on. */
    var dragSnap by mutableStateOf(false)
    /** A small window lays its page out at the width of a phone and shows it scaled down, so more of the page is in view. On by default. */
    var fitWindows by mutableStateOf(true)
    /** The Material dock and search field as frosted glass (see-through, a light edge) and how solid the dock is, 20..100 percent. */
    var dockGlass by mutableStateOf(false)
    /** Windows desktop and File Explorer icons: "colour" (Fluent pictures, default) or "line"; the Pulse app's own icon style does not change them. */
    var deskIcons by mutableStateOf("colour")
    var dockAlpha by mutableStateOf(100)
    /** App names under the icons may take two lines. */
    var twoLineLabels by mutableStateOf(false)
    /** Another grid for the turned phone (0 = the same as upright). */
    var landColumns by mutableStateOf(0)
    var landRows by mutableStateOf(0)
    /** Apps not opened for this many days are left out of the apps list (0 = off); the folders, the dock and the home screen still find them. */
    var hideUnusedDays by mutableStateOf(0)
    /** A copy of these settings is kept every day (the last seven). */
    var dailyBackup by mutableStateOf(false)
    /** The web search of the launcher: google, duckduckgo, bing, brave, yandex or startpage. */
    var searchEngine by mutableStateOf("google")
    /** The old Windows looks (95, XP, 7) keep to their originals: none of the newer extras (smart folders, tap animations, going round) touch them. */
    val classicWin: Boolean get() = look == "win95" || look == "xp" || look == "win7"
    /** What an icon does when it is tapped: none, zoom, flip, rotate or bounce. */
    var iconAnim by mutableStateOf("none")
    /** The phone's wallpaper slides a little as the pages are swiped (the Material looks, which show it). */
    var wallScroll by mutableStateOf(false)
    /** The size the person gave a placed widget (widget id -> "width,height" in dp); a widget without one has the size its maker asked for. */
    var widgetSizes by mutableStateOf<Map<String, String>>(emptyMap())
    /** Windows 11: the black of the apps in windows is see-through (dark glass over the blurred desktop) instead of solid. */
    var glassApps by mutableStateOf(true)
    /** The items of the Win+X menu, in the order shown (keys of WINX_KEYS); empty = all of them in their usual order. */
    var winX by mutableStateOf("")
    /** Smart folders: the apps list gathers the apps of each store category (games, media, communication ...) into a folder by itself, new apps join on their own. */
    var smartFolders by mutableStateOf(false)
    /** Two fingers swiped together on the home: up, down, left, right (a gesture action each; "none" by default). */
    var gDualUp by mutableStateOf("none")
    var gDualDown by mutableStateOf("none")
    var gDualLeft by mutableStateOf("none")
    var gDualRight by mutableStateOf("none")
    var homePage by mutableStateOf(0)
    var gUp by mutableStateOf("none")
    var gDown by mutableStateOf("none")
    /** Notification counts on the app pictures. */
    var badges by mutableStateOf(true)
    /** The package of the installed icon pack that draws the app pictures; empty = the apps' own. */
    var iconPack by mutableStateOf("")
    /** The name the Start menu shows for this phone (empty: the phone's model). */
    var deviceName by mutableStateOf("")
    /** The order of the home grid: "app:<package>" and "f:<folder id>" entries; apps not listed follow in the usual order. */
    /** Things put on the home screen by hand: "file:<path>" (a file, a picture or a folder) and "app:<package>". */
    var links by mutableStateOf<List<String>>(emptyList())
    var homeOrder by mutableStateOf<List<String>>(emptyList())
    /** Folders of the home grid: id -> "name|package,package". */
    var folders by mutableStateOf<Map<String, String>>(emptyMap())
    /** Ids of folders that are not shown on the home screen (only in the apps list). */
    var folderOff by mutableStateOf<Set<String>>(emptySet())
    /** Windows Phone tiles: the size an app was given ("s", "m" or "w"), and the layout for the rest ("auto", "medium", "small"). */
    var tileSizes by mutableStateOf<Map<String, String>>(emptyMap())
    var tileMode by mutableStateOf("auto")
    /** Where each desktop shortcut sits on the Windows desktops: "x,y" in dp, by shortcut id. */
    var iconPos by mutableStateOf<Map<String, String>>(emptyMap())
    /** true (the default): desktop icons sit on a grid of [deskCols] x [deskRows] cells; false: they stay exactly where they are put down. */
    var snapIcons by mutableStateOf(true)
    /** true (the default): a widget's place and size follow the same grid; false: it is put and sized wherever the finger leaves it. */
    var snapWidgets by mutableStateOf(true)
    /** The search of the start menu also finds people of the contacts, with a button that calls them at once (off by default). */
    var searchContacts by mutableStateOf(false)
    /** The Windows 11 Start menu shows the phone companion panel on its right (always on a turned screen; this turns it on upright too). */
    var phonePanel by mutableStateOf(false)
    /** The launcher's own accent colour (the Windows 11 look): off, it follows the look; on, [accentArgb]. Not Pulse's accent: the launcher keeps its own. */
    // the launcher's own accent is on by default, in Windows blue (not the app's accent)
    var accentOn by mutableStateOf(true)
    var accentArgb by mutableStateOf(0xFF0067C0.toInt())
    /** Grid: an icon with no place of its own fills the first free cell (true) or goes after the last one used (false, the default), and a place once given is kept, so nothing moves up into a gap. */
    var fillGaps by mutableStateOf(false)
    /** The desktop grid: columns and rows upright (4 x 8 by default) and turned (8 x 4). */
    var deskColsPort by mutableStateOf(4)
    var deskRowsPort by mutableStateOf(8)
    var deskColsLand by mutableStateOf(8)
    var deskRowsLand by mutableStateOf(4)
    /** The names the user gave to apps (package -> name), shown in every list of the launcher. */
    var names by mutableStateOf<Map<String, String>>(emptyMap())
    /** The room between the desktop icons, as a percent of the grid cell (smaller packs them closer). */
    var iconSpace by mutableStateOf(110)
    /** Extra blur: the flyouts and the Windows 11 taskbar show the desktop picture blurred behind a tint in every Windows look; [blurAmt] is the blur in dp. */
    var blurAll by mutableStateOf(true)
    /** The glass of the Windows 11 taskbar, flyouts and menus: "pulse" (the blurred picture, as it was), "dark", "soft" (a little blur) or "clear". */
    var glassStyle by mutableStateOf("pulse")
    /** "Windows Material" (glassStyle "material"): the tone from -100 (darker) over 0 to +100 (lighter), and how see-through it is (0 solid ... 90 almost clear). */
    var matTone by mutableStateOf(0)
    var matClear by mutableStateOf(45)
    var blurAmt by mutableStateOf(30)
    /** On Windows desktops Pulse's own apps open in windows of the desktop (the default); off: each opens as an app of its own, full screen. */
    var windowedApps by mutableStateOf(true)
    /** The look of Pulse's apps in those windows: "desktop" (the launcher's look, the default) or "own" (the look each app keeps). */
    var windowLook by mutableStateOf("desktop")
    /** The free places (dp, "x,y") of the icons while [snapIcons] is off. */
    var iconFree by mutableStateOf<Map<String, String>>(emptyMap())

    /**
     * The Linux desktop's own settings (and the pointer's, shared with the Windows looks), as "key" -> text: the Kali desktop (xfce/kde), the workspaces,
     * the bottom dock, the boot and login screens, the terminal, the cursor and the mouse. Saved as "lx.key".
     */
    var lx by mutableStateOf<Map<String, String>>(emptyMap())
    fun lxStr(k: String, def: String): String = lx[k] ?: def
    fun lxInt(k: String, def: Int): Int = lx[k]?.toIntOrNull() ?: def
    fun lxOn(k: String, def: Boolean): Boolean = lx[k]?.let { it == "true" } ?: def
    fun setLx(c: Context, k: String, v: Any) { lx = lx + (k to v.toString()); save(c) }

    // Mint's default is the one Mint 22 ships (the green tiles with the ring), Debian's Debian 13's Ceratopsian; the others start at their first
    fun wallIndex(look: String): Int = walls[look] ?: when (look) { "linuxmint" -> 2; "ubuntu" -> 1; "debian" -> DEBIAN_DEFAULT_WALL; "kali" -> if (Plasma.on("kali")) 9 else 0; else -> 0 }
    fun setWallIndex(look: String, i: Int) { walls = walls + (look to i); wallFile = ""; if ("mix.$look" in lx) lx = lx + ("mix.wall.$look" to "false"); if (lxOn("sky.wall", false)) lx = lx + ("sky.wall" to "false") }

    private const val FILE = "launcher.properties"
    private const val USE = "use."

    private fun file(c: Context) = File(c.filesDir, FILE)

    private fun list(s: String?) = s.orEmpty().split(',').filter { it.isNotBlank() }

    /** The apps hidden in the launcher, read straight from its file: other places that list apps (the keyboard's app panel, search) leave them out too. */
    fun hiddenNow(c: Context): Set<String> = runCatching {
        val p = Properties(); val f = file(c)
        if (f.exists()) f.inputStream().use { p.load(it) } else return@runCatching c.getSharedPreferences("launcher", Context.MODE_PRIVATE).getString("hidden", "").orEmpty().split(',').filter { it.isNotBlank() }.toSet()
        list(p.getProperty("hidden")).toSet()
    }.getOrDefault(emptySet())

    fun load(c: Context) {
        val p = Properties()
        // the file is read on every load: nothing is cached between processes
        val f = file(c)
        if (f.exists()) runCatching { f.inputStream().use { p.load(it) } }
        // first start after the change: keep the settings saved in the old SharedPreferences file
        else c.getSharedPreferences("launcher", Context.MODE_PRIVATE).all.forEach { (k, v) -> if (v != null) p.setProperty(k, v.toString()) }
        fromProps(c, p)
        synchronized(this) { snap = Properties().apply { putAll(p) } }
    }

    /**
     * What this process last read or wrote. The launcher (its own process) and Pulse's settings (the main process) share one file: a save writes only the
     * keys this process changed since then, and keeps what the other process wrote meanwhile. Before, the whole in-memory copy was written, so a process
     * holding an old copy (the launcher recording an app launch, the daily backup) put the old look and choices back: the home screen kept reverting.
     */
    private var snap: Properties? = null

    private fun fromProps(c: Context, p: Properties) {
        look = p.getProperty("look") ?: "material"
        vertical = p.getProperty("vertical") == "true"
        columns = p.getProperty("columns")?.toIntOrNull() ?: 5
        iconDp = p.getProperty("iconDp")?.toIntOrNull() ?: 48
        drawerIconDp = p.getProperty("drawerIconDp")?.toIntOrNull() ?: 0; labelScale = p.getProperty("labelScale")?.toIntOrNull()?.coerceIn(60, 160) ?: 100
        dock = list(p.getProperty("dock")).take(7)
        dockShown = p.getProperty("dockShown") != "false"
        drawerColumns = p.getProperty("drawerColumns")?.toIntOrNull() ?: 5
        sort = p.getProperty("sort") ?: "name"
        hidden = list(p.getProperty("hidden")).toSet(); homeHidden = list(p.getProperty("homeHidden")).toSet(); trayHidden = list(p.getProperty("trayHidden")).toSet()
        topChips = p.getProperty("topChips") == "true"
        shortcutArrows = p.getProperty("shortcutArrows") == "true"
        // "phoneTilesOn": the tiles are on unless switched off; an old "phoneTiles=false" (written while the tiles were off by default) does not count
        phoneTiles = p.getProperty("phoneTilesOn") != "false"
        tileMode = p.getProperty("tileMode") ?: "auto"
        tileSizes = p.stringPropertyNames().filter { it.startsWith("tile.") }.associate { it.removePrefix("tile.") to p.getProperty(it) }
        rows = p.getProperty("rows")?.toIntOrNull()?.coerceIn(3, 8) ?: 4; pageEffect = p.getProperty("pageEffect") ?: "simple"; pageDots = p.getProperty("pageDots") != "false"
        dockCount = p.getProperty("dockCount")?.toIntOrNull()?.coerceIn(3, 7) ?: 5; folderStyle = p.getProperty("folderStyle") ?: "grid"; badgeStyle = p.getProperty("badgeStyle") ?: "number"; labels = p.getProperty("labels") != "false"
        clippy = p.getProperty("clippy") != "false"; bootScreen = p.getProperty("bootScreen2") != "false"; loginScreen = p.getProperty("loginScreen2") != "false"; swipeDownSearch = p.getProperty("swipeDownSearch") != "false"; badges = p.getProperty("badges") != "false"; iconPack = p.getProperty("iconPack").orEmpty(); widgetPages = p.getProperty("widgetPages") == "true"; loopScroll = p.getProperty("loopScroll") == "true"; blockAltTab = p.getProperty("blockAltTab") != "false"; dragSnap = p.getProperty("dragSnap") == "true"; fitWindows = p.getProperty("fitWindows") != "false"; dockGlass = p.getProperty("dockGlass") == "true"; deskIcons = p.getProperty("deskIcons") ?: "colour"; dockAlpha = p.getProperty("dockAlpha")?.toIntOrNull()?.coerceIn(20, 100) ?: 100; twoLineLabels = p.getProperty("twoLineLabels") == "true"; landColumns = p.getProperty("landColumns")?.toIntOrNull() ?: 0; landRows = p.getProperty("landRows")?.toIntOrNull() ?: 0; hideUnusedDays = p.getProperty("hideUnusedDays")?.toIntOrNull() ?: 0; dailyBackup = p.getProperty("dailyBackup") == "true"; searchEngine = p.getProperty("searchEngine") ?: "google"; iconAnim = p.getProperty("iconAnim") ?: "none"; wallScroll = p.getProperty("wallScroll") == "true"; glassApps = p.getProperty("glassApps") != "false"; winX = p.getProperty("winX").orEmpty(); smartFolders = p.getProperty("smartFolders") == "true"; gDualUp = p.getProperty("gDualUp") ?: "none"; gDualDown = p.getProperty("gDualDown") ?: "none"; gDualLeft = p.getProperty("gDualLeft") ?: "none"; gDualRight = p.getProperty("gDualRight") ?: "none"; gx = p.stringPropertyNames().filter { it.startsWith("gx.") }.associate { it.removePrefix("gx.") to p.getProperty(it) }
        homeOrder = p.getProperty("homeOrder").orEmpty().split(',').filter { it.isNotBlank() }
        links = p.getProperty("links").orEmpty().split('|').filter { it.isNotBlank() }
        folderOff = p.getProperty("folderOff").orEmpty().split(',').filter { it.isNotBlank() }.toSet()
        widgetSizes = p.stringPropertyNames().filter { it.startsWith("wsize.") }.associate { it.removePrefix("wsize.") to p.getProperty(it) }
        folders = p.stringPropertyNames().filter { it.startsWith("folder.") }.associate { it.removePrefix("folder.") to p.getProperty(it) }
        iconPos = p.stringPropertyNames().filter { it.startsWith("ipos.") }.associate { it.removePrefix("ipos.") to p.getProperty(it) }
        snapIcons = p.getProperty("snapIcons3") != "false"; snapWidgets = p.getProperty("snapWidgets") != "false"; searchContacts = p.getProperty("searchContacts") == "true"; phonePanel = p.getProperty("phonePanel") == "true"; fillGaps = p.getProperty("fillGaps") == "true"
        accentOn = p.getProperty("accentOn")?.let { it == "true" } ?: true; accentArgb = p.getProperty("accentArgb")?.toIntOrNull() ?: 0xFF0067C0.toInt()
        // a tablet has far more room: its grid starts finer (turned 16 x 8, upright 6 x 12), so an icon can sit between two others; a phone keeps 4 x 8 and 8 x 4
        val tab = c.resources.configuration.smallestScreenWidthDp >= 600
        deskColsPort = p.getProperty("deskColsPort")?.toIntOrNull()?.coerceIn(2, 16) ?: if (tab) 6 else 4; deskRowsPort = p.getProperty("deskRowsPort")?.toIntOrNull()?.coerceIn(2, 24) ?: if (tab) 12 else 8
        deskColsLand = p.getProperty("deskColsLand")?.toIntOrNull()?.coerceIn(2, 24) ?: if (tab) 16 else 8; deskRowsLand = p.getProperty("deskRowsLand")?.toIntOrNull()?.coerceIn(2, 16) ?: if (tab) 8 else 4
        glassStyle = p.getProperty("glassStyle")?.takeIf { it in setOf("pulse", "dark", "soft", "clear", "material") } ?: "pulse"; matTone = p.getProperty("matTone")?.toIntOrNull()?.coerceIn(-100, 100) ?: 0; matClear = p.getProperty("matClear")?.toIntOrNull()?.coerceIn(0, 90) ?: 45; blurAll = p.getProperty("blurAll") != "false"; blurAmt = p.getProperty("blurAmt")?.toIntOrNull()?.coerceIn(0, 60) ?: 30
        bootEvery = p.getProperty("bootEvery") == "true"
        taskbarAutoHide = p.getProperty("taskbarAutoHide") == "true"
        iconSpace = p.getProperty("iconSpace2")?.toIntOrNull()?.coerceIn(60, 160) ?: 110
        windowedApps = p.getProperty("windowedApps") != "false"
        windowLook = p.getProperty("windowLook") ?: "desktop"
        names = p.stringPropertyNames().filter { it.startsWith("lname.") }.associate { it.removePrefix("lname.") to p.getProperty(it) }
        iconFree = p.stringPropertyNames().filter { it.startsWith("ifree.") }.associate { it.removePrefix("ifree.") to p.getProperty(it) }
        gestureLock = p.getProperty("gestureLock") == "true"; swipeDownShade = p.getProperty("swipeDownShade") == "true"; swipeUpApps = p.getProperty("swipeUpApps") == "true"
        // the chosen actions; from the older switches when the choice was never made
        menuOrder = p.getProperty("menuOrder").orEmpty().split(",").filter { it.isNotBlank() }; menuOff = p.getProperty("menuOff").orEmpty().split(",").filter { it.isNotBlank() }.toSet()
        bootEggs = p.getProperty("bootEggs") != "false"; drawerAz = p.getProperty("drawerAz") != "false"; glance = p.getProperty("glance") != "false"
        gDouble = p.getProperty("gDouble") ?: if (gestureLock) "lock" else "none"
        gPinchIn = p.getProperty("gPinchIn") ?: "none"; gPinchOut = p.getProperty("gPinchOut") ?: "none"; homePage = p.getProperty("homePage")?.toIntOrNull() ?: 0
        gUp = p.getProperty("gUp") ?: if (swipeUpApps) "apps" else "none"
        gDown = p.getProperty("gDown") ?: if (swipeDownShade) "shade" else if (swipeDownSearch) "search" else "none"
        iconShape = p.getProperty("iconShape") ?: "oneui"; sounds = p.getProperty("sounds") != "false"; wallDim = p.getProperty("wallDim")?.toIntOrNull() ?: 0; wallBlur = p.getProperty("wallBlur")?.toIntOrNull() ?: 0; glass = p.getProperty("glass")?.toIntOrNull()?.coerceIn(0, 80) ?: 0
        wallDaily = p.getProperty("wallDaily") == "true"; wallFile = p.getProperty("wallFile").orEmpty(); wallLive = p.getProperty("wallLive").orEmpty(); wallFileLand = p.getProperty("wallFileLand").orEmpty(); keepOn = p.getProperty("keepOn") == "true"; haptic = p.getProperty("haptic") != "false"; searchFocus = p.getProperty("searchFocus") == "true"
        clock24 = p.getProperty("clock24") != "false"; dateFmt = p.getProperty("dateFmt") ?: "dmy"; clockSeconds = p.getProperty("clockSeconds") == "true"; lockLayout = p.getProperty("lockLayout") == "true"
        desktopOn = p.getProperty("desktop")?.let { list(it).toSet() } ?: DESKTOP_DEFAULT
        // once: the settings (or the Control Panel) and the Store join the desktop of a launcher set up before they existed
        if (p.getProperty("desktopV2") == null) desktopOn = desktopOn + setOf("pulse:settings", "pulse:winsettings")
        // once: the Store is no longer on the desktop by itself (it is still one switch away in the launcher's settings)
        if (p.getProperty("desktopV3") == null) desktopOn = desktopOn - "pulse:store"
        clock = p.getProperty("clock") == "true"
        // off by default (no gadget comes by itself); the key is new so a clock switched on by the old default is off too, and only a choice made now stays
        desktopClock = p.getProperty("desktopClockOn") == "true"; startLogoAccent = p.getProperty("startLogoAccent") == "true"; deviceName = p.getProperty("deviceName").orEmpty()
        desktopNote = p.getProperty("desktopNote") == "true"
        homeApps = p.getProperty("homeApps") == "true"
        // other apps open in a window of the desktop by default (on a phone that has no windows they simply open as before)
        windowed = p.getProperty("windowed") != "false"
        lockPortrait = p.getProperty("lockPortrait") == "true"
        fullScreen = p.getProperty("fullScreen") == "true"
        wpSideDock = p.getProperty("wpSideDock") == "true"
        linuxGlass = p.getProperty("linuxGlass") == "true"
        usage = p.stringPropertyNames().filter { it.startsWith(USE) }
            .associate { it.removePrefix(USE) to (p.getProperty(it).toLongOrNull() ?: 0L) }
        widgets = p.getProperty("widgets").orEmpty().split(';').filter { it.isNotBlank() }
        widgetPos = p.stringPropertyNames().filter { it.startsWith("wpos.") }.mapNotNull { k -> k.removePrefix("wpos.").toIntOrNull()?.let { it to p.getProperty(k) } }.toMap()
        lx = p.stringPropertyNames().filter { it.startsWith("lx.") }.associate { it.removePrefix("lx.") to p.getProperty(it) }
        walls = p.stringPropertyNames().filter { it.startsWith(WALL) }
            .associate { it.removePrefix(WALL) to (p.getProperty(it).toIntOrNull() ?: 0) }
    }

    fun save(c: Context) {
        val p = Properties()
        p.setProperty("look", look); p.setProperty("vertical", vertical.toString())
        p.setProperty("columns", columns.toString()); p.setProperty("iconDp", iconDp.toString()); p.setProperty("drawerIconDp", drawerIconDp.toString()); p.setProperty("labelScale", labelScale.toString())
        p.setProperty("dock", dock.joinToString(",")); p.setProperty("dockShown", dockShown.toString())
        p.setProperty("drawerColumns", drawerColumns.toString()); p.setProperty("sort", sort)
        p.setProperty("menuOrder", menuOrder.joinToString(",")); p.setProperty("menuOff", menuOff.joinToString(",")); p.setProperty("bootEggs", bootEggs.toString()); p.setProperty("drawerAz", drawerAz.toString()); p.setProperty("glance", glance.toString()); p.setProperty("gDouble", gDouble); p.setProperty("gPinchIn", gPinchIn); p.setProperty("gPinchOut", gPinchOut); p.setProperty("homePage", homePage.toString()); p.setProperty("gUp", gUp); p.setProperty("gDown", gDown); p.setProperty("gestureLock", gestureLock.toString()); p.setProperty("swipeDownShade", swipeDownShade.toString()); p.setProperty("swipeUpApps", swipeUpApps.toString())
        p.setProperty("iconShape", iconShape); p.setProperty("wallDim", wallDim.toString()); p.setProperty("sounds", sounds.toString()); p.setProperty("wallBlur", wallBlur.toString()); p.setProperty("wallFileLand", wallFileLand); p.setProperty("glass", glass.toString()); p.setProperty("wallDaily", wallDaily.toString()); p.setProperty("wallFile", wallFile); p.setProperty("wallLive", wallLive)
        p.setProperty("keepOn", keepOn.toString()); p.setProperty("haptic", haptic.toString()); p.setProperty("searchFocus", searchFocus.toString())
        p.setProperty("clock24", clock24.toString()); p.setProperty("dateFmt", dateFmt); p.setProperty("clockSeconds", clockSeconds.toString()); p.setProperty("lockLayout", lockLayout.toString())
        p.setProperty("deviceName", deviceName); p.setProperty("phoneTilesOn", phoneTiles.toString()); p.setProperty("tileMode", tileMode); tileSizes.forEach { (k, v) -> p.setProperty("tile.$k", v) }; p.setProperty("topChips", topChips.toString()); p.setProperty("shortcutArrows", shortcutArrows.toString()); p.setProperty("desktop", desktopOn.joinToString(",")); p.setProperty("desktopV2", "1"); p.setProperty("desktopV3", "1"); p.setProperty("hidden", hidden.joinToString(",")); p.setProperty("homeHidden", homeHidden.joinToString(",")); p.setProperty("trayHidden", trayHidden.joinToString(",")); p.setProperty("clock", clock.toString()); p.setProperty("desktopClockOn", desktopClock.toString()); p.setProperty("startLogoAccent", startLogoAccent.toString()); p.setProperty("desktopNote", desktopNote.toString()); p.setProperty("homeApps", homeApps.toString()); p.setProperty("windowed", windowed.toString())
        p.setProperty("lockPortrait", lockPortrait.toString()); p.setProperty("fullScreen", fullScreen.toString()); p.setProperty("wpSideDock", wpSideDock.toString()); p.setProperty("linuxGlass", linuxGlass.toString())
        p.setProperty("rows", rows.toString()); p.setProperty("pageEffect", pageEffect); p.setProperty("pageDots", pageDots.toString()); p.setProperty("dockCount", dockCount.toString())
        p.setProperty("folderStyle", folderStyle); p.setProperty("badgeStyle", badgeStyle); p.setProperty("labels", labels.toString())
        p.setProperty("clippy", clippy.toString()); p.setProperty("bootScreen2", bootScreen.toString()); p.setProperty("loginScreen2", loginScreen.toString()); p.setProperty("swipeDownSearch", swipeDownSearch.toString()); p.setProperty("badges", badges.toString()); p.setProperty("iconPack", iconPack); p.setProperty("widgetPages", widgetPages.toString()); p.setProperty("loopScroll", loopScroll.toString()); p.setProperty("blockAltTab", blockAltTab.toString()); p.setProperty("dragSnap", dragSnap.toString()); p.setProperty("fitWindows", fitWindows.toString()); p.setProperty("dockGlass", dockGlass.toString()); p.setProperty("deskIcons", deskIcons); p.setProperty("dockAlpha", dockAlpha.toString()); p.setProperty("twoLineLabels", twoLineLabels.toString()); p.setProperty("landColumns", landColumns.toString()); p.setProperty("landRows", landRows.toString()); p.setProperty("hideUnusedDays", hideUnusedDays.toString()); p.setProperty("dailyBackup", dailyBackup.toString()); p.setProperty("searchEngine", searchEngine); p.setProperty("iconAnim", iconAnim); p.setProperty("wallScroll", wallScroll.toString()); p.setProperty("glassApps", glassApps.toString()); p.setProperty("winX", winX); p.setProperty("smartFolders", smartFolders.toString()); p.setProperty("gDualUp", gDualUp); p.setProperty("gDualDown", gDualDown); p.setProperty("gDualLeft", gDualLeft); p.setProperty("gDualRight", gDualRight); gx.forEach { (k, v) -> p.setProperty("gx.$k", v) }
        p.setProperty("homeOrder", homeOrder.joinToString(",")); p.setProperty("links", links.joinToString("|"))
        widgetSizes.forEach { (id, v) -> p.setProperty("wsize.$id", v) }
        folders.forEach { (id, v) -> p.setProperty("folder.$id", v) }
        p.setProperty("folderOff", folderOff.joinToString(","))
        iconPos.forEach { (id, v) -> p.setProperty("ipos.$id", v) }
        p.setProperty("snapIcons3", snapIcons.toString()); p.setProperty("snapWidgets", snapWidgets.toString()); p.setProperty("searchContacts", searchContacts.toString()); p.setProperty("phonePanel", phonePanel.toString()); p.setProperty("fillGaps", fillGaps.toString())
        p.setProperty("accentOn", accentOn.toString()); p.setProperty("accentArgb", accentArgb.toString())
        p.setProperty("deskColsPort", deskColsPort.toString()); p.setProperty("deskRowsPort", deskRowsPort.toString()); p.setProperty("deskColsLand", deskColsLand.toString()); p.setProperty("deskRowsLand", deskRowsLand.toString())
        p.setProperty("glassStyle", glassStyle); p.setProperty("matTone", matTone.toString()); p.setProperty("matClear", matClear.toString()); p.setProperty("blurAll", blurAll.toString()); p.setProperty("blurAmt", blurAmt.toString())
        p.setProperty("bootEvery", bootEvery.toString())
        p.setProperty("taskbarAutoHide", taskbarAutoHide.toString())
        p.setProperty("iconSpace2", iconSpace.toString())
        p.setProperty("windowedApps", windowedApps.toString())
        p.setProperty("windowLook", windowLook)
        names.forEach { (id, v) -> p.setProperty("lname.$id", v) }
        iconFree.forEach { (id, v) -> p.setProperty("ifree.$id", v) }
        usage.forEach { (pkg, t) -> p.setProperty(USE + pkg, t.toString()) }
        widgetPos.forEach { (id, v) -> p.setProperty("wpos.$id", v) }
        walls.forEach { (lookId, i) -> p.setProperty(WALL + lookId, i.toString()) }
        lx.forEach { (k, v) -> p.setProperty("lx.$k", v) }
        p.setProperty("widgets", widgets.joinToString(";"))
        val f = file(c); val tmp = File(f.path + ".tmp")
        synchronized(this) {
            val base = snap
            val disk = Properties().apply { if (f.exists()) runCatching { f.inputStream().use { load(it) } } }
            val out = Properties()
            if (base == null || !f.exists()) out.putAll(p)
            else {
                val keys = (p.stringPropertyNames() + disk.stringPropertyNames() + base.stringPropertyNames()).toSet()
                for (k in keys) {
                    val mine = p.getProperty(k); val old = base.getProperty(k); val there = disk.getProperty(k)
                    // changed (or removed) here since the last read: this process's value wins; otherwise the file's (the other process's) value stays
                    val v = if (mine != old) mine else there
                    if (v != null) out.setProperty(k, v)
                }
            }
            runCatching { tmp.outputStream().use { out.store(it, null) }; tmp.renameTo(f) }
            snap = Properties().apply { putAll(out) }
            // what the other process wrote becomes this process's state too
            if (out != p) runCatching { fromProps(c, out) }
        }
    }

    /** Records a launch (the quick search shows the apps opened last, and the sort by last opened uses it). Stays on the phone, in the launcher's own file. */
    fun touch(c: Context, pkg: String) {
        usage = usage + (pkg to System.currentTimeMillis())
        save(c)
    }

    /** Back to the first-run settings. The look goes too: the Pulse look is restored by the next start. */
    fun reset(c: Context) {
        look = "material"; vertical = false; columns = 5; iconDp = 48; drawerIconDp = 0; labelScale = 100; dock = emptyList(); dockShown = true
        drawerColumns = 5; sort = "name"; hidden = emptySet(); homeHidden = emptySet(); desktopOn = DESKTOP_DEFAULT; topChips = false; shortcutArrows = false; phoneTiles = true; rows = 4; pageEffect = "simple"; pageDots = true; dockCount = 5; folderStyle = "grid"; badgeStyle = "number"; labels = true; tileMode = "auto"; tileSizes = emptyMap(); swipeDownSearch = true; badges = true; iconPack = ""; widgetPages = false; loopScroll = false; blockAltTab = true; dragSnap = false; fitWindows = true; dockGlass = false; deskIcons = "colour"; dockAlpha = 100; twoLineLabels = false; landColumns = 0; landRows = 0; hideUnusedDays = 0; dailyBackup = false; searchEngine = "google"; iconAnim = "none"; wallScroll = false; widgetSizes = emptyMap(); glassApps = true; winX = ""; smartFolders = false; gDualUp = "none"; gDualDown = "none"; gDualLeft = "none"; gDualRight = "none"; gx = emptyMap(); homeOrder = emptyList(); links = emptyList(); folders = emptyMap(); folderOff = emptySet(); iconPos = emptyMap(); clock = false; desktopClock = false; startLogoAccent = false; desktopNote = false; homeApps = false; windowed = true; lockPortrait = false; fullScreen = false
        gDouble = "none"; gUp = "none"; gDown = "none"; drawerAz = true; glance = true; bootEggs = true; menuOrder = emptyList(); menuOff = emptySet()
        gestureLock = false; swipeDownShade = false; swipeUpApps = false; iconShape = "oneui"; wallDim = 0; wallBlur = 0; glass = 0; sounds = true; wallDaily = false; wallFile = ""; wallFileLand = ""; wallLive = ""; keepOn = false; haptic = true; searchFocus = false
        clock24 = true; dateFmt = "dmy"; clockSeconds = false; lockLayout = false
        usage = emptyMap(); walls = emptyMap()
        save(c)
    }

    /** Copies the launcher's settings file to Download/PulseLauncher.properties (the other way: [importSettings]). */
    fun exportSettings(c: Context): Boolean = runCatching {
        save(c)
        val out = File(com.umutk.pulse.PulseDirs.sub("Backup"), "PulseLauncher.properties").also { it.parentFile?.mkdirs() }
        file(c).copyTo(out, overwrite = true); true
    }.getOrDefault(false)

    /** Once a day (when the launcher opens and Daily backup is on) the settings file is copied to Backup/launcher/; the last seven are kept. */
    fun dailyBackupIfDue(c: Context) {
        if (!dailyBackup) return
        Thread {
            runCatching {
                val dir = File(com.umutk.pulse.PulseDirs.sub("Backup"), "launcher").also { it.mkdirs() }
                val day = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())
                val today = File(dir, "PulseLauncher-$day.properties")
                if (!today.isFile) { save(c); file(c).copyTo(today, overwrite = true) }
                dir.listFiles()?.filter { it.name.startsWith("PulseLauncher-") }?.sortedByDescending { it.name }?.drop(7)?.forEach { it.delete() }
            }
        }.start()
    }

    /** Puts the newest daily copy back. False when there is none. */
    fun restoreDaily(c: Context): Boolean = runCatching {
        val f = File(File(com.umutk.pulse.PulseDirs.sub("Backup"), "launcher"), "x").parentFile?.listFiles()?.filter { it.name.startsWith("PulseLauncher-") }?.maxByOrNull { it.name } ?: return false
        f.copyTo(file(c), overwrite = true); load(c); true
    }.getOrDefault(false)

    fun importSettings(c: Context): Boolean = runCatching {
        // the new place first, the old one (straight in Downloads) as a second
        val src = File(com.umutk.pulse.PulseDirs.sub("Backup"), "PulseLauncher.properties").takeIf { it.isFile }
            ?: File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "PulseLauncher.properties")
        if (!src.isFile) return false
        src.copyTo(file(c), overwrite = true); load(c); true
    }.getOrDefault(false)

    /** Puts the launcher's look on the shared Look before the first frame (AppLookGuard.leave restores Pulse's). */
    fun apply() {
        // Pulse's own accent, pop-up style and light/dark are kept aside and put back when the launcher stops; the launcher
        // uses its look's own colours, so Pulse's accent (white on Material) no longer leaks into the Task Manager window
        if (savedPulse == null) savedPulse = Triple(Look.accentIdx, Look.mode, Look.windowTheme)
        Look.theme = Themes.firstOrNull { it.id == look } ?: Themes.first { it.id == "material" }
        Look.accentIdx = -1
        Look.windowTheme = "win"
        // the Windows 11 desktop is dark (Mica), so the pages inside its windows are dark too
        Look.mode = if (look == "win11" || look == "terminal" || look in LINUX_LOOKS) "dark" else "system"
    }

    private var savedPulse: Triple<Int, String, String>? = null

    /**
     * The terminal's "launcher look <id>": every launcher look by id, the ones the settings no longer list (One UI, ColorOS) too.
     * An empty or unknown id lists them. Returns the line the terminal prints.
     */
    fun lookCommand(c: Context, id: String): String {
        val ids = LauncherLooks.all.map { it.id }
        if (id.isBlank() || id !in ids) return (if (id.isBlank()) "" else "launcher: no look '$id'\n") + "looks: " + ids.joinToString(" ") + "\ncurrent: $look"
        load(c); look = id; save(c)
        return "launcher look: $id"
    }

    /** Gives Pulse back its own accent, light/dark and pop-up style, taken aside by [apply]. */
    fun restorePulse() {
        savedPulse?.let { (accent, mode, win) -> Look.accentIdx = accent; Look.mode = mode; Look.windowTheme = win }
        savedPulse = null
    }
}

/** The actions a gesture of the home can be given: key, English name, Turkish name. */
val GESTURE_ACTIONS = listOf(
    Triple("none", "Nothing", "Hiçbir şey"), Triple("lock", "Lock the screen", "Ekranı kilitle"), Triple("shade", "Notifications", "Bildirimler"),
    Triple("quick", "Quick settings", "Hızlı ayarlar"), Triple("apps", "Apps list", "Uygulama listesi"), Triple("search", "Quick search", "Hızlı arama"),
    Triple("settings", "Launcher settings", "Başlatıcı ayarları"), Triple("recents", "Recent apps", "Son uygulamalar"), Triple("power", "Power menu", "Güç menüsü"), Triple("news", "News", "Haberler"),
    Triple("bigger", "Bigger icons", "İkonları büyüt"), Triple("smaller", "Smaller icons", "İkonları küçült"),
)

/** The named gestures of [LauncherPrefs.gx]: key, English name, Turkish name, icon. */
val GX_GESTURES = listOf(
    listOf("tri_up", "Three fingers up", "Üç parmakla yukarı", "up"), listOf("tri_down", "Three fingers down", "Üç parmakla aşağı", "down"),
    listOf("tri_left", "Three fingers left", "Üç parmakla sola", "back"), listOf("tri_right", "Three fingers right", "Üç parmakla sağa", "forward"),
    listOf("clock_up", "Drag the clock up", "Saati yukarı sürükle", "up"), listOf("clock_down", "Drag the clock down", "Saati aşağı sürükle", "down"),
    listOf("clock_left", "Drag the clock left", "Saati sola sürükle", "back"), listOf("clock_right", "Drag the clock right", "Saati sağa sürükle", "forward"),
)

fun gxAction(k: String): String = LauncherPrefs.gx[k] ?: "none"


/** The accent of the launcher: the one picked in the launcher settings, else the look's own. */
/** The name of this phone as the Start menu shows it. */
fun deviceName(): String = LauncherPrefs.deviceName.ifBlank { android.os.Build.MODEL }

fun launcherAccent(): androidx.compose.ui.graphics.Color =
    if (LauncherPrefs.accentOn) androidx.compose.ui.graphics.Color(LauncherPrefs.accentArgb).copy(alpha = 1f) else com.umutk.pulse.Look.accent.copy(alpha = 1f)
