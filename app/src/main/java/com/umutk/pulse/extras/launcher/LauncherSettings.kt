package com.umutk.pulse.extras.launcher

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.PButton
import com.umutk.pulse.PCheck
import com.umutk.pulse.PDialog
import com.umutk.pulse.PIcon
import com.umutk.pulse.PField
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.features.wallsFor
import com.umutk.pulse.WinAlert
import com.umutk.pulse.extras.ui.SettingsSection
import com.umutk.pulse.extras.ui.SliderRow
import com.umutk.pulse.extras.video.PickDialog
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import androidx.core.graphics.drawable.toBitmap

/** Settings of the Pulse Launcher. Drawn in the look passed in by its host; writes only LauncherPrefs. */
@Composable
fun LauncherSettings(back: () -> Unit, fromLauncher: Boolean = false, startCat: String = "") {
    // Windows 11: the list of categories is gone; its pages are the settings of Personalization in the Windows 11 Settings, each opening its own page
    var picked by remember { mutableStateOf(if (startCat == "looks") "" else startCat) }
    // "looks": the list of looks opens at once, over the page it was picked from
    var looks by remember { mutableStateOf(startCat == "looks") }
    // picked from Pulse itself: the launcher opens with the new look and its wallpaper at once (no separate "test" step)
    if (looks) LauncherLookDialog(openHome = !fromLauncher && LocalDesktopWin.current == null) { looks = false; if (startCat == "looks") back() }
    if (picked == "looks") { picked = ""; looks = true }
    if (startCat == "looks") return
    // every look comes first, grouped (Supernova, Windows, Linux, Terminal), on every theme of Pulse: the Windows 11 Personalization page no longer stands in front of it
    LauncherSettingsPages(back = back, fromLauncher = fromLauncher, startCat = picked)
}

