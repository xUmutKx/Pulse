package com.umutk.pulse

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.provider.Telephony
import android.telephony.SmsManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.features.AppDetailsScreen
import com.umutk.pulse.features.BatteryHealthScreen
import com.umutk.pulse.features.CacheCleanerScreen
import com.umutk.pulse.features.FolderTreeScreen
import com.umutk.pulse.features.HealthScreen
import com.umutk.pulse.features.TempGraphScreen
import com.umutk.pulse.features.TypeBreakdownScreen

/** Full-screen tool, opened from the page that shows its row (see ToolLinks).  "app:<package>" opens the details of one app. */
@Composable
fun SubScreen(id: String, back: () -> Unit) {
    val root = Environment.getExternalStorageDirectory()
    when {
        id == "appicon" -> com.umutk.pulse.AppIconPage(back)
        (id.startsWith("app:")) && (BuildConfig.APP_CORE) -> AppDetailsScreen(id.removePrefix("app:"), back)
        (id == "typebreak") && (BuildConfig.APP_CORE) -> TypeBreakdownScreen(root, back)
        (id == "folders") && (BuildConfig.APP_CORE) -> FolderTreeScreen(root, back)
        (id == "cache") && (BuildConfig.APP_CORE) -> CacheCleanerScreen(back)
        (id == "tempgraph") && (BuildConfig.APP_CORE) -> TempGraphScreen(back)
        (id == "battery") && (BuildConfig.APP_CORE) -> BatteryHealthScreen(back)
        (id == "health") && (BuildConfig.APP_HEALTH || BuildConfig.APP_CORE) -> HealthScreen(onBack = back)
        (id == "qr") && (BuildConfig.APP_CORE) -> { com.umutk.pulse.features.QrPage(back) }
        (id == "widgets") && (BuildConfig.APP_CORE) -> { androidx.activity.compose.BackHandler { back() }; com.umutk.pulse.widgets.WidgetsPage() }
        (id == "toolkit") && (BuildConfig.APP_CORE) -> { androidx.activity.compose.BackHandler { back() }; com.umutk.pulse.features.ToolkitPage() }
        (id == "downloads") && (BuildConfig.APP_CORE) -> { androidx.activity.compose.BackHandler { back() }; com.umutk.pulse.features.DownloadsPage() }
        // the App lock page: opened from the More menu and the Extra apps group (it had no route, so it showed a blank screen)
        (id == "applock") && (BuildConfig.APP_CORE) -> { androidx.activity.compose.BackHandler { back() }; com.umutk.pulse.features.AppLockPage() }
        // Series and movies as a screen of its own (YTXTube's card opens it): not the downloads page with a window over it
        (id == "series") && (BuildConfig.APP_YTX) -> { androidx.activity.compose.BackHandler { back() }; com.umutk.pulse.ui.MaxWidthBox { com.umutk.pulse.features.SeasonDl.PageScreen(back) } }
        (id == "extrastore") && (BuildConfig.APP_EXTRASTORE) -> { androidx.activity.compose.BackHandler { back() }; com.umutk.pulse.ui.MaxWidthBox { com.umutk.pulse.extras.store.ExtraStoreScreen(onBack = back) } }
        (id == "installer") && (BuildConfig.APP_FILES || BuildConfig.APP_EXTRASTORE) -> { androidx.activity.compose.BackHandler { back() }; com.umutk.pulse.features.InstallerPage() }
        (id == "cover") && (BuildConfig.APP_CORE) -> {
            androidx.activity.compose.BackHandler { back() }
            Column(Modifier.fillMaxSize().background(com.umutk.pulse.pageBg).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                PHead(tr("Screen cover", "Ekran kapağı"))
                com.umutk.pulse.features.CoverTool()
            }
        }
        (id == "downloads_settings") && (BuildConfig.APP_CORE) -> {
            androidx.activity.compose.BackHandler { back() }
            Column(Modifier.fillMaxSize().background(com.umutk.pulse.pageBg).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                PHead("Download manager")
                com.umutk.pulse.features.SeasonDl.Settings()
            }
        }
        (id == "installer_settings") && (BuildConfig.APP_CORE) -> {
            androidx.activity.compose.BackHandler { back() }
            Column(Modifier.fillMaxSize().background(com.umutk.pulse.pageBg).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                PHead("Installer")
                InstallWindowSettings()
            }
        }
        (id == "files_settings") && (BuildConfig.APP_CORE) -> {
            androidx.activity.compose.BackHandler { back() }
            // the page and its cards follow the same Files look: black only for a dark Material / AMOLED one, never white cards on black
            Column(Modifier.fillMaxSize().background(if (T.material && T.dark) androidx.compose.ui.graphics.Color.Black else T.bg).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                PHead("Files")
                com.umutk.pulse.features.FilesSettings()
            }
        }
        (id == "bguse") && (BuildConfig.APP_CORE) -> { androidx.activity.compose.BackHandler { back() }
            Column(Modifier.fillMaxSize().background(com.umutk.pulse.pageBg).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                PHead(tr("Background use", "Arka plan kullanımı"))
                com.umutk.pulse.features.BackgroundUse()
            }
        }
        (id == "ram") && (BuildConfig.APP_CORE) -> { androidx.activity.compose.BackHandler { back() }; com.umutk.pulse.features.RamPage() }
        (id == "trayicons") && (BuildConfig.APP_CORE) -> com.umutk.pulse.extras.launcher.TrayIconsPage()
        (id == "fonts") && (BuildConfig.APP_CORE) -> { androidx.activity.compose.BackHandler { back() }; com.umutk.pulse.features.FontChangerScreen() }
        (id == "dns") && (BuildConfig.APP_CORE) -> { androidx.activity.compose.BackHandler { back() }
            // in a window of the launcher the page has no list around it: its cards were drawn on top of each other
            if (com.umutk.pulse.extras.launcher.LocalDesktopWin.current != null) Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { com.umutk.pulse.features.DnsSettings() }
            else com.umutk.pulse.features.DnsSettings() }
        (id == "troubleshoot") && (BuildConfig.APP_CORE) -> { androidx.activity.compose.BackHandler { back() }; com.umutk.pulse.features.doctor.TroubleshootScreen(back) }
        (id == "goodlock") && (BuildConfig.APP_CORE) -> com.umutk.pulse.extras.goodlock.GoodLockHub(back)
        (id == "setedit") && (BuildConfig.APP_CORE) -> com.umutk.pulse.extras.goodlock.SysSetPage(back)
        (id == "studio" || id.startsWith("studio:")) && (BuildConfig.APP_CORE) -> { androidx.activity.compose.BackHandler { back() }; com.umutk.pulse.extras.studio.StudioScreen(back, id.substringAfter(':', "")) }
        (id == "buds") && (BuildConfig.APP_CORE) -> com.umutk.pulse.extras.buds.DeviceManagerScreen(back)
        (id == "clock") && (BuildConfig.APP_CLOCK) -> com.umutk.pulse.extras.lucid.LucidClockScreen(back)
        (id == "radio") && (BuildConfig.APP_CORE) -> com.umutk.pulse.extras.radio.RadioScreen(back)
        (id == "relay") && (BuildConfig.APP_LOCALSEND) -> com.umutk.pulse.extras.share.ShareHub(back)
        (id == "recap") && (BuildConfig.APP_MUSIC) -> com.umutk.pulse.extras.music.stats.RecapScreen(back)
        (id == "speedtest") && (BuildConfig.APP_CORE) -> com.umutk.pulse.extras.speedtest.SpeedTestScreen(back)
        (id == "maps") && (BuildConfig.APP_CORE) -> {
            // its own process and window; only there, and in a window of the launcher's desktop, the map itself is drawn
            val at = com.umutk.pulse.extras.ucuzbul.activityOf(androidx.compose.ui.platform.LocalContext.current)
            if (at is MapsActivity || com.umutk.pulse.extras.launcher.LocalDesktopWin.current != null || at is FramedToolActivity) com.umutk.pulse.extras.maps.MapsHub(back)
            else androidx.compose.runtime.LaunchedEffect(Unit) { at?.let { launchExtra(it, "com.umutk.pulse.MapsActivity", "maps") }; back() }
        }
        (id == "camera") && (BuildConfig.APP_CORE) -> com.umutk.pulse.extras.camera.CameraHub(back)
        (id == "netlab") && (BuildConfig.APP_CORE) -> com.umutk.pulse.extras.netlab.NetLabScreen(back)
        (id == "chargewatts") && (BuildConfig.APP_CORE) -> com.umutk.pulse.extras.charging.ChargingWattsScreen(back)
        (id == "mediatools") && (BuildConfig.APP_CORE) -> com.umutk.pulse.extras.mediatools.MediaToolsScreen(back)
        (id == "duplicates") && (BuildConfig.APP_CORE) -> com.umutk.pulse.features.DuplicatesScreen(back)
        (id == "netusage") && (BuildConfig.APP_CORE) -> { androidx.activity.compose.BackHandler { back() }; com.umutk.pulse.features.NetUsageScreen(back) }
        (id == "guide") && (BuildConfig.APP_CORE) -> { androidx.activity.compose.BackHandler { back() }; com.umutk.pulse.features.GuidePage() }
        (id == "vault") && (BuildConfig.APP_CORE) -> { androidx.activity.compose.BackHandler { back() }; com.umutk.pulse.features.VaultScreen(back) }
        (id == "authenticator") && (BuildConfig.APP_CORE) -> { androidx.activity.compose.BackHandler { back() }; com.umutk.pulse.features.AuthenticatorScreen(back) }
        (id == "video") && (BuildConfig.APP_VIDEO) -> com.umutk.pulse.extras.video.VideoHub(back)
        (id == "music") && (BuildConfig.APP_MUSIC) -> com.umutk.pulse.extras.music.MusicHub(back)
        (id == "whitenoise") && (BuildConfig.APP_WHITENOISE) -> com.umutk.pulse.extras.whitenoise.WhiteNoiseHub(back)
        (id == "voice") && (BuildConfig.APP_VOICE) -> com.umutk.pulse.extras.voice.VoiceHub(back)
        (id == "notes") && (BuildConfig.APP_NOTES) -> com.umutk.pulse.extras.notes.NotesHub(back)
        (id == "ucuzbul") && (BuildConfig.APP_UCUZBUL) -> com.umutk.pulse.extras.ucuzbul.UcuzBulHub(back)
        (id == "rotabul") && (BuildConfig.APP_CORE) -> com.umutk.pulse.extras.rotabul.RotaBulHub(back)
        (id == "routines") && (BuildConfig.APP_CORE) -> com.umutk.pulse.extras.routine.RoutineHub(back)
        (id == "ttlite") && (BuildConfig.APP_CORE) -> com.umutk.pulse.extras.ttlite.TtLiteHub(back)
        (id == "tcmini") && (BuildConfig.APP_CORE) -> com.umutk.pulse.extras.tcmini.TcMiniHub(back)
        (id == "tempmail") && (BuildConfig.APP_TEMPMAIL) -> com.umutk.pulse.extras.tempmail.TempMailHub(back)
        (id == "bookmarks") && (BuildConfig.APP_CORE || BuildConfig.APP_KEYBOARD) -> com.umutk.pulse.extras.bookmarks.BookmarksHub(back)
        (id == "ebook") && (BuildConfig.APP_EBOOK) -> com.umutk.pulse.extras.ebook.EbookHub(back)
        (id == "weathermap") && (BuildConfig.APP_WEATHER) -> com.umutk.pulse.extras.weathermap.WeatherMapHub(back)
        (id == "ai") && (BuildConfig.APP_AI) -> com.umutk.pulse.extras.ai.AiHub(back)
        (id == "weather") && (BuildConfig.APP_WEATHER) -> Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) { com.umutk.pulse.extras.weather.WeatherHub(back) }
        }
        (id == "paint") && (BuildConfig.APP_PAINT) -> com.umutk.pulse.extras.paint.PaintHub(back)
        (id == "browser") && (BuildConfig.APP_BROWSER) -> com.umutk.pulse.extras.browser.BrowserHub(back)
        (id == "office") && (BuildConfig.APP_OFFICE) -> { androidx.activity.compose.BackHandler { back() }; OfficePage() }
        (id == "calculator") && (BuildConfig.APP_CALCULATOR) -> com.umutk.pulse.extras.calculator.CalculatorHub(back)
        (id == "terminal") && (BuildConfig.APP_TERMINAL) -> { androidx.activity.compose.BackHandler { back() }; com.umutk.pulse.features.TerminalPage() }
        (id == "code") && (BuildConfig.APP_CODE) -> com.umutk.pulse.extras.code.CodeHome(back)
        (id == "localsend") && (BuildConfig.APP_LOCALSEND) -> com.umutk.pulse.extras.share.ShareHub(back)
        (id == "palette") && (BuildConfig.APP_PALETTE) -> com.umutk.pulse.extras.palette.PaletteHub(back)
        (id == "blackout") && (BuildConfig.APP_BLACKOUT) -> com.umutk.pulse.extras.blackout.BlackOutHub(back)
        (id == "panels") && (BuildConfig.APP_PANELS) -> com.umutk.pulse.extras.panels.PanelsHub(back)
        (id == "gamehub") && (BuildConfig.APP_GAMEHUB) -> com.umutk.pulse.extras.gamehub.GameHubHub(back)
        (id == "island") && (BuildConfig.APP_ISLAND) -> com.umutk.pulse.extras.island.IslandHub(back)
        (id == "keyboard") && (BuildConfig.APP_KEYBOARD) -> com.umutk.pulse.extras.keyboard.KeyboardSettings(back)
        (id == "notifhist") && (BuildConfig.APP_NOTIFHIST) -> com.umutk.pulse.extras.notifhist.NotifHistoryScreen(back)
        (id == "crashlog") && (BuildConfig.APP_CORE) -> CrashLogScreen(back)
        (id == "livewall") && (BuildConfig.APP_CORE) -> com.umutk.pulse.extras.livewall.LiveWallScreen(back)
        (id == "pushnogoogle") && (BuildConfig.APP_CORE) -> com.umutk.pulse.features.PushNoGoogleScreen(back)
        (id == "screenrec") && (BuildConfig.APP_SCREENREC) -> com.umutk.pulse.extras.screenrec.ScreenRecHub(back)
        (id == "launcher") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.LauncherSettings(back)
        (id == "messages") && (BuildConfig.APP_MESSAGES) -> MessagesScreen(back)
        // Pulse's own pages (Task Manager, This PC ...), for the launcher's windows
        (id == "win:notepad") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.NotepadApp()
        (id == "win:snake") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.SnakeGame()
        (id == "win:2048") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.Game2048()
        (id == "win:tictactoe") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.TicTacToeGame()
        (id.startsWith("win:fun:")) && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.FunAppScreen(id.removePrefix("win:fun:"))
        // the launcher's own settings in a window of the desktop: they change the launcher (its look, wallpaper, icons), not the app
        (id.startsWith("win:lsettings:")) && (BuildConfig.APP_LAUNCHER) -> { val win = com.umutk.pulse.extras.launcher.LocalDesktopWin.current; com.umutk.pulse.extras.launcher.LauncherSettings(back = { win?.let { com.umutk.pulse.extras.launcher.DesktopWindows.close(it) } }, fromLauncher = true, startCat = id.removePrefix("win:lsettings:")) }
        (id == "win:lsettings") && (BuildConfig.APP_LAUNCHER) -> { val win = com.umutk.pulse.extras.launcher.LocalDesktopWin.current; com.umutk.pulse.extras.launcher.LauncherSettings(back = { win?.let { com.umutk.pulse.extras.launcher.DesktopWindows.close(it) } }, fromLauncher = true) }
        (id == "win:regedit") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.MiniRegistry()
        (id == "linux:kali") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.KaliToolsApp()
        (id == "linux:sysmon") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.LinuxSystemMonitor()
        (id == "linux:store") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.LinuxStore()
        (id == "linux:updates") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.LinuxStore(start = 2)
        (id == "win:pc") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.VirtualPcScreen()
        (id == "linux:deck") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.CommandDeck()
        (id == "linux:mix") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.LinuxMixCenter()
        (id == "linux:distro") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.DistroCenter()
        (id == "linux:edit") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.LinuxTextEditor()
        (id == "linux:disk") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.LinuxDiskUsage()
        (id == "linux:shot") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.LinuxScreenshot()
        (id == "linux:clip") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.LinuxClipboard()
        (id == "linux:notify") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.LinuxNotifications()
        (id == "linux:settings") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.LinuxSettingsManager()
        (id.startsWith("linux:settings:")) && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.LinuxSettingsManager(id.removePrefix("linux:settings:"))
        (id == "page:pointer") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.PointerSettingsPage()
        (id == "page:buddy") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.DeskBuddySettingsPage()
        (id == "win:devmgmt") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.DeviceManagerWindow()
        (id == "win:eventvwr") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.EventViewerWindow()
        (id == "win:diskmgmt") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.DiskManagementWindow()
        (id == "win:taskschd") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.TaskSchedulerWindow()
        (id == "win:security") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.WindowsSecurityWindow()
        (id == "win:gallery") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.GalleryWindow()
        (id.startsWith("view:")) && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.FileWindow(id.removePrefix("view:"))
        (id == "game:minesweeper") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.MinesweeperGame()
        (id == "game:hub") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.GameHub()
        (id == "game:freecell") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.FreeCellGame()
        (id == "game:chess" || id == "game:checkers" || id == "game:connect4") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.TinyGameHost(id.removePrefix("game:"))
        (id == "game:solitaire") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.SolitaireGame()
        (id == "store:launcher") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.LauncherStoreWindow()
        (id == "page:filestabs") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.ExplorerTabsWindow()
        (id == "controlcenter") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.ControlCenterWindow()
        (id == "wpsettings") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.PhoneSettingsHome()
        (id == "controlpanel") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.ControlPanelHome()
        (id == "winsettings") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.WindowsSettingsHome()
        (id == "page:taskmgr") && (BuildConfig.APP_LAUNCHER) -> com.umutk.pulse.extras.launcher.TaskManagerWindow()
        (id == "page:processes") && (BuildConfig.APP_CORE) -> ProcessesPage()
        (id == "page:performance") && (BuildConfig.APP_CORE) -> PerformancePage()
        (id == "page:history") && (BuildConfig.APP_CORE) -> HistoryPage()
        (id == "page:startup") && (BuildConfig.APP_CORE) -> StartupPage()
        (id == "page:details") && (BuildConfig.APP_CORE) -> DetailsPage()
        (id == "page:services") && (BuildConfig.APP_CORE) -> ServicesPage()
        (id == "page:apps") && (BuildConfig.APP_CORE) -> AppsPage()
        (id == "page:device") && (BuildConfig.APP_CORE) -> DeviceModule()
        (id == "page:settings") && (BuildConfig.APP_CORE) -> SettingsPage()
        (id == "page:recycle") && (BuildConfig.APP_CORE) -> com.umutk.pulse.features.RecycleBinPage()
        // Files' Connect, opened from the Linux looks' file managers (Dolphin, Nemo, Nautilus): servers, cloud folders, Google Photos, Telegram
        (id == "page:connect") && (BuildConfig.APP_CORE) -> com.umutk.pulse.files.remote.RemotePage()
        (id == "page:terminal") && (BuildConfig.APP_CORE) -> com.umutk.pulse.features.TerminalPage()
        (id == "linux:x") && (BuildConfig.APP_CORE) -> com.umutk.pulse.features.LinuxXApp()
        (id == "linux:apps") && (BuildConfig.APP_CORE) -> com.umutk.pulse.features.LinuxXApp(apps = true)
        (id == "page:cmd") && (BuildConfig.APP_CORE) -> com.umutk.pulse.features.TerminalPage(windows = true)
        (id == "page:files") && (BuildConfig.APP_CORE) -> com.umutk.pulse.features.FilesPage()
    }
}