@Composable
private fun LauncherSettingsPages(back: () -> Unit, fromLauncher: Boolean, startCat: String) {
    val ctx = LocalContext.current
    // Pulse's process never runs LauncherActivity, so read the stored values before showing or saving them
    remember(ctx) { LauncherPrefs.load(ctx) }
    // read again each time this page comes back: the launcher (its own process) may have saved since, and a later save from here would put back the old values
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner) {
        val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) LauncherPrefs.load(ctx) }
        owner.lifecycle.addObserver(o); onDispose { owner.lifecycle.removeObserver(o) }
    }
    var cat by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(startCat) }
    // opened for one category (from Windows 11 Settings): back leaves the page, it does not show the list of categories
    BackHandler { if (cat.isNotEmpty() && startCat.isEmpty()) cat = "" else back() }
    var pickLook by remember { mutableStateOf(false) }
    var pickDock by remember { mutableStateOf(false) }
    var pickPack by remember { mutableStateOf(false) }
    var pickSort by remember { mutableStateOf(false) }
    // 0 none, 1 double tap, 2 swipe up, 3 swipe down: the list of actions to give it
    var pickGesture by remember { mutableStateOf(0) }
    var pickHidden by remember { mutableStateOf(false) }
    var pickWall by remember { mutableStateOf(false) }
    var pickLinuxWall by remember { mutableStateOf(false) }
    var showNews by remember { mutableStateOf(false) }
    var showWinX by remember { mutableStateOf(false) }
    var pickWidget by remember { mutableStateOf(false) }
    val addWidget = rememberWidgetAdd { }
    val adGate = com.umutk.pulse.ads.rememberAdGate(tr("Add the gadget", "Gadget ekle"), tr("Watch a short ad to add this gadget. It is added only when the ad is watched to the end.", "Bu gadget'ı eklemek için kısa bir reklam izle. Reklam sonuna kadar izlenirse eklenir."))
    // the live previews of the placed widgets update only while the host listens
    val widgetHost = LauncherWidgetHost.get(ctx)
    DisposableEffect(widgetHost) { widgetHost.startListening(); onDispose { widgetHost.stopListening() } }
    var askReset by remember { mutableStateOf(false) }
    var pickHome by remember { mutableStateOf(false) }
    fun save() = LauncherPrefs.save(ctx)
    val cur = LauncherLooks.byId(LauncherPrefs.look)
    val isHome = isDefaultHome(ctx)
    val listScroll = rememberScrollState(); val catScroll = remember(cat) { androidx.compose.foundation.ScrollState(0) }
    Column(Modifier.fillMaxSize().background(com.umutk.pulse.pageBg).statusBarsPadding().navigationBarsPadding()
        .verticalScroll(if (cat.isEmpty()) listScroll else catScroll).padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable { if (cat.isNotEmpty() && startCat.isEmpty()) cat = "" else back() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
            Text(if (cat.isEmpty()) tr("Launcher", "Ana ekran") else LAUNCHER_CATS.first { it.key == cat }.let { tr(it.en, it.trName) }, color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        // the looks themselves, as pictures of their home screens, at the top: one tap switches the launcher (no dialog to find first)
        if (cat.isEmpty()) {
            var curLook by remember { mutableStateOf(LauncherPrefs.look) }
            val inWindow = LocalDesktopWin.current != null
            LookGroups(curLook) { pick ->
                if (pick != LauncherPrefs.look) switchLauncherLook(ctx, pick) else PhoneWall.sync(ctx, pick)
                curLook = LauncherPrefs.look
                // the whole look shows at once: the launcher opens with it (only the phone's wallpaper changed before, and the launcher had to be opened by hand);
                // inside the launcher's own desktop window the screen behind already redraws in the new look
                if (!inWindow) runCatching { ctx.startActivity(Intent(ctx, LauncherActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)) }
            }
        }
        // to try the launcher as it is: starts its own screen (the home screen itself is only ever the default home app)
        // the test button is for the main app only: inside the launcher (its settings page or a window of the desktop) the launcher is already open
        if (cat.isEmpty() && !fromLauncher && LocalDesktopWin.current == null) PButton(tr("Open the launcher to test", "Test için launcher'ı aç"), Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            runCatching { ctx.startActivity(Intent().setClassName(ctx.packageName, "com.umutk.pulse.extras.launcher.LauncherActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
        // the first page is the list of categories; each one opens as a page of its own
        if (cat.isEmpty()) LAUNCHER_CATS.forEach { k ->
            Row(Modifier.fillMaxWidth().clickable { cat = k.key }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { PIcon(k.icon, T.accent, 26.dp) }
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(tr(k.en, k.trName), color = T.text, fontSize = 16.sp)
                    Text(tr(k.enSub, k.trSub), color = T.sub, fontSize = 12.sp)
                }
                PIcon("chevron", T.sub, 16.dp)
            }
        }
        if (cat == "look") Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ValueRow("palette", tr("Look", "Görünüm"), tr(cur.nameEn, cur.nameTr)) { pickLook = true }
            // the same stock pictures as Pulse's settings for this look; the choice is kept in the launcher
            val walls = wallsFor(cur.id)
            var wantOwn by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
            if (cur.id in LINUX_LOOKS) ValueRow("image", tr("Wallpaper", "Duvar kağıdı"), "${LauncherPrefs.wallIndex(cur.id) + 1}/${LinuxWalls.count(cur.id)}") { pickLinuxWall = true }
            else ValueRow("image", tr("Wallpaper", "Duvar kağıdı"), if (walls.isEmpty()) "-" else "${(LauncherPrefs.wallIndex(cur.id) + 1).coerceAtMost(walls.size)}/${walls.size}") {
                // a look with no stock pictures (Supernova): the row picks a picture of the person's own
                if (walls.isNotEmpty()) pickWall = true else wantOwn++
            }
            // a picture of the person's own, for every look (also those with no stock wallpaper)
            val pickOwn = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri ->
                if (uri != null) Thread {
                    runCatching {
                        val out = java.io.File(ctx.filesDir, "launcher_custom_wall_" + System.currentTimeMillis() + ".img")
                        ctx.contentResolver.openInputStream(uri)?.use { i -> out.outputStream().use { o -> i.copyTo(o) } }
                        uprightPhoto(out)
                        // only the picture this look had is replaced: the other looks keep theirs (each look remembers its own)
                        val prev = LauncherPrefs.wallFile
                        android.os.Handler(android.os.Looper.getMainLooper()).post { LauncherPrefs.wallFile = out.path; save(); PhoneWall.sync(ctx, LauncherPrefs.look)
                            if (prev.contains("launcher_custom_wall_") && prev != out.path) runCatching { java.io.File(prev).delete() } }
                    }
                }.start()
            }
            androidx.compose.runtime.LaunchedEffect(wantOwn) { if (wantOwn > 0) pickOwn.launch("image/*") }
            // a picture for the turned phone as well (with only one chosen, it serves both ways)
            val pickOwnLand = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri ->
                if (uri != null) Thread {
                    runCatching {
                        val out = java.io.File(ctx.filesDir, "launcher_wall_land_" + System.currentTimeMillis() + ".img")
                        ctx.contentResolver.openInputStream(uri)?.use { i -> out.outputStream().use { o -> i.copyTo(o) } }
                        uprightPhoto(out)
                        ctx.filesDir.listFiles { f -> f.name.startsWith("launcher_wall_land_") && f != out }?.forEach { it.delete() }
                        android.os.Handler(android.os.Looper.getMainLooper()).post { LauncherPrefs.wallFileLand = out.path; save() }
                    }
                }.start()
            }
            // a moving wallpaper: a video or a GIF
            val pickLive = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) Thread {
                    runCatching {
                        val gif = (ctx.contentResolver.getType(uri) ?: "").contains("gif")
                        val out = java.io.File(ctx.filesDir, "launcher_live_wall_" + System.currentTimeMillis() + if (gif) ".gif" else ".mp4")
                        ctx.contentResolver.openInputStream(uri)?.use { i -> out.outputStream().use { o -> i.copyTo(o) } }
                        ctx.filesDir.listFiles { f -> f.name.startsWith("launcher_live_wall_") && f != out }?.forEach { it.delete() }
                        android.os.Handler(android.os.Looper.getMainLooper()).post { LauncherPrefs.wallLive = out.path; save() }
                    }
                }.start()
            }
            ValueRow("video", tr("Live wallpaper (video or GIF)", "Canlı duvar kağıdı (video veya GIF)"), if (LauncherPrefs.wallLive.isNotEmpty()) tr("On", "Açık") else "") { pickLive.launch(arrayOf("video/*", "image/gif")) }
            if (LauncherPrefs.wallLive.isNotEmpty()) ValueRow("close", tr("Remove the live wallpaper", "Canlı duvar kağıdını kaldır"), "") {
                runCatching { java.io.File(LauncherPrefs.wallLive).delete() }; LauncherPrefs.wallLive = ""; save()
            }
            ValueRow("image", tr("Custom wallpaper (upright)", "Kendi duvar kağıdın (dikey)"), if (LauncherPrefs.wallFile.isNotEmpty()) tr("On", "Açık") else "") { pickOwn.launch("image/*") }
            ValueRow("image", tr("Custom wallpaper (turned phone)", "Kendi duvar kağıdın (yatay)"), if (LauncherPrefs.wallFileLand.isNotEmpty()) tr("On", "Açık") else "") { pickOwnLand.launch("image/*") }
            if (LauncherPrefs.wallFileLand.isNotEmpty()) ValueRow("close", tr("Remove the turned-phone picture", "Yatay resmi kaldır"), "") { LauncherPrefs.wallFileLand = ""; save() }
            if (LauncherPrefs.wallFile.isNotEmpty()) ValueRow("close", tr("Use the look's own wallpaper", "Görünümün kendi duvar kağıdını kullan"), "") { LauncherPrefs.wallFile = ""; save() }
            // Supernova's default picture (the dark mountain): back on the phone at once, over a picture the person had chosen
            if (isSupernovaLook(cur.id)) ValueRow("image", tr("Default wallpaper", "Varsayılan duvar kağıdı"), "") { PhoneWall.useDefault(ctx, cur.id) }
            // while Pulse is the home app its picture is the phone's wallpaper too (the recent apps show it); the phone's own comes back when Pulse is not the home app
            var phoneSync by remember { mutableStateOf(PhoneWall.enabled(ctx)) }
            SwitchLine("image", tr("Phone wallpaper follows the launcher", "Telefon duvar kağıdı launcher'ı izlesin"), phoneSync) { phoneSync = it; PhoneWall.setEnabled(ctx, it) }
            if (PhoneWall.hasBackup(ctx)) ValueRow("history", tr("Bring back the phone's own wallpaper", "Telefonun eski duvar kağıdını geri getir"), "") { PhoneWall.restore(ctx) }
            ValueRow("image", tr("Set as phone wallpaper", "Telefon duvar kağıdı yap"), "") {
                val id = cur.id
                // full-size decode is slow: off the main thread, the result is reported on it
                Thread {
                    val ok = setPhoneWallpaper(ctx, id)
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        android.widget.Toast.makeText(ctx, if (ok) tr("Wallpaper set", "Duvar kağıdı ayarlandı") else tr("Could not set the wallpaper", "Duvar kağıdı ayarlanamadı"), android.widget.Toast.LENGTH_SHORT).show()
                    }
                }.start()
            }
        }
        if (cat == "widgets") Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ValueRow("add", tr("Add gadget", "Gadget ekle"), "") { pickWidget = true }
            val mgr = android.appwidget.AppWidgetManager.getInstance(ctx)
            placedWidgets().forEach { w ->
                val info = mgr.getAppWidgetInfo(w.id) ?: return@forEach
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    // the live widget is only a picture here: a tap on it must not open what the widget opens (a web page, an app)
                    Box(Modifier.weight(1f)) {
                        WidgetPreview(info, w.id, Modifier.fillMaxWidth())
                        Box(Modifier.matchParentSize().clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { })
                    }
                    Box(Modifier.size(40.dp).clickable { removeWidget(ctx, w.id) }, contentAlignment = Alignment.Center) { PIcon("close", T.text, 22.dp) }
                }
            }
        }
        // the Windows desktops: which shortcuts sit on the desktop (system icons and Pulse's own apps)
        if (cat == "desktop" && cur.id in setOf("win11", "win10", "win10black", "win7", "win95", "xp")) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            desktopItems().forEach { it ->
                SwitchLine(it.iconKey ?: "apps", it.label, it.pkg in LauncherPrefs.desktopOn) { on ->
                    LauncherPrefs.desktopOn = if (on) LauncherPrefs.desktopOn + it.pkg else LauncherPrefs.desktopOn - it.pkg; save()
                }
            }
        }
        // PC mode: the whole screen is the desktop, with the look's own lock screen
        if (cat == "desktop" && cur.id in WINDOWED_LOOKS) { PcModeSettings(); AppWindowSettings() }
        if (cat == "home") Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // the owner's ready-made set-up of the apps list (folders, hidden tools, dock, 5 x 6 grid): only when asked for
            // the extras of the big launchers: a page for each widget, loops, labels, another grid for the turned phone, unused apps, backups, the web search
            SwitchLine("folder", tr("Smart folders (games, media, communication ...)", "Akıllı klasörler (oyunlar, medya, iletişim ...)"), LauncherPrefs.smartFolders) { LauncherPrefs.smartFolders = it; save() }
            SwitchLine("widgets", tr("A page for each widget", "Her widget için bir sayfa"), LauncherPrefs.widgetPages) { LauncherPrefs.widgetPages = it; save() }
            SwitchLine("rotate", tr("Pages go round (infinite scroll)", "Sayfalar baştan dönsün (sonsuz kaydırma)"), LauncherPrefs.loopScroll) { LauncherPrefs.loopScroll = it; save() }
            SwitchLine("keyboard", tr("Alt+Tab switches the launcher windows (blocks the Android app switch)", "Alt+Tab launcher pencerelerini değiştirsin (Android uygulama geçişini engeller)"), LauncherPrefs.blockAltTab) { LauncherPrefs.blockAltTab = it; save() }
            SwitchLine("details", tr("Windows snap to the screen edge when dragged there", "Pencereler kenara sürüklenince ekrana yapışsın"), LauncherPrefs.dragSnap) { LauncherPrefs.dragSnap = it; save() }
            SwitchLine("details", tr("Small windows show the page scaled to fit", "Küçük pencereler sayfayı sığdırıp küçülterek göstersin"), LauncherPrefs.fitWindows) { LauncherPrefs.fitWindows = it; save() }
            SwitchLine("image", tr("Wallpaper slides with the pages", "Duvar kağıdı sayfalarla kaysın"), LauncherPrefs.wallScroll) { LauncherPrefs.wallScroll = it; save() }
            SwitchLine("rename", tr("Names may take two lines", "Adlar iki satır olabilsin"), LauncherPrefs.twoLineLabels) { LauncherPrefs.twoLineLabels = it; save() }
            SliderRow("${tr("Turned phone: columns", "Yatay ekran: sütun")}: ${if (LauncherPrefs.landColumns == 0) tr("same", "aynı") else LauncherPrefs.landColumns.toString()}", LauncherPrefs.landColumns.toFloat(), 0f..12f) {
                LauncherPrefs.landColumns = it.roundToInt(); save()
            }
            SliderRow("${tr("Turned phone: rows", "Yatay ekran: satır")}: ${if (LauncherPrefs.landRows == 0) tr("same", "aynı") else LauncherPrefs.landRows.toString()}", LauncherPrefs.landRows.toFloat(), 0f..12f) {
                LauncherPrefs.landRows = it.roundToInt(); save()
            }
            SliderRow("${tr("Hide apps not opened for days", "Şu kadar gündür açılmayan uygulamaları gizle")}: ${if (LauncherPrefs.hideUnusedDays == 0) tr("off", "kapalı") else LauncherPrefs.hideUnusedDays.toString()}", LauncherPrefs.hideUnusedDays.toFloat(), 0f..90f) {
                LauncherPrefs.hideUnusedDays = it.roundToInt(); save()
            }
            SwitchLine("history", tr("Daily backup of these settings", "Bu ayarların günlük yedeği"), LauncherPrefs.dailyBackup) { LauncherPrefs.dailyBackup = it; save() }
            if (LauncherPrefs.dailyBackup) ValueRow("history", tr("Bring back the last daily backup", "Son günlük yedeği geri getir"), "") {
                android.widget.Toast.makeText(ctx, if (LauncherPrefs.restoreDaily(ctx)) tr("Restored", "Geri getirildi") else tr("No backup yet", "Yedek yok"), android.widget.Toast.LENGTH_SHORT).show()
            }
            // other apps in windows of the desktop need Android's freeform windows: switched on here (the permission by one adb command, or root / Shizuku)
            ValueRow("gridView", tr("Freeform windows for other apps", "Diğer uygulamalar için serbest pencereler"), if (FreeformSetup.isOn(ctx)) tr("On (restart if they do not open as windows)", "Açık (pencere olmazsa yeniden başlat)") else tr("Off", "Kapalı")) {
                val r = FreeformSetup.enable(ctx)
                android.widget.Toast.makeText(ctx, when (r) {
                    "on" -> tr("On. Restart the phone if apps still open full screen", "Açıldı. Uygulamalar hâlâ tam ekran açılırsa telefonu yeniden başlat")
                    "needs-adb" -> tr("Needs one command on a computer; it is copied: ${FreeformSetup.ADB_GRANT}", "Bilgisayarda bir komut gerek; kopyalandı: ${FreeformSetup.ADB_GRANT}")
                    else -> tr("Could not switch it on", "Açılamadı")
                }, android.widget.Toast.LENGTH_LONG).show()
            }
            ValueRow("gridView", tr("Icon animation when tapped", "Simgeye dokununca animasyon"), LauncherPrefs.iconAnim) {
                val all = listOf("none", "zoom", "flip", "rotate", "bounce")
                LauncherPrefs.iconAnim = all[(all.indexOf(LauncherPrefs.iconAnim) + 1) % all.size]; save()
            }
            ValueRow("globe", tr("News", "Haberler"), "RSS") { showNews = true }
            if (cur.id == "win11" && android.os.Build.VERSION.SDK_INT >= 31) SwitchLine("palette", tr("See-through apps in windows", "Pencerelerde şeffaf uygulamalar"), LauncherPrefs.glassApps) { LauncherPrefs.glassApps = it; save() }
            // the Win+X menu of Windows 10 and 11: which items, in which order
            if (cur.id in setOf("win11", "win10", "win10black")) ValueRow("menu", tr("Win+X menu", "Win+X menüsü"), "") { showWinX = true }
            ValueRow("search", tr("Web search", "Web araması"), LauncherPrefs.searchEngine) {
                val all = listOf("google", "duckduckgo", "bing", "brave", "yandex", "startpage")
                LauncherPrefs.searchEngine = all[(all.indexOf(LauncherPrefs.searchEngine) + 1) % all.size]; save()
            }
            ValueRow("folder", tr("Set up like my phone", "Telefonum gibi kur"), "") {
                Thread {
                    val n = MyLayout.apply(ctx, loadApps(ctx))
                    android.os.Handler(android.os.Looper.getMainLooper()).post { android.widget.Toast.makeText(ctx, tr("$n apps placed", "$n uygulama yerleşti"), android.widget.Toast.LENGTH_SHORT).show() }
                }.start()
            }
            if (cur.id.startsWith("winphone")) SwitchLine("gridView", tr("Live tiles", "Canlı kutucuklar"), LauncherPrefs.phoneTiles) { LauncherPrefs.phoneTiles = it; save() }
            if (cur.id.startsWith("winphone") && LauncherPrefs.phoneTiles) {
                Text(tr("Tile layout", "Kutucuk düzeni"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("auto" to tr("Mixed", "Karışık"), "medium" to tr("All medium", "Hepsi orta"), "small" to tr("All small", "Hepsi küçük")).forEach { (k, n) ->
                        com.umutk.pulse.PChip(LauncherPrefs.tileMode == k, n) { LauncherPrefs.tileMode = k; LauncherPrefs.tileSizes = emptyMap(); save() }
                    }
                }
            }
            SwitchLine("settings", tr("Buttons at the top right", "Sağ üstteki düğmeler"), LauncherPrefs.topChips) { LauncherPrefs.topChips = it; save() }
            SwitchLine("phone", tr("Start menu: phone panel on the right", "Başlat menüsü: sağda telefon paneli"), LauncherPrefs.phonePanel) { LauncherPrefs.phonePanel = it; save() }
            SwitchLine("contacts", tr("Search finds contacts (tap to call)", "Arama kişileri de bulur (dokununca arar)"), LauncherPrefs.searchContacts) {
                LauncherPrefs.searchContacts = it; save()
                // the contacts (and the phone, for calling at once) are asked for when it is turned on
                if (it) (ctx as? android.app.Activity)?.let { a -> androidx.core.app.ActivityCompat.requestPermissions(a, arrayOf(android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.CALL_PHONE), 7301) }
            }
            if (cur.id in setOf("win11", "win10", "win7", "xp", "win95")) SwitchLine("clock", tr("Desktop clock gadget", "Masaüstü saat gadget'ı"), LauncherPrefs.desktopClock) { LauncherPrefs.desktopClock = it; save() }
            // frosted glass for the dock of the Material looks, and how solid the dock is
            if (cur.id in setOf("material", "amoled", "oneui", "coloros")) {
                SwitchLine("palette", tr("Glass dock", "Cam dock"), LauncherPrefs.dockGlass) { LauncherPrefs.dockGlass = it; save() }
                SliderRow("${tr("Dock solidity", "Dock yoğunluğu")}: ${LauncherPrefs.dockAlpha}%", LauncherPrefs.dockAlpha.toFloat(), 20f..100f) { LauncherPrefs.dockAlpha = it.roundToInt(); save() }
            }
            // the Material looks can take the phone's own colours (Material You)
            if (cur.id in setOf("material", "amoled", "oneui", "coloros")) {
                var accMode by remember { mutableStateOf(DeviceAccent.mode(ctx)) }
                ValueRow("palette", tr("Accent colours", "Vurgu renkleri"), when (accMode) { "device" -> tr("Device (Material You)", "Cihaz (Material You)"); "palette" -> "Palette"; else -> tr("White", "Beyaz") }) {
                    val all = listOf("off", "device", "palette").filter { it != "device" || DeviceAccent.available }
                    accMode = all[(all.indexOf(accMode) + 1) % all.size]; DeviceAccent.setMode(ctx, accMode)
                }
            }
            if (cur.id == "win11") ValueRow("image", tr("Desktop and Explorer icons", "Masaüstü ve Gezgin ikonları"), if (LauncherPrefs.deskIcons == "line") tr("Line", "Çizgi") else tr("Fluent colour", "Renkli Fluent")) {
                LauncherPrefs.deskIcons = if (LauncherPrefs.deskIcons == "line") "colour" else "line"; save()
            }
            if (cur.id == "win11") SwitchLine("palette", tr("Start button in the accent colour", "Başlat düğmesi vurgu renginde"), LauncherPrefs.startLogoAccent) { LauncherPrefs.startLogoAccent = it; save() }
            if (cur.id in setOf("win11", "win10", "win7", "xp", "win95")) ValueRow("notes", tr("Add a sticky note", "Yapışkan not ekle"), "") { stickyNoteProvider(ctx)?.let(addWidget) }
            SwitchLine("clock", tr("Clock and date", "Saat ve tarih"), LauncherPrefs.clock) { LauncherPrefs.clock = it; save() }
            SwitchLine("apps", tr("Apps on the home screen", "Ana ekranda uygulamalar"), LauncherPrefs.homeApps) { LauncherPrefs.homeApps = it; save() }
            SwitchLine("gridView", tr("Open apps in windows", "Uygulamaları pencerede aç"), LauncherPrefs.windowed) { LauncherPrefs.windowed = it; save() }
            SwitchLine("gridView", tr("Vertical scrolling", "Dikey kaydırma"), LauncherPrefs.vertical) { LauncherPrefs.vertical = it; save() }
            SwitchLine("rotate", tr("Lock to portrait", "Dikey ekranda kilitle"), LauncherPrefs.lockPortrait) { LauncherPrefs.lockPortrait = it; save() }
            SwitchLine("fullscreen", tr("Hide status bar", "Durum çubuğunu gizle"), LauncherPrefs.fullScreen) { LauncherPrefs.fullScreen = it; save() }
            SwitchLine("pin", tr("Windows Phone: dock on the left edge", "Windows Phone: sol kenarda dock"), LauncherPrefs.wpSideDock) { LauncherPrefs.wpSideDock = it; save() }
            SwitchLine("blur", tr("Linux: see-through panels and windows", "Linux: şeffaf panel ve pencereler"), LauncherPrefs.linuxGlass) { LauncherPrefs.linuxGlass = it; save() }
            SliderRow("${tr("Columns", "Sütun")}: ${LauncherPrefs.columns}", LauncherPrefs.columns.toFloat(), 2f..12f) {
                LauncherPrefs.columns = it.roundToInt(); save()
            }
            SliderRow("${tr("Rows", "Satır")}: ${LauncherPrefs.rows}", LauncherPrefs.rows.toFloat(), 3f..12f) {
                LauncherPrefs.rows = it.roundToInt(); save()
            }
            SliderRow("${tr("Icon size", "Simge boyutu")}: ${LauncherPrefs.iconDp}", LauncherPrefs.iconDp.toFloat(), 24f..64f) {
                LauncherPrefs.iconDp = it.roundToInt(); save()
            }
            SwitchLine("notes", tr("Names under the icons", "Simgelerin altında adlar"), LauncherPrefs.labels) { LauncherPrefs.labels = it; save() }
            SwitchLine("window", tr("Apps in windows on the Windows and Linux desktops", "Windows ve Linux masaüstlerinde uygulamalar pencerede"), LauncherPrefs.windowedApps) { LauncherPrefs.windowedApps = it; save() }
            // the look inside those windows: the desktop's own (default) or the look each app keeps in its own settings
            if (LauncherPrefs.windowedApps) ValueRow("palette", tr("Look of apps in windows", "Penceredeki uygulamaların görünümü"),
                if (LauncherPrefs.windowLook == "own") tr("Each app's own", "Her uygulamanın kendi") else tr("The desktop's", "Masaüstününki")) {
                LauncherPrefs.windowLook = if (LauncherPrefs.windowLook == "own") "desktop" else "own"; save()
            }
            SwitchLine("pin", tr("Shortcut arrow on app icons", "Uygulama simgelerinde kısayol oku"), LauncherPrefs.shortcutArrows) { LauncherPrefs.shortcutArrows = it; save() }
            SwitchLine("grid", tr("Desktop icons on a grid (off: place them anywhere)", "Masaüstü simgeleri ızgarada (kapalı: istediğin yere koy)"), LauncherPrefs.snapIcons) { LauncherPrefs.snapIcons = it; save() }
            SwitchLine("scale", tr("Gadgets on the grid (off: place and size them freely)", "Gadget'lar ızgarada (kapalı: serbest yerleştir ve boyutlandır)"), LauncherPrefs.snapWidgets) { LauncherPrefs.snapWidgets = it; save() }
            if (LauncherPrefs.snapIcons) {
                SwitchLine("grid", tr("Fill empty spaces (icons move up into a gap)", "Boşlukları doldur (simgeler boşluğa kayar)"), LauncherPrefs.fillGaps) { LauncherPrefs.fillGaps = it; save() }
                SliderRow("${tr("Desktop grid, upright", "Masaüstü ızgarası, dikey")}: ${LauncherPrefs.deskColsPort} x ${LauncherPrefs.deskRowsPort}  ·  ${tr("columns", "sütun")}", LauncherPrefs.deskColsPort.toFloat(), 3f..12f) { LauncherPrefs.deskColsPort = it.roundToInt(); save() }
                SliderRow("${tr("Desktop grid, upright", "Masaüstü ızgarası, dikey")}: ${LauncherPrefs.deskColsPort} x ${LauncherPrefs.deskRowsPort}  ·  ${tr("rows", "satır")}", LauncherPrefs.deskRowsPort.toFloat(), 4f..20f) { LauncherPrefs.deskRowsPort = it.roundToInt(); save() }
                SliderRow("${tr("Desktop grid, turned", "Masaüstü ızgarası, yatay")}: ${LauncherPrefs.deskColsLand} x ${LauncherPrefs.deskRowsLand}  ·  ${tr("columns", "sütun")}", LauncherPrefs.deskColsLand.toFloat(), 4f..24f) { LauncherPrefs.deskColsLand = it.roundToInt(); save() }
                SliderRow("${tr("Desktop grid, turned", "Masaüstü ızgarası, yatay")}: ${LauncherPrefs.deskColsLand} x ${LauncherPrefs.deskRowsLand}  ·  ${tr("rows", "satır")}", LauncherPrefs.deskRowsLand.toFloat(), 2f..16f) { LauncherPrefs.deskRowsLand = it.roundToInt(); save() }
            }
            Text(tr("Glass of the taskbar and menus", "Görev çubuğu ve menü camı"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("pulse" to "Pulse", "material" to "Windows Material", "dark" to tr("Darker", "Daha koyu"), "soft" to tr("Less blur", "Az bulanık"), "clear" to tr("Clear", "Şeffaf")).forEach { (k, n) ->
                    com.umutk.pulse.PChip(LauncherPrefs.glassStyle == k, n) { LauncherPrefs.glassStyle = k; save() }
                }
            }
            // Windows Material: its darker and lighter versions, and how see-through it is, set by hand
            if (LauncherPrefs.glassStyle == "material") {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.umutk.pulse.PChip(LauncherPrefs.matTone <= -40, tr("Darker", "Daha koyu")) { LauncherPrefs.matTone = -70; save() }
                    com.umutk.pulse.PChip(LauncherPrefs.matTone in -39..39, tr("Standard", "Standart")) { LauncherPrefs.matTone = 0; save() }
                    com.umutk.pulse.PChip(LauncherPrefs.matTone >= 40, tr("Lighter", "Daha açık")) { LauncherPrefs.matTone = 70; save() }
                }
                SliderRow("${tr("Tone, dark to light", "Ton, koyudan açığa")}: ${LauncherPrefs.matTone}", LauncherPrefs.matTone.toFloat(), -100f..100f) { LauncherPrefs.matTone = it.roundToInt(); save() }
                SliderRow("${tr("Transparency", "Şeffaflık")}: ${LauncherPrefs.matClear}%", LauncherPrefs.matClear.toFloat(), 0f..90f) { LauncherPrefs.matClear = it.roundToInt(); save() }
            }
            if (cur.id in setOf("win11", "win10", "win10black", "win7", "xp", "win95")) SwitchLine("eyeOff", tr("Automatically hide the taskbar", "Görev çubuğunu otomatik gizle"), LauncherPrefs.taskbarAutoHide) { LauncherPrefs.taskbarAutoHide = it; LauncherSession.taskbarPeek = false; save() }
            SwitchLine("window", tr("Extra blur: flyouts and the taskbar show the desktop picture blurred behind them, in every Windows look", "Ekstra bulanıklık: açılır paneller ve görev çubuğu, masaüstü resmini bulanık gösterir (her Windows görünümünde)"), LauncherPrefs.blurAll) { LauncherPrefs.blurAll = it; save() }
            if (LauncherPrefs.blurAll) SliderRow("${tr("Blur", "Bulanıklık")}: ${LauncherPrefs.blurAmt}", LauncherPrefs.blurAmt.toFloat(), 0f..60f) { LauncherPrefs.blurAmt = it.roundToInt(); save() }
            SliderRow("${tr("Space between icons", "Simgeler arası boşluk")}: ${LauncherPrefs.iconSpace}%", LauncherPrefs.iconSpace.toFloat(), 60f..160f) { LauncherPrefs.iconSpace = it.roundToInt(); save() }
            SliderRow("${tr("Label size", "Ad yazısı boyutu")}: ${LauncherPrefs.labelScale}%", LauncherPrefs.labelScale.toFloat(), 60f..160f) { LauncherPrefs.labelScale = it.roundToInt(); save() }
            SwitchLine("sort", tr("Apps list A-Z with a letter strip", "Uygulama listesi A-Z, kenarda harf şeridi"), LauncherPrefs.drawerAz) { LauncherPrefs.drawerAz = it; save() }
            SwitchLine("calendar", tr("At a glance: alarm, next event, battery under the clock", "Bir bakışta: saatin altında alarm, sıradaki etkinlik, pil"), LauncherPrefs.glance) { LauncherPrefs.glance = it; save() }
            SwitchLine("gridView", tr("Page dots", "Sayfa noktaları"), LauncherPrefs.pageDots) { LauncherPrefs.pageDots = it; save() }
            Text(tr("Page effect", "Sayfa efekti"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("simple" to tr("Simple", "Basit"), "cube" to tr("Cube", "Küp"), "zoom" to tr("Zoom fade", "Yakınlaş"), "stack" to tr("Card stack", "Kart yığını"), "flip" to tr("Flip", "Çevir")).forEach { (k, n) ->
                    com.umutk.pulse.PChip(LauncherPrefs.pageEffect == k, n) { LauncherPrefs.pageEffect = k; save() }
                }
            }
        }
        if (cat == "dock") Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SwitchLine("apps", tr("Show dock", "Dok görünsün"), LauncherPrefs.dockShown) { LauncherPrefs.dockShown = it; save() }
            ValueRow("pin", tr("Pinned apps", "Sabitli uygulamalar"),
                if (LauncherPrefs.dock.isEmpty()) tr("Automatic", "Otomatik") else "${LauncherPrefs.dock.size}/${LauncherPrefs.dockCount}") { pickDock = true }
            SliderRow("${tr("Icons in the dock", "Dok'taki simge")}: ${LauncherPrefs.dockCount}", LauncherPrefs.dockCount.toFloat(), 3f..7f) {
                LauncherPrefs.dockCount = it.roundToInt(); save()
            }
        }
        if (cat == "apps") Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ValueRow("sort", tr("Sort", "Sıralama"), sortLabel(LauncherPrefs.sort)) { pickSort = true }
            SliderRow("${tr("Drawer columns", "Çekmece sütunu")}: ${LauncherPrefs.drawerColumns}", LauncherPrefs.drawerColumns.toFloat(), 2f..8f) {
                LauncherPrefs.drawerColumns = it.roundToInt(); save()
            }
            SliderRow("${tr("Drawer icon size", "Çekmece simge boyutu")}: ${if (LauncherPrefs.drawerIconDp == 0) tr("as home", "ana ekranla aynı") else LauncherPrefs.drawerIconDp.toString()}", (if (LauncherPrefs.drawerIconDp == 0) LauncherPrefs.iconDp else LauncherPrefs.drawerIconDp).toFloat(), 24f..72f) {
                LauncherPrefs.drawerIconDp = it.roundToInt(); save()
            }
            ValueRow("eyeOff", tr("Hidden apps", "Gizli uygulamalar"), "${LauncherPrefs.hidden.size}") { pickHidden = true }
            ValueRow("palette", tr("Icon pack", "Simge paketi"), (if (PulseIconPacks.isBuiltin(LauncherPrefs.iconPack)) PulseIconPacks.label(LauncherPrefs.iconPack) else IconPacks.installed(ctx).firstOrNull { it.pkg == LauncherPrefs.iconPack }?.label) ?: tr("Default", "Varsayılan")) { pickPack = true }
        }
        if (cat == "gestures") Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // gestures
            fun gname(k: String) = GESTURE_ACTIONS.firstOrNull { it.first == k }?.let { tr(it.second, it.third) }.orEmpty()
            ValueRow("lock", tr("Double tap", "Çift dokunuş"), gname(LauncherPrefs.gDouble)) { pickGesture = 1 }
            ValueRow("up", tr("Swipe up", "Yukarı kaydır"), gname(LauncherPrefs.gUp)) { pickGesture = 2 }
            ValueRow("down", tr("Swipe down", "Aşağı kaydır"), gname(LauncherPrefs.gDown)) { pickGesture = 3 }
            ValueRow("zoomIn", tr("Pinch in (two fingers)", "İki parmakla kıstır"), gname(LauncherPrefs.gPinchIn)) { pickGesture = 4 }
            ValueRow("zoomOut", tr("Pinch out (two fingers)", "İki parmakla aç"), gname(LauncherPrefs.gPinchOut)) { pickGesture = 5 }
            ValueRow("up", tr("Two fingers up", "İki parmakla yukarı"), gname(LauncherPrefs.gDualUp)) { pickGesture = 6 }
            ValueRow("down", tr("Two fingers down", "İki parmakla aşağı"), gname(LauncherPrefs.gDualDown)) { pickGesture = 7 }
            ValueRow("back", tr("Two fingers left", "İki parmakla sola"), gname(LauncherPrefs.gDualLeft)) { pickGesture = 8 }
            ValueRow("forward", tr("Two fingers right", "İki parmakla sağa"), gname(LauncherPrefs.gDualRight)) { pickGesture = 9 }
            GX_GESTURES.forEachIndexed { i, g -> ValueRow(g[3], tr(g[1], g[2]), gname(gxAction(g[0]))) { pickGesture = 20 + i } }
            ValueRow("home", tr("Home page", "Ana sayfa"), "${LauncherPrefs.homePage + 1}") { LauncherPrefs.homePage = (LauncherPrefs.homePage + 1) % 5; save() }
            Text(tr("The lock and notification gestures use the \"Pulse · Screen cover layer\" accessibility service.", "Kilit ve bildirim hareketleri \"Pulse · Screen cover layer\" erişilebilirlik hizmetini kullanır."), color = T.sub, fontSize = 12.sp)
            SwitchLine("sensors", tr("Tick on long press", "Uzun basınca titreşim"), LauncherPrefs.haptic) { LauncherPrefs.haptic = it; save() }
        }
        if (cat == "feel") Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (cur.id in com.umutk.pulse.loginLooks) {
                SwitchLine("power", tr("Boot screen when the launcher starts", "Başlatıcı açılırken önyükleme ekranı"), LauncherPrefs.bootScreen) { LauncherPrefs.bootScreen = it; save() }
                SwitchLine("users", tr("Sign-in screen when the launcher starts", "Başlatıcı açılırken giriş ekranı"), LauncherPrefs.loginScreen) { LauncherPrefs.loginScreen = it; save() }
                SwitchLine("refresh", tr("Show them at every start (off: only now and then)", "Her açılışta göster (kapalı: yalnızca ara sıra)"), LauncherPrefs.bootEvery) { LauncherPrefs.bootEvery = it; save() }
                SwitchLine("bug", tr("Surprises at the start (now and then a BIOS screen, rarely a fake blue screen)", "Açılışta sürprizler (ara sıra BIOS ekranı, nadiren sahte mavi ekran)"), LauncherPrefs.bootEggs) { LauncherPrefs.bootEggs = it; save() }
            }
            if (cur.id in setOf("win95", "xp")) SwitchLine("help", tr("Office Assistant (Clippy) on the desktop", "Masaüstünde Office Yardımcısı (Clippy)"), LauncherPrefs.clippy) { LauncherPrefs.clippy = it; save() }
            if (cur.id in setOf("win95", "xp") && LauncherPrefs.clippy) com.umutk.pulse.extras.store.InlinePackRow("clippy", tr("Office Assistant pictures", "Office Yardımcısı resimleri"))
            // icons
            Text(tr("App picture shape", "Uygulama resmi şekli"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("oneui" to "One UI", "squircle" to tr("Squircle", "Yumuşak kare"), "circle" to tr("Circle", "Daire"), "rounded" to tr("Rounded", "Yuvarlak köşe"), "square" to tr("Square", "Kare")).forEach { (k, n) ->
                    com.umutk.pulse.PChip(LauncherPrefs.iconShape == k, n) { LauncherPrefs.iconShape = k; save() }
                }
            }
            // the accent of the Windows 11 launcher (the logo, the open-window bars, the selections): the system's own, or one of the Windows colours
            if (cur.id == "win11") {
                Text(tr("Accent colour", "Vurgu rengi"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // the first swatch is the look's own accent
                    Box(Modifier.size(32.dp).clip(androidx.compose.foundation.shape.CircleShape).background(com.umutk.pulse.Look.accent).then(if (!LauncherPrefs.accentOn) Modifier.border(3.dp, T.text, androidx.compose.foundation.shape.CircleShape) else Modifier).clickable { LauncherPrefs.accentOn = false; save() })
                    com.umutk.pulse.accentsFor(false).forEach { c ->
                        val on = LauncherPrefs.accentOn && LauncherPrefs.accentArgb == c.toArgb()
                        Box(Modifier.size(32.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c).then(if (on) Modifier.border(3.dp, T.text, androidx.compose.foundation.shape.CircleShape) else Modifier).clickable { LauncherPrefs.accentArgb = c.toArgb(); LauncherPrefs.accentOn = true; save() })
                    }
                }
            }
            // wallpaper
            SwitchLine("image", tr("A different wallpaper every day", "Her gün farklı duvar kağıdı"), LauncherPrefs.wallDaily) { LauncherPrefs.wallDaily = it; save() }
            SwitchLine("volume", tr("Sound effects (start-up chime, clicks)", "Ses efektleri (açılış sesi, tıklama)"), LauncherPrefs.sounds) { LauncherPrefs.sounds = it; save() }
            SliderRow("${tr("Darken the wallpaper", "Duvar kağıdını karart")}: ${LauncherPrefs.wallDim}%", LauncherPrefs.wallDim.toFloat(), 0f..70f) { LauncherPrefs.wallDim = it.roundToInt(); save() }
            SliderRow("${tr("Blur the wallpaper", "Duvar kağıdını bulanıklaştır")}: ${LauncherPrefs.wallBlur}", LauncherPrefs.wallBlur.toFloat(), 0f..24f) { LauncherPrefs.wallBlur = it.roundToInt(); save() }
            if (cur.id == "win11") SliderRow("${tr("Transparency of the taskbar and menus", "Görev çubuğu ve menü şeffaflığı")}: ${LauncherPrefs.glass}%", LauncherPrefs.glass.toFloat(), 0f..80f) { LauncherPrefs.glass = it.roundToInt(); save() }
        }
        if (cat == "screen") Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // clock and screen
            SwitchLine("clock", tr("24-hour clock", "24 saatlik saat"), LauncherPrefs.clock24) { LauncherPrefs.clock24 = it; save() }
            SwitchLine("clock", tr("Seconds on the desktop clock", "Masaüstü saatinde saniye"), LauncherPrefs.clockSeconds) { LauncherPrefs.clockSeconds = it; save() }
            Text(tr("Date in the taskbar", "Görev çubuğunda tarih"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("dmy" to "31/12/26", "mdy" to "12/31/26", "ymd" to "2026-12-31").forEach { (k, n) -> com.umutk.pulse.PChip(LauncherPrefs.dateFmt == k, n) { LauncherPrefs.dateFmt = k; save() } }
            }
            SwitchLine("light", tr("Keep the screen on at home", "Ana ekranda ekran açık kalsın"), LauncherPrefs.keepOn) { LauncherPrefs.keepOn = it; save() }
            SwitchLine("search", tr("Keyboard opens in the apps search", "Uygulama aramasında klavye açılsın"), LauncherPrefs.searchFocus) { LauncherPrefs.searchFocus = it; save() }
            SwitchLine("lock", tr("Lock the layout (gadgets stay where they are)", "Düzeni kilitle (gadget'lar yerinde kalır)"), LauncherPrefs.lockLayout) { LauncherPrefs.lockLayout = it; save() }
        }
        if (cat == "folders") Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(tr("Folder picture", "Klasör resmi"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("grid" to tr("Grid", "Izgara"), "line" to tr("Line", "Satır"), "stack" to tr("Stack", "Yığın")).forEach { (k, n) ->
                    com.umutk.pulse.PChip(LauncherPrefs.folderStyle == k, n) { LauncherPrefs.folderStyle = k; save() }
                }
            }
        }
        if (cat == "menu") MenuEditor()
        if (cat == "badges") Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SwitchLine("bell", tr("Notification badges on the app pictures", "Uygulama resimlerinde bildirim sayısı"), LauncherPrefs.badges) { LauncherPrefs.badges = it; save() }
            if (LauncherPrefs.badges) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("number" to tr("Numbers", "Sayı"), "dot" to tr("Dots", "Nokta")).forEach { (k, n) -> com.umutk.pulse.PChip(LauncherPrefs.badgeStyle == k, n) { LauncherPrefs.badgeStyle = k; save() } }
            }
            Text(tr("Badges need notification access for one of Pulse's listeners (Notification history).", "Rozetler için Pulse'un bildirim erişimi (Bildirim geçmişi) açık olmalı."), color = T.sub, fontSize = 12.sp)
        }
        if (cat == "system") Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ValueRow("home", tr("Default home app", "Varsayılan ana ekran"), if (isHome) tr("Yes", "Evet") else tr("No", "Hayır")) {
                ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            }
            // try a launcher without making it the home app: Pulse's own, or any other home app on the phone
            ValueRow("play", tr("Open Pulse launcher", "Pulse ana ekranını aç"), tr("Test", "Dene")) {
                runCatching { ctx.startActivity(Intent(ctx, LauncherActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            ValueRow("apps", tr("Open another launcher", "Başka ana ekranı aç"), "") { pickHome = true }
            // the phone takes the home back by itself on some models: Pulse puts itself back (root or Shizuku)
            var keep by remember { mutableStateOf(HomeKeeper.enabled(ctx)) }
            SwitchLine("lock", tr("Keep Pulse as home app", "Pulse ana ekran olarak kalsın"), keep) { keep = it; HomeKeeper.setEnabled(ctx, it) }
        }
        if (cat == "backup") Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ValueRow("save", tr("Export launcher settings", "Ana ekran ayarlarını dışa aktar"), "Download/PulseLauncher.properties") {
                android.widget.Toast.makeText(ctx, if (LauncherPrefs.exportSettings(ctx)) tr("Saved to Download", "Download'a kaydedildi") else tr("Could not save", "Kaydedilemedi"), android.widget.Toast.LENGTH_SHORT).show()
            }
            ValueRow("download", tr("Import launcher settings", "Ana ekran ayarlarını içe aktar"), "Download/PulseLauncher.properties") {
                android.widget.Toast.makeText(ctx, if (LauncherPrefs.importSettings(ctx)) tr("Settings loaded", "Ayarlar yüklendi") else tr("No file found in Download", "Download'da dosya yok"), android.widget.Toast.LENGTH_SHORT).show()
            }
            ValueRow("restore", tr("Reset launcher", "Ana ekranı sıfırla"), "") { askReset = true }
            ValueRow("palette", tr("Look", "Görünüm"), tr(cur.nameEn, cur.nameTr)) { pickLook = true }
        }
    }
    if (pickLook) LauncherLookDialog(openHome = !fromLauncher && LocalDesktopWin.current == null) { pickLook = false }
    if (pickHome) HomeAppsDialog { pickHome = false }
    if (pickPack) IconPackPicker(LauncherPrefs.iconPack, onPick = { LauncherPrefs.iconPack = it; save(); pickPack = false }, onDismiss = { pickPack = false })
    if (pickWidget) WidgetPickDialog(onPick = { adGate { addWidget(it) } }, onDismiss = { pickWidget = false })
    if (showNews) NewsDialog { showNews = false }
    if (showWinX) WinXEditor { showWinX = false }
    if (pickLinuxWall) LinuxWallDialog(cur.id, onDismiss = { pickLinuxWall = false }) { i -> LauncherPrefs.setWallIndex(cur.id, i); save(); pickLinuxWall = false }
    if (pickWall) com.umutk.pulse.features.WallPickDialog(cur.id, LauncherPrefs.wallIndex(cur.id), onDismiss = { pickWall = false }, onPickFile = { f -> LauncherPrefs.wallFile = f.path; save(); pickWall = false }) { i ->
        LauncherPrefs.setWallIndex(cur.id, i); save(); pickWall = false
    }
    if (pickGesture != 0) {
        val cur = when (pickGesture) { 1 -> LauncherPrefs.gDouble; 2 -> LauncherPrefs.gUp; 4 -> LauncherPrefs.gPinchIn; 5 -> LauncherPrefs.gPinchOut; 6 -> LauncherPrefs.gDualUp; 7 -> LauncherPrefs.gDualDown; 8 -> LauncherPrefs.gDualLeft; 9 -> LauncherPrefs.gDualRight; in 20..40 -> gxAction(GX_GESTURES[pickGesture - 20][0]); else -> LauncherPrefs.gDown }
        PickDialog(when (pickGesture) { 1 -> tr("Double tap", "Çift dokunuş"); 2 -> tr("Swipe up", "Yukarı kaydır"); 4 -> tr("Pinch in", "Kıstır"); 5 -> tr("Pinch out", "Aç"); 6 -> tr("Two fingers up", "İki parmakla yukarı"); 7 -> tr("Two fingers down", "İki parmakla aşağı"); 8 -> tr("Two fingers left", "İki parmakla sola"); 9 -> tr("Two fingers right", "İki parmakla sağa"); in 20..40 -> GX_GESTURES[pickGesture - 20].let { tr(it[1], it[2]) }; else -> tr("Swipe down", "Aşağı kaydır") },
            GESTURE_ACTIONS.map { tr(it.second, it.third) to (it.first == cur) }, onDismiss = { pickGesture = 0 },
            extra = { Text(tr("The lock, the notifications, the quick settings, the recents and the power menu need Pulse's accessibility service", "Kilit, bildirimler, hızlı ayarlar, son uygulamalar ve güç menüsü için Pulse'un erişilebilirlik hizmeti gerekir"), color = T.sub, fontSize = 12.sp) }) { i ->
            val k = GESTURE_ACTIONS[i].first
            when (pickGesture) { 1 -> LauncherPrefs.gDouble = k; 2 -> LauncherPrefs.gUp = k; 4 -> LauncherPrefs.gPinchIn = k; 5 -> LauncherPrefs.gPinchOut = k; 6 -> LauncherPrefs.gDualUp = k; 7 -> LauncherPrefs.gDualDown = k; 8 -> LauncherPrefs.gDualLeft = k; 9 -> LauncherPrefs.gDualRight = k; in 20..40 -> LauncherPrefs.gx = LauncherPrefs.gx + (GX_GESTURES[pickGesture - 20][0] to k); else -> LauncherPrefs.gDown = k }
            save(); pickGesture = 0
        }
    }
    if (pickSort) PickDialog(tr("Sort", "Sıralama"),
        SORTS.map { sortLabel(it) to (it == LauncherPrefs.sort) },
        onDismiss = { pickSort = false },
        extra = { Text(tr("Last opened records each launch on this phone only", "Son açılan, açılışları yalnız bu telefonda kaydeder"), color = T.sub, fontSize = 12.sp) }) { i ->
        LauncherPrefs.sort = SORTS[i]; save(); pickSort = false
    }
    if (pickDock) AppCheckDialog(tr("Dock", "Dok"), LauncherPrefs.dock, LauncherPrefs.dockCount, onDismiss = { pickDock = false }) {
        LauncherPrefs.dock = it; save(); pickDock = false
    }
    if (pickHidden) AppCheckDialog(tr("Hidden apps", "Gizli uygulamalar"), LauncherPrefs.hidden.toList(), Int.MAX_VALUE, onDismiss = { pickHidden = false }) {
        LauncherPrefs.hidden = it.toSet(); save(); pickHidden = false
    }
    if (askReset) PDialog(tr("Reset launcher", "Ana ekranı sıfırla"),
        tr("Every launcher setting goes back to the default.", "Ana ekran ayarlarının tümü varsayılana döner."),
        tr("Reset", "Sıfırla"), onConfirm = { LauncherPrefs.reset(ctx); askReset = false }, onDismiss = { askReset = false })
}

private val SORTS = listOf("name", "installed", "opened", "category")

/** One category of the launcher settings: its colour, icon, name and what is inside. */
private class LCat(val key: String, val color: Long, val icon: String, val en: String, val trName: String, val enSub: String, val trSub: String)

private val LAUNCHER_CATS = listOf(
    LCat("look", 0xFFEA9788, "palette", "Look", "Görünüm", "Look, wallpaper", "Görünüm, duvar kağıdı"),
    LCat("home", 0xFFDAA038, "apps", "Home screen", "Ana ekran", "Grid, icons, pages, windows, orientation", "Izgara, simgeler, sayfalar, pencereler, yön"),
    LCat("dock", 0xFFB9AE20, "pin", "Dock", "Dok", "Pinned apps", "Sabitli uygulamalar"),
    LCat("apps", 0xFF47C223, "sort", "App drawer", "Uygulama çekmecesi", "Sort, columns, hidden apps, icon pack", "Sıralama, sütunlar, gizli uygulamalar, simge paketi"),
    LCat("folders", 0xFF22BFB5, "folder", "Folders", "Klasörler", "How a folder looks", "Klasörün görünümü"),
    LCat("widgets", 0xFF7BAFE9, "gridView", "Gadgets", "Gadget'lar", "Add and remove gadgets", "Gadget ekle ve kaldır"),
    LCat("desktop", 0xFFC998EE, "folder", "Desktop icons", "Masaüstü simgeleri", "Which shortcuts sit on the Windows desktops", "Windows masaüstlerindeki kısayollar"),
    LCat("feel", 0xFFEC8CC8, "palette", "Look and feel", "Görünüm ve his", "Icon shape, wallpaper effects, sounds, boot screens", "Simge şekli, duvar kağıdı efektleri, sesler, açılış ekranları"),
    LCat("gestures", 0xFFEA9788, "sensors", "Gestures and inputs", "Hareketler ve girişler", "Double tap, swipes, vibration", "Çift dokunuş, kaydırmalar, titreşim"),
    LCat("menu", 0xFFDAA038, "menu", "Context menu", "Sağ tık menüsü", "Which actions an app's menu has and their order", "Uygulama menüsündeki eylemler ve sırası"),
    LCat("badges", 0xFFB9AE20, "bell", "Notification badges", "Bildirim rozetleri", "Numbers or dots on the apps", "Uygulamalarda sayı ya da nokta"),
    LCat("screen", 0xFF47C223, "clock", "Clock and screen", "Saat ve ekran", "Clock formats, screen on, layout lock", "Saat biçimi, ekran açık kalsın, düzen kilidi"),
    LCat("backup", 0xFF22BFB5, "save", "Backup and reset", "Yedek ve sıfırlama", "Export, import, reset", "Dışa aktar, içe aktar, sıfırla"),
    LCat("system", 0xFF7BAFE9, "settings", "System", "Sistem", "Default home app", "Varsayılan ana ekran"),
)

private fun sortLabel(s: String): String = when (s) {
    "installed" -> tr("Newest installed", "En son yüklenen")
    "opened" -> tr("Last opened", "Son açılan")
    "category" -> tr("By category", "Kategoriye göre")
    else -> tr("A to Z", "A'dan Z'ye")
}

/** Every home app on the phone (launchers), to open one straight away without making it the default. */
@Composable
private fun HomeAppsDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val homes = remember {
        runCatching {
            ctx.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
                .filter { it.activityInfo.packageName != "com.android.settings" && !it.activityInfo.name.endsWith("FallbackHome") }
                .map { Triple(it.loadLabel(ctx.packageManager).toString(), android.content.ComponentName(it.activityInfo.packageName, it.activityInfo.name), it.loadIcon(ctx.packageManager)) }
                .sortedBy { it.first.lowercase() }
        }.getOrDefault(emptyList())
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(T.panel).padding(vertical = 12.dp)) {
            Text(tr("Open a launcher", "Ana ekran aç"), color = T.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            homes.forEach { (label, cn, icon) ->
                Row(Modifier.fillMaxWidth().clickable {
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setComponent(cn).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    onDismiss()
                }.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    val bmp = remember(cn) { runCatching { icon.toBitmap(96, 96).asImageBitmap() }.getOrNull() }
                    if (bmp != null) androidx.compose.foundation.Image(bmp, null, Modifier.size(32.dp)) else PIcon("apps", T.text, 28.dp)
                    Spacer(Modifier.width(14.dp))
                    Text(label, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Whether this app is the phone's home app right now. */
private fun isDefaultHome(ctx: Context): Boolean = runCatching {
    ctx.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)
        ?.activityInfo?.packageName == ctx.packageName
}.getOrDefault(false)

@Composable
internal fun ValueRow(icon: String, title: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, T.text, 22.dp)
        Spacer(Modifier.width(12.dp))
        Text(title, color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        // the title keeps the room it needs; a long value (a file path) is cut short instead of squeezing the title into one letter per line
        if (value.isNotEmpty()) Text(value, color = T.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp).widthIn(max = 140.dp))
    }
}

@Composable
private fun SwitchLine(icon: String, title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, T.text, 22.dp)
        Spacer(Modifier.width(12.dp))
        Text(title, color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        PSwitch(checked, onChange)
    }
}

/** Checklist of launchable apps; at most [max] can be ticked. [onOk] gets the ticked package names. */
@Composable
internal fun AppCheckDialog(title: String, initial: List<String>, max: Int, onDismiss: () -> Unit, onOk: (List<String>) -> Unit) {
    val ctx = LocalContext.current
    val w = LocalWindowLook.current
    var query by remember { mutableStateOf("") }
    val apps by produceState(emptyList<LaunchApp>()) {
        value = withContext(Dispatchers.IO) {
            val base = loadApps(ctx).associateBy { it.pkg }.toMutableMap()
            val pm = ctx.packageManager
            runCatching {
                pm.getInstalledApplications(PackageManager.MATCH_UNINSTALLED_PACKAGES)
                    .forEach { ai ->
                        val pkg = ai.packageName
                        if (pkg !in base) base[pkg] = LaunchApp(
                            pm.getApplicationLabel(ai).toString(),
                            pkg,
                            runCatching { ai.loadIcon(pm).toBitmap(96, 96).asImageBitmap() }.getOrNull()
                        )
                    }
            }
            base.values.sortedBy { it.label.lowercase() }
        }
    }
    val picked = remember { mutableStateListOf<String>().apply { addAll(initial) } }
    fun toggle(pkg: String) { if (pkg in picked) picked.remove(pkg) else if (picked.size < max) picked.add(pkg) }
    val shown = apps.filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) || it.pkg.contains(query.trim(), ignoreCase = true) }
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(title, color = w.text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.heightIn(max = 380.dp)) {
                PField(query, { query = it }, tr("Search apps", "Uygulama ara"), Modifier.fillMaxWidth().padding(bottom = 8.dp))
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                shown.forEach { app ->
                    val on = app.pkg in picked
                    Row(Modifier.fillMaxWidth().clickable { toggle(app.pkg) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PCheck(on, { toggle(app.pkg) }, enabled = on || picked.size < max)
                        Spacer(Modifier.width(8.dp))
                        app.icon?.let { Image(it, null, Modifier.size(32.dp).clip(RoundedCornerShape(7.dp))) }
                            ?: app.iconKey?.let { PIcon(it, w.text, 32.dp) }
                            ?: Box(Modifier.size(32.dp).clip(RoundedCornerShape(7.dp)).background(w.panel), contentAlignment = Alignment.Center) {
                                Text(app.label.take(1).uppercase(), color = w.text, fontSize = 13.sp)
                            }
                        Spacer(Modifier.width(8.dp))
                        Text(app.label, color = w.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                }
            }
        },
        confirmButton = { PButton(tr("OK", "Tamam")) { onOk(picked.toList()) } },
        dismissButton = { PButton(tr("Cancel", "İptal"), onClick = onDismiss) },
    )
}


/** A little picture of a launcher look's home screen: its wallpaper colours, its taskbar or dock, a few icons. */
@Composable
internal fun LookPicture(id: String, modifier: Modifier) {
    if (id in LINUX_LOOKS) { LinuxLookPicture(id, modifier); return }
    val bg: Brush; val bar: Color?; val tiles: List<Color>
    when {
        id == "win11" -> { bg = Brush.verticalGradient(listOf(Color(0xFF0B1A33), Color(0xFF0A2A8A), Color(0xFF1F5BFF))); bar = Color(0xCC202020); tiles = listOf(Color(0xFF0078D4), Color(0xFF8764B8)) }
        id.startsWith("win10") -> { bg = Brush.verticalGradient(listOf(Color(0xFF0A5FB4), Color(0xFF53B0F0))); bar = Color(0xFF101010); tiles = listOf(Color(0xFF0078D7), Color(0xFF00B294)) }
        id == "win7" -> { bg = Brush.verticalGradient(listOf(Color(0xFF6E9CCB), Color(0xFF2F5C8C))); bar = Color(0xFF3A6592); tiles = listOf(Color(0xFF9BC3E8), Color(0xFFFFFFFF)) }
        id == "xp" -> { bg = Brush.verticalGradient(listOf(Color(0xFF3A93FF), Color(0xFF4CA32C))); bar = Color(0xFF0831D9); tiles = listOf(Color(0xFFFFFFFF), Color(0xFFD6E6FF)) }
        id == "win95" -> { bg = SolidColor(Color(0xFF008080)); bar = Color(0xFFC0C0C0); tiles = listOf(Color(0xFFC0C0C0), Color(0xFFFFFF00)) }
        id.startsWith("winphone") -> { bg = SolidColor(Color.Black); bar = null; tiles = listOf(Color(0xFF0078D7), Color(0xFFE51400), Color(0xFF60A917), Color(0xFFF0A30A)) }
        id == "terminal" -> { bg = SolidColor(Color.Black); bar = Color(0xFF0B2A0B); tiles = listOf(Color(0xFF33FF33), Color(0xFF1F9E1F)) }
        id == "amoled" -> { bg = SolidColor(Color.Black); bar = Color(0xFF2B2B2B); tiles = listOf(Color.White, Color(0xFF777777)) }
        else -> { bg = Brush.verticalGradient(listOf(Color(0xFFF3EDF7), Color(0xFFD0BCFF))); bar = Color(0xFFE8DEF8); tiles = listOf(Color(0xFF6750A4), Color(0xFFB3A0E0)) }
    }
    Canvas(modifier.clip(RoundedCornerShape(4.dp))) {
        drawRect(bg)
        val phone = id.startsWith("winphone")
        if (phone) {
            val s = size.width / 2.3f; val g = size.width * .04f
            tiles.forEachIndexed { i, c -> drawRect(c, Offset(g + (i % 2) * (s + g), g + (i / 2) * (s + g)), Size(s, s)) }
        } else {
            tiles.forEachIndexed { i, c -> drawRect(c.copy(alpha = .9f), Offset(size.width * .1f, size.height * (.08f + i * .14f)), Size(size.width * .16f, size.width * .16f)) }
        }
        bar?.let { drawRect(it, Offset(0f, size.height * .9f), Size(size.width, size.height * .1f)) }
    }
}

/** The launcher look choice (Supernova or a Windows look): shown from Pulse's general Settings. */
@Composable
fun LauncherLookDialog(openHome: Boolean = false, onClose: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    com.umutk.pulse.WinAlert(onDismissRequest = onClose,
        title = { Text(tr("Look", "Görünüm")) },
        text = {
            // every look as a small picture of its home screen, three to a row
            // each picture has a width of its own: a share of an unmeasured dialog width (weight) made the pictures 276,000 px wide and the screen crashed
            // the width of a card comes from the dialog's measured width (a width taken from the screen made the third card of every row squeeze); capped so an unbounded width cannot blow it up
            Column(Modifier.verticalScroll(rememberScrollState())) {
                LookGroups(LauncherPrefs.look) { pick ->
                    // the look comes with its own wallpaper (Supernova's and each Windows look's are separate)
                    if (pick != LauncherPrefs.look) switchLauncherLook(ctx, pick) else PhoneWall.sync(ctx, pick)
                    // picked from its own window: the launcher opens with the new look at once
                    if (openHome) runCatching { ctx.startActivity(android.content.Intent(ctx, LauncherActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)) }
                    onClose()
                }
            }
        },
        confirmButton = { com.umutk.pulse.PButton(tr("Close", "Kapat")) { onClose() } })
}

/**
 * Every look as a small picture of its home screen, three to a row: Supernova (Material and AMOLED in one) on its own, then the Windows looks, the Linux
 * desktops and the Terminal, each in a group that folds (the group of the look in use starts open). One UI and ColorOS stay reachable from Pulse's terminal.
 */
@Composable
internal fun LookGroups(current: String, onPick: (String) -> Unit) {
    val nova = current == "material" || current == "amoled"
    val groups = listOf(
        "Windows" to listOf("win11", "win10", "win7", "winphone", "xp", "win95"),
        "Linux" to listOf("kali", "debian", "ubuntu", "linuxmint"),
        "Terminal" to listOf("terminal"),
    ).map { (name, ids) -> name to ids.mapNotNull { id -> LauncherLooks.all.firstOrNull { it.id == id } } }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        // each picture has a width of its own, from the measured width (a share of an unmeasured width once made them 276,000 px wide), capped
        val itemW = ((maxWidth - 16.dp) / 3).coerceIn(56.dp, 110.dp)
        @Composable
        fun Card(id: String, name: String, sel: Boolean, pickId: String) {
            Column(Modifier.width(itemW).clip(RoundedCornerShape(8.dp)).clickable { onPick(pickId) }
                .border(if (sel) 2.dp else 1.dp, if (sel) com.umutk.pulse.Look.accent else T.line, RoundedCornerShape(8.dp)).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                LookPicture(id, Modifier.fillMaxWidth().aspectRatio(.62f))
                Text(name, color = if (sel) T.text else T.sub, fontSize = 11.sp, maxLines = 1, fontWeight = if (sel) FontWeight.SemiBold else null, modifier = Modifier.padding(top = 3.dp))
            }
        }
        Column(Modifier.padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Card("amoled", "Supernova", nova, if (nova) current else "amoled")
            groups.forEach { (name, looks) ->
                var open by androidx.compose.runtime.saveable.rememberSaveable(name) { mutableStateOf(looks.any { it.id == current }) }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable { open = !open }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, color = T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(looks.size.toString(), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(end = 6.dp))
                    PIcon("chevron", T.sub, 18.dp, Modifier.rotate(if (open) 180f else 0f))
                }
                androidx.compose.animation.AnimatedVisibility(open) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        looks.chunked(3).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { l -> Card(l.id, tr(l.nameEn, l.nameTr), l.id == current, l.id) }
                            }
                        }
                        // twenty more distributions on these four desktops
                        if (name == "Linux") { val c = androidx.compose.ui.platform.LocalContext.current; Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).border(1.dp, T.line, RoundedCornerShape(8.dp)).clickable { openDesktopItem(c, "pulse:x:linux:mix", if (current in LINUX_LOOKS) current else "") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { PIcon("palette", com.umutk.pulse.Look.accent, 22.dp); Text("Linux Mix", color = T.text, fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp).weight(1f)); Text(LinuxMix.now()?.name ?: "20", color = T.sub, fontSize = 12.sp) } }
                    }
                }
            }
        }
    }
}

/** The "Launcher look" row of Pulse's general Settings. */
@Composable
fun LauncherLookRow() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    remember(ctx) { LauncherPrefs.load(ctx) }
    var open by remember { mutableStateOf(false) }
    val cur = LauncherLooks.byId(LauncherPrefs.look)
    ValueRow("palette", tr("Launcher look", "Ana ekran görünümü"), if (cur.id == "material" || cur.id == "amoled") "Supernova" else tr(cur.nameEn, cur.nameTr)) { open = true }
    if (open) LauncherLookDialog(openHome = true) { open = false }
}


/** A photo picked from the gallery keeps its turn (EXIF): it is turned upright and saved again, so it is never drawn on its side. */
internal fun uprightPhoto(f: java.io.File) {
    runCatching {
        val o = android.media.ExifInterface(f.path).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)
        val deg = when (o) { android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f; android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f; android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f; else -> 0f }
        val flip = o == android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL
        if (deg == 0f && !flip) return
        val b = android.graphics.BitmapFactory.decodeFile(f.path) ?: return
        val m = android.graphics.Matrix().apply { if (deg != 0f) postRotate(deg); if (flip) postScale(-1f, 1f) }
        val t = android.graphics.Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
        f.outputStream().use { t.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, it) }
    }
}
