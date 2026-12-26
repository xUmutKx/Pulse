package com.umutk.pulse.features

import androidx.compose.animation.togetherWith
import com.umutk.pulse.readUpTo
import com.umutk.pulse.ImgSrc
import com.umutk.pulse.imgDecode
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.nestedscroll.nestedScroll
import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.ImageDecoder
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.StatFs
import android.webkit.MimeTypeMap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.PaddingValues
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.text.font.FontWeight
import com.umutk.pulse.fabFill
import com.umutk.pulse.fabMark
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.umutk.pulse.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import kotlinx.coroutines.flow.first
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.alpha
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.key
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.umutk.pulse.BarMeter
import com.umutk.pulse.bevel
import com.umutk.pulse.xpCaption
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import com.umutk.pulse.FluentPaths
import com.umutk.pulse.PRadio
import com.umutk.pulse.PSwitch
import androidx.compose.foundation.shape.CircleShape
import com.umutk.pulse.PButton
import com.umutk.pulse.WinAlert
import com.umutk.pulse.ThemedMenu
import com.umutk.pulse.ThemedMenuItem
import com.umutk.pulse.files.recent.RecentScreen
import com.umutk.pulse.files.recent.RecentStore
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.Guard
import com.umutk.pulse.InfoRows
import com.umutk.pulse.Look
import com.umutk.pulse.PCard
import com.umutk.pulse.PChip
import com.umutk.pulse.PField
import com.umutk.pulse.PHead
import com.umutk.pulse.tr
import com.umutk.pulse.Opt
import com.umutk.pulse.PIcon
import com.umutk.pulse.BinIcon
import com.umutk.pulse.MoreIcon
import androidx.compose.material.icons.outlined.Description
import com.umutk.pulse.Shell
import com.umutk.pulse.files.root.RootFs
import com.umutk.pulse.T
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.text.DateFormat
import java.util.Date

/** Files cut or copied with the copy and move icons, waiting for the paste icon. */
private class Clip(val files: List<File>, val move: Boolean, val once: Boolean = false)

/** The last delete or move, kept in memory: each pair is (where the file is now, where it came from). */
private class ExUndo(val moves: List<Pair<File, File>>)

/** What the properties dialog shows; the hashes are "-" for folders and unreadable files. */
private class ExProps(val size: Long, val modified: String, val count: Int, val md5: String, val sha: String)

/** Bookmarks and recent files live in the shared "p" preferences, one path per line. */
private const val EX_MARKS = "ex_marks"
private const val EX_RECENT = "ex_recent"
private const val EX_FREQ = "ex_freq"
private const val EX_SORT_ALL = "ex_sort_all"
private const val EX_SORT_DIRS = "ex_sort_dirs"
private const val EX_VIEW_DIRS = "ex_view_dirs"

/** Set by an intent that opens a folder (Pulse chosen as the file manager): Files then opens full screen. */
object FilesLaunch {
    var full by mutableStateOf(false)
    /** An archive another app asked Pulse to open (Open with Pulse on a zip): the explorer browses it like a folder. */
    var archive by mutableStateOf<File?>(null)
    /** Set the moment such an archive is on its way in (a content:// copy can take a second): the Home page switches to Browse at once instead of flashing first. */
    var opening by mutableStateOf(false)
    /** Any other file another app asked Files to open (XML, JSON): it opens in Files' own viewer. */
    var file by mutableStateOf<File?>(null)
    /** A Files page an intent asks for (the low-space notification: "cleanup"). */
    var tool by mutableStateOf<String?>(null)
}

/** When set, tapping a file hands it to this callback instead of opening it (the Office "Open file" picker). */
val LocalFilePick = androidx.compose.runtime.staticCompositionLocalOf<((File) -> Unit)?> { null }
/** The picker of an app that takes several files: the selection is handed back in one go with the check at the top. */
val LocalFilePickMany = androidx.compose.runtime.staticCompositionLocalOf<((List<File>) -> Unit)?> { null }
/** True when Files is open as another app's file picker: any file can be picked, not only documents. */
val LocalPickAny = androidx.compose.runtime.staticCompositionLocalOf { false }
/** The kind of file the asking app wants (all pictures, a PDF ...), or null for any: the other files are greyed out and cannot be picked. */
val LocalPickMime = androidx.compose.runtime.staticCompositionLocalOf<String?> { null }

/** Whether [f] is of the kind [mime] asks for (any-type and null take everything; a family such as image takes all its members). */
/** [mime] is one type, or several joined by commas (an app that asks for pptx and ppt, for example); a file matches when it fits any of them. */
fun pickMatches(mime: String?, f: File): Boolean {
    if (mime.isNullOrBlank() || f.isDirectory) return true
    val types = mime.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    if (types.isEmpty() || types.any { it == "*/*" }) return true
    // "any binary" takes every file: installers (SAI, …) ask for it and then could not pick an APK, whose own type is the package-archive one
    if (types.any { it.equals("application/octet-stream", true) || it.equals("application/*", true) }) return true
    val ext = f.extension.lowercase()
    // app bundles (XAPK, APKS, APKM) have no system type: they count as APKs and as zip files, which they are
    if (ext in setOf("apk", "xapk", "apks", "apkm") && types.any { t -> t.equals("application/vnd.android.package-archive", true) || t.equals("application/zip", true) || t.equals("application/x-zip-compressed", true) }) return true
    val m = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: return false
    return types.any { t -> if (t.endsWith("/*")) m.startsWith(t.dropLast(1)) else m.equals(t, true) }
}

/** The side page for files and the tools that read them: the explorer, the folder tree, file types, cache cleaning and root. Full screen (Settings > Functions) puts it in its own window with the look's caption buttons. */
@Composable
fun FilesPage() {
    // the Files look override belongs to the standalone Files app; inside Pulse the page follows the global look
    // the picker other apps open (FilePickActivity) is Pulse Files too: the same Files look
    val fl = LocalContext.current.let { c -> if (c is com.umutk.pulse.FilesActivity || c is com.umutk.pulse.FilePickActivity) filesLook() else null }
    FilesPrefs.load(LocalContext.current)
    // The file manager's own look: T reads Look.current (= Look.resolved ?: Look.theme, a global), so the chosen look is swapped into Look.resolved
    // while this page is on screen (the same trick LookHost uses for the Material look) and the old value is put back when it leaves.
    // Look.theme is read so a change of the app look re-runs this after LookHost has reset resolved. Pulse's own chrome may briefly share the look.
    @Suppress("UNUSED_EXPRESSION") Look.theme
    val saved = remember { Look.resolved }
    Look.resolved = fl ?: saved
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { Look.resolved = saved } }
    if (fl == null) FilesPageInner() else androidx.compose.runtime.CompositionLocalProvider(LocalWindowLook provides fl,
        // Windows 11 wears the coloured Fluent pictures, every other look its own plain line icons
        com.umutk.pulse.LocalIconStyleOverride provides (if (fl.id == "win11" && FilesLook.colourIcons) "colour" else "line"),
        com.umutk.pulse.LocalFluentIcons provides (fl.id == "win11" && FilesLook.colourIcons)) { FilesPageInner() }
}

@Composable
private fun FilesPageInner() {
    val ctx = LocalContext.current
    val standalone = ctx is com.umutk.pulse.FilesActivity
    // the standalone Files app starts on its home page (storage, recent, types); inside Pulse the explorer opens at once
    // an archive is already on its way in (set the moment the intent arrives, before the content:// copy that can take a second): skip the home flash
    val picking = ctx is com.umutk.pulse.FilePickActivity
    var tab by rememberSaveable { mutableStateOf(if (picking || (standalone && !FilesPrefs.startBrowse && !FilesLaunch.opening)) "home" else "files") }
    // a picker left for over a minute comes back on its home page (types and Recent), not in the folder it was left in
    LaunchedEffect(com.umutk.pulse.files.home.FilesHomeNav.pickHome) { if (com.umutk.pulse.files.home.FilesHomeNav.pickHome) { com.umutk.pulse.files.home.FilesHomeNav.pickHome = false; if (picking) tab = "home" } }
    val top = remember { Environment.getExternalStorageDirectory() }
    // a tool opened from the Files home (Storage analyze, file types...) or from More goes back where it was opened, not to Browse
    var toolFrom by rememberSaveable { mutableStateOf("") }
    val back: () -> Unit = { tab = toolFrom.ifEmpty { "files" }; toolFrom = "" }
    // the tab back steps are registered inside [body] (below): the full-screen window is a Dialog, and a back handler outside it never saw the
    // back press, so the Dialog closed and the whole app shut (a type opened from Home, then back)
    val tabBack: @Composable () -> Unit = {
        // Back from any other tab of the standalone app goes to the home page first
        // (a tool tab also registers with the shared back arrow at the top of the window, which used to close the app from a type list)
        com.umutk.pulse.InnerBackStep(standalone && tab != "home" && tab != "files") { if (tab in setOf("tree", "types", "cache", "apps", "hidden", "connect", "grew", "photos", "dual", "leftovers") && toolFrom.isNotEmpty()) back() else tab = "home" }
        androidx.activity.compose.BackHandler(enabled = (standalone || picking) && tab == "files") { tab = "home" }
        androidx.activity.compose.BackHandler(enabled = picking && tab in setOf("types", "apps", "hidden")) { tab = "home" }
        // a tool page (Folder sizes, File types, Clean cache, Apps) always steps back to the page it was opened from, never out of the app
        androidx.activity.compose.BackHandler(enabled = !standalone && tab in setOf("tree", "types", "cache", "apps", "grew", "photos", "dual", "leftovers")) { back() }
    }
    // the full-screen window is the standalone app's; embedded in Pulse the page stays a page
    // the picker other apps open is always the full window (it opened half-way, and back left it half-closed)
    val picker = ctx as? com.umutk.pulse.FilePickActivity
    var full by rememberSaveable { mutableStateOf((standalone && (Opt.filesFull || FilesLaunch.full)) || picker != null) }
    LaunchedEffect(FilesLaunch.full) { if (FilesLaunch.full && standalone) { full = true; FilesLaunch.full = false } }
    // an archive opened from another app shows in the browser at once, not on the home page
    // it goes the way a file tapped on the home page goes (that way opens the archive inside the browser): the browser tab, and the file handed over as the pending one
    LaunchedEffect(FilesLaunch.archive) {
        val a = FilesLaunch.archive
        if (a != null && standalone) { FilesLaunch.archive = null; FilesLaunch.opening = false; com.umutk.pulse.files.home.FilesHomeNav.pendingFile = a; ExNav.lastHere = a.parentFile?.path ?: ExNav.lastHere; tab = "files" }
    }
    LaunchedEffect(FilesLaunch.file) {
        val a = FilesLaunch.file
        if (a != null) { FilesLaunch.file = null; FilesLaunch.opening = false; com.umutk.pulse.files.home.FilesHomeNav.pendingFile = a; ExNav.lastHere = a.parentFile?.path ?: ExNav.lastHere; tab = "files" }
    }
    // the low-space notification opens the cleanup page
    LaunchedEffect(FilesLaunch.tool) { FilesLaunch.tool?.let { FilesLaunch.tool = null; tab = it } }
    var windowed by rememberSaveable { mutableStateOf(false) }
    var settings by rememberSaveable { mutableStateOf(false) }
    val openTool = com.umutk.pulse.LocalOpenTool.current
    val wl = LocalWindowLook.current
    val glassId = wl.id == "win11" && FilesPrefs.glass
    if (standalone) androidx.compose.runtime.SideEffect { (ctx as com.umutk.pulse.FilesActivity).setGlass(glassId) }
    // the volume keys walk the bottom tabs round: Home, Browse, Search, More (Search is the Browse page with its search field open)
    if (standalone) {
        var pos by remember { mutableStateOf(0) }
        var seen by remember { mutableStateOf(com.umutk.pulse.files.home.FilesHomeNav.tabKick) }
        LaunchedEffect(tab) { pos = when (tab) { "home" -> 0; "files" -> if (pos == 2) 2 else 1; "share" -> pos; else -> 3 } }
        LaunchedEffect(com.umutk.pulse.files.home.FilesHomeNav.tabKick) {
            if (com.umutk.pulse.files.home.FilesHomeNav.tabKick == seen) return@LaunchedEffect
            seen = com.umutk.pulse.files.home.FilesHomeNav.tabKick
            pos = ((pos + com.umutk.pulse.files.home.FilesHomeNav.tabDelta) % 4 + 4) % 4
            when (pos) {
                0 -> tab = "home"
                1 -> tab = "files"
                2 -> { com.umutk.pulse.files.home.FilesHomeNav.openFsPage = true; tab = "files" }
                else -> tab = "more"
            }
        }
    }
    // a tab change (Folder sizes, File types, …) puts the keyboard away: it stayed open over the new page from the search field it was opened beside
    val kbd = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusMgr = androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(tab) { if (tab != "files") { focusMgr.clearFocus(true); kbd?.hide() } }
    val homePick = LocalFilePick.current
    val homeMime = LocalPickMime.current
    val body: @Composable () -> Unit = { com.umutk.pulse.LookFade(FilesLook.theme) {
        tabBack()
        // full screen is a Dialog that covers the app, so the settings screen opens inside it (the app's sub screen would sit behind)
        androidx.compose.runtime.CompositionLocalProvider(com.umutk.pulse.LocalOpenTool provides { id -> if (full && id == "files_settings") settings = true else if (id == "recycle" && (standalone || full)) { settings = false; tab = "bin" } else openTool(id) }) {
        // Material / AMOLED in the dark: the page is pure black (#000000), never a dark grey
        val pageBg = if (wl.material && wl.dark) Color.Black else wl.bg
        if (settings && full) {
            androidx.activity.compose.BackHandler { settings = false }
            // the settings page wears the Files look's own page colour (it had none, so the app's window colour showed under the look's text in the other looks)
            Column(Modifier.fillMaxSize().background(if (wl.glassA < 1f && glassId) wl.bg.copy(alpha = wl.glassA) else pageBg.copy(alpha = 1f)).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides wl.text) { FilesSettings() }
            }
        } else {
        // sideways (a phone on its side) the bar floats: one round button at the bottom right, a small bar when opened, so the list keeps the whole height
        val navFloat = standalone && androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE &&
            com.umutk.pulse.files.home.FilesNavPrefs.floating(ctx)
        androidx.compose.runtime.SideEffect { com.umutk.pulse.files.home.FilesNavPrefs.floatingNow = navFloat }
        Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().then(if (standalone && glassId) Modifier.background(wl.bg.copy(alpha = wl.glassA)) else if (standalone || picker != null) Modifier.background(pageBg) else Modifier)) {
            com.umutk.pulse.StorageAccessCard()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                // a light fade and lift between the tabs: only the new tab is composed (the old cross-fade kept both heavy pages alive and stuttered),
                // drawn on the GPU layer without an offscreen copy; Settings > Animations off shows the tab at once
                val tb = tab
                val tabIn = remember { androidx.compose.animation.core.Animatable(1f) }
                LaunchedEffect(tb) { if (FilesAnim.on(ctx)) { tabIn.snapTo(0f); tabIn.animateTo(1f, androidx.compose.animation.core.tween(160, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) } else tabIn.snapTo(1f) }
                Box(Modifier.fillMaxSize().graphicsLayer {
                    val v = tabIn.value
                    alpha = .4f + .6f * v; translationY = (1f - v) * 10.dp.toPx()
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                }) {
                when (tb) {
                    "home" -> {
                        val ot = com.umutk.pulse.LocalOpenTool.current
                        com.umutk.pulse.files.home.FilesHome(onTab = { if (it != "files") toolFrom = "home"; tab = it },
                            onOpenDir = { d -> ExNav.lastHere = d; tab = "files" },
                            onOpenFile = { f -> val fp = homePick; if (fp != null) { if (pickMatches(homeMime, f)) fp(f) } else { com.umutk.pulse.files.recent.RecentStore.add(ctx, f.path); if (isArchiveFile(f) || f.extension.equals("apk", true) || f.extension.lowercase() !in EX_VIDEO && f.extension.lowercase() !in com.umutk.pulse.IMG_EXTS) { ExNav.lastHere = f.parentFile?.path ?: ExNav.lastHere; com.umutk.pulse.files.home.FilesHomeNav.pendingFile = f; tab = "files" } else com.umutk.pulse.files.home.openFileWithSystem(ctx, f) } },
                            onSettings = { ot("files_settings") })
                    }
                    "files" -> if (FilesLaunch.opening && FilesLaunch.archive == null && FilesLaunch.file == null) com.umutk.pulse.Center(tr("Opening…", "Açılıyor…"))
                        else ExplorerTab(full || !standalone, { if (it in setOf("tree", "types", "cache", "photos", "dual", "grew", "leftovers")) toolFrom = "files"; tab = it }) { full = !full }
                    "more" -> com.umutk.pulse.files.home.FilesMorePage(onTab = { if (it != "files") toolFrom = "more"; tab = it })
                    "tree" -> FolderTreeScreen(top, back)
                    "types" -> TypeBreakdownScreen(top, back)
                    "cache" -> { androidx.activity.compose.BackHandler { back() }; CacheCleanerScreen(back) }
                    "leftovers" -> { androidx.activity.compose.BackHandler { back() }; CacheCleanerScreen(back, startTab = 1) }
                    "grew" -> GrowthScreen(top, back) { d -> openTreeAt(d); tab = "tree" }
                    "photos" -> PhotoFinderScreen(top, back)
                    "dual" -> DualPaneScreen(top, back)
                    "cleanup" -> { val ot = com.umutk.pulse.LocalOpenTool.current; com.umutk.pulse.files.home.FilesCleanupScreen(top, back) { t -> if (t == "cache" || t == "photos" || t == "leftovers") tab = t else ot(t) } }
                    "apps" -> InstalledAppsScreen(back)
                    "hidden" -> com.umutk.pulse.files.home.HiddenFilesScreen(top, back, onOpenDir = { d -> com.umutk.pulse.files.home.FilesHomeNav.pendingDir = d; ExNav.lastHere = d; tab = "files" },
                        onOpenFile = { f -> com.umutk.pulse.files.home.FilesHomeNav.pendingFile = f; ExNav.lastHere = f.parentFile?.path; tab = "files" })
                    // the bin inside Files itself (opened as a Pulse tool it showed a black screen in the Files app)
                    "bin" -> { androidx.activity.compose.BackHandler { back() }; RecycleBinPage() }
                    "share" -> com.umutk.pulse.files.home.FilesSharePage(onBack = { tab = "files" })
                    "connect" -> com.umutk.pulse.files.remote.RemotePage(onBack = back)
                    else -> ExplorerTab(full || !standalone, { if (it in setOf("tree", "types", "cache", "photos", "dual", "grew", "leftovers")) toolFrom = "files"; tab = it }) { full = !full }
                }
                }
            }
            if (standalone && !navFloat) {
                com.umutk.pulse.files.home.FilesNavBar(tab, { tab = it }) { tab = "share" }
            }
        }
        if (navFloat) com.umutk.pulse.files.home.FilesFloatingNav(tab, { tab = it }, { tab = "share" }, Modifier.align(Alignment.BottomEnd))
        }
        }
        }
    } }
    if (!full) { ExOpenAnim { body() }; return }
    // close leaves the page (Pulse Files: finishes the activity), minimise sends the task to the back (embedded: gives the window back to the app),
    // maximise toggles between the full-screen window and an inset, rounded one
    val close: () -> Unit = { if (picker != null) picker.cancel() else if (standalone) (ctx as android.app.Activity).finish() else { full = false; com.umutk.pulse.widgets.WidgetOpen.page = Opt.startPage } }
    val minimise: () -> Unit = { if (picker != null) picker.cancel() else if (standalone) (ctx as android.app.Activity).moveTaskToBack(true) else { full = false } }
    val w = LocalWindowLook.current
    val classic = w.tabs && w.title != null
    val ink = if (classic) w.titleText else w.text
    // Windows 11, 10 and 7: the surfaces are see-through and the window blurs what is behind it (the backdrop / wallpaper), like Mica / Aero
    val glass = glassId
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.SideEffect {
            val win = (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window ?: return@SideEffect
            win.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            if (android.os.Build.VERSION.SDK_INT >= 31) com.umutk.pulse.safeBlur(win, if (glass && ctx.getSystemService(android.view.WindowManager::class.java).isCrossWindowBlurEnabled) 40 else 0)
        }
        val shape = if (windowed) RoundedCornerShape(if (w.tabs) w.radius else if (w.material) 20.dp else 12.dp) else RoundedCornerShape(0.dp)
        ExOpenAnim {
        Column(Modifier.fillMaxSize().then(if (windowed) Modifier.padding(horizontal = 14.dp, vertical = 30.dp) else Modifier).clip(shape)
            .background(if (glass) w.bg.copy(alpha = if (FilesPrefs.glassAmt >= 0) 1f - FilesPrefs.glassAmt / 100f else w.glassA) else if (w.material && w.dark) Color.Black else w.bg).statusBarsPadding().navigationBarsPadding()
            .then(if (w.id == "win95") Modifier.bevel(true) else Modifier)) {
            // Material and AMOLED standalone have no window buttons on this strip: it is left out, so the content starts at the top (it was an empty band)
            if (!(standalone && w.material && !windowed)) Row(Modifier.fillMaxWidth().height(if (w.id == "win95") 22.dp else 34.dp)
                .then(if (classic) Modifier.background(w.title!!) else if (w.material) Modifier.background(if (glass) w.panel.copy(alpha = .4f) else w.panel) else Modifier)
                .padding(start = 10.dp, end = if (classic) 3.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
                if (standalone) Spacer(Modifier.weight(1f)) else Text("Files", Modifier.weight(1f), color = ink, fontSize = 12.sp, fontWeight = if (classic) androidx.compose.ui.text.font.FontWeight.Bold else null)
                if (picker != null) PickConfirm.action?.let { a -> Box(Modifier.size(44.dp, 34.dp).clickable { a() }, contentAlignment = Alignment.Center) { ExIcon("check", Look.accent, 24.dp) } }
                ExCaption(w, ink, minimise, { windowed = !windowed }, close, showMin = !standalone && picker == null, showMax = picker == null)
            }
            Box(Modifier.weight(1f).fillMaxWidth()) { body() }
        }
        }
    }
}

/** Files' animations switch (Files settings): off, tabs and folders appear at once. */
object FilesAnim {
    @Volatile private var cached: Boolean? = null
    fun on(c: android.content.Context): Boolean = cached ?: com.umutk.pulse.filesPrefs(c).getBoolean("anim", true).also { cached = it }
    fun set(c: android.content.Context, v: Boolean) { cached = v; com.umutk.pulse.filesPrefs(c).edit().putBoolean("anim", v).apply() }
}

/** Opening animation: grows from the centre while fading in (95 and XP only zoom, quicker; Opt.authentic off keeps the one soft zoom for every look). */
@Composable
private fun ExOpenAnim(content: @Composable () -> Unit) {
    // the standalone Files app (launcher entry) opens without the zoom; only the window inside Pulse animates
    if (LocalContext.current is com.umutk.pulse.FilesActivity || !FilesAnim.on(LocalContext.current)) { content(); return }
    val id = T.id
    val retro = Opt.authentic && (id == "win95" || id == "xp")
    val p = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) { p.animateTo(1f, androidx.compose.animation.core.tween(if (retro) 140 else 260, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
    Box(Modifier.fillMaxSize().graphicsLayer {
        val sc = (if (retro) .85f else .92f) + (if (retro) .15f else .08f) * p.value
        scaleX = sc; scaleY = sc; alpha = if (retro) 1f else p.value
    }) { content() }
}

/** Minimise, maximise and close in the look's style: 95 bevelled, XP glossy squares, 7 glass, 10 and 11 flat, Material round. */
@Composable
private fun ExCaption(w: com.umutk.pulse.PTheme, ink: Color, onMin: () -> Unit, onMax: () -> Unit, onClose: () -> Unit, showMin: Boolean = true, showMax: Boolean = true) {
    val id = w.id
    val ks = (0..2).filter { (it != 0 || showMin) && (it != 1 || showMax) }
    // kind 0 minimise, 1 maximise, 2 close
    @Composable
    fun cap(kind: Int, size: androidx.compose.ui.unit.DpSize, deco: Modifier, glyph: Color, onClick: () -> Unit) {
        Box(Modifier.size(size).then(deco).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
            if (id == "xp") return@Box
            Canvas(Modifier.size(if (id == "win95") 8.dp else 10.dp)) {
                val st = if (id == "win95") 1.5.dp.toPx() else 1.dp.toPx(); val a = this.size.width
                when (kind) {
                    0 -> drawLine(glyph, Offset(0f, a * .85f), Offset(a, a * .85f), st)
                    1 -> drawRect(glyph, Offset(st / 2, st / 2), androidx.compose.ui.geometry.Size(a - st, a - st), style = androidx.compose.ui.graphics.drawscope.Stroke(st))
                    else -> { drawLine(glyph, Offset(0f, 0f), Offset(a, a), st); drawLine(glyph, Offset(a, 0f), Offset(0f, a), st) }
                }
            }
        }
    }
    val acts = listOf(onMin, onMax, onClose)
    when (id) {
        "win95" -> Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { ks.forEach { k ->
            if (k == 2) Spacer(Modifier.width(2.dp))
            cap(k, androidx.compose.ui.unit.DpSize(16.dp, 14.dp), Modifier.background(Color(0xFFC0C0C0)).bevel(true), Color.Black, acts[k]) } }
        "xp" -> Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { ks.forEach { k ->
            cap(k, androidx.compose.ui.unit.DpSize(21.dp, 21.dp), Modifier.drawBehind { xpCaption(k == 2, k == 1) }, Color.Transparent, acts[k]) } }
        "win7" -> Row(Modifier.offset(y = (-3).dp)) { ks.forEach { k ->
            val shape = RoundedCornerShape(bottomStart = if (k == 0) 4.dp else 0.dp, bottomEnd = if (k == 2) 4.dp else 0.dp)
            cap(k, androidx.compose.ui.unit.DpSize(if (k == 2) 44.dp else 27.dp, 19.dp),
                Modifier.clip(shape).background(if (k == 2) Brush.verticalGradient(listOf(Color(0xFFE9A394), Color(0xFFC9442B))) else Brush.verticalGradient(listOf(Color(0xFFDCE8F6), Color(0xFF9DBBDD)))).border(1.dp, Color(0xFF3A4A5E), shape),
                if (k == 2) Color.White else Color(0xFF1B2B45), acts[k]) } }
        "win10", "win11" -> Row { ks.forEach { k ->
            cap(k, androidx.compose.ui.unit.DpSize(46.dp, 34.dp), Modifier, ink, acts[k]) } }
        // Material, AMOLED, One UI, ColorOS: one minimise button (two arrows pointing at each other); every other look gets the three flat buttons
        else -> if (!w.material) Row { ks.forEach { k -> cap(k, androidx.compose.ui.unit.DpSize(46.dp, 34.dp), Modifier, ink, acts[k]) } }
        else if (showMin) Box(Modifier.padding(end = 4.dp).size(36.dp, 34.dp).clip(androidx.compose.foundation.shape.CircleShape).clickable(onClick = onMin), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.CloseFullscreen, null, Modifier.size(20.dp), ink)
        }
    }
}

/** The picker's send check, shown in the window's caption (where maximise was) while files are selected. */
object PickConfirm { var action by mutableStateOf<(() -> Unit)?>(null) }

/** Result of a cut out of an archive: the top-level files now in the clipboard folder (null when nothing was cut) and the reason it failed ("" on success). */
private class CutResult(val tops: List<File>?, val reason: String)

/** The file manager on shared storage: browse, search, select, sort, open, share, zip, bookmarks, properties, finders and undo. */
@OptIn(ExperimentalFoundationApi::class)
@Composable

private fun ExplorerTab(full: Boolean, onTab: (String) -> Unit, onToggleFull: () -> Unit) {
    val ctx = LocalContext.current
    val standalone = ctx is com.umutk.pulse.FilesActivity
    val scope = rememberCoroutineScope()
    val top = remember { Environment.getExternalStorageDirectory() }
    FilesPrefs.load(ctx)
    FilesLock.load(ctx)
    remember { FilesKeep.init(ctx) }
    var here by rememberSaveable { mutableStateOf((ExNav.lastHere ?: FilesPrefs.lastDir.takeIf { it.isNotEmpty() && FilesPrefs.start.isEmpty() })?.takeIf { File(it).isDirectory && it.startsWith(top.path) } ?: FilesPrefs.start.takeIf { it.isNotEmpty() && File(it).isDirectory } ?: top.path) }
    // the open folders: the one on screen is always the current tab's folder
    val tabsOn = remember { StorageCare.on(ctx, StorageCare.TABS) }
    var folderTabs by remember { mutableStateOf(if (tabsOn) FolderTabs.read(ctx) else emptyList()) }
    var tabAt by remember { mutableIntStateOf(if (tabsOn) FolderTabs.index(ctx).coerceIn(0, (folderTabs.size - 1).coerceAtLeast(0)) else 0) }
    LaunchedEffect(here, tabAt) {
        if (!tabsOn) return@LaunchedEffect
        folderTabs = if (folderTabs.isEmpty()) listOf(here) else folderTabs.toMutableList().also { it[tabAt.coerceIn(0, it.lastIndex)] = here }
        FolderTabs.write(ctx, folderTabs, tabAt)
    }
    var verify by remember { mutableStateOf<Pair<File, File?>?>(null) }
    var chmodOf by remember { mutableStateOf<File?>(null) }
    LaunchedEffect(here) { ExNav.lastHere = here; if (standalone) { FilesPrefs.lastDir = here; com.umutk.pulse.filesPrefs(ctx).edit().putString("ex_last_dir", here).apply() }; if (standalone && here != top.path) com.umutk.pulse.files.home.RecentDirs.add(ctx, here) }
    var clip by remember { mutableStateOf<Clip?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    // a file or folder just made here: its row glows in the accent for a few seconds so the eye finds it at once
    var fresh by remember { mutableStateOf<String?>(null) }
    val freshGlow = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(fresh) {
        if (fresh == null) return@LaunchedEffect
        repeat(3) { freshGlow.animateTo(.38f, androidx.compose.animation.core.tween(380)); freshGlow.animateTo(.12f, androidx.compose.animation.core.tween(520)) }
        freshGlow.animateTo(0f, androidx.compose.animation.core.tween(600)); fresh = null
    }
    var dialog by remember { mutableStateOf<Pair<String, File>?>(null) }
    var apkAsk by remember { mutableStateOf<File?>(null) }
    // the hide choices of one file (Pulse only, galleries, every app) and the locked folder to move a file into
    var hideAsk by remember { mutableStateOf<File?>(null) }
    var lockPick by remember { mutableStateOf<File?>(null) }
    // a file whose type nobody knows: asked how to open it
    var openAsAsk by remember { mutableStateOf<File?>(null) }
    var saveAsFile by remember { mutableStateOf<File?>(null) }
    var name by remember { mutableStateOf("") }
    // several picked: one box renames them all (a new name with numbers, and/or a word found and replaced in each name)
    var bulkRen by remember { mutableStateOf<List<File>?>(null) }
    var newExt by remember { mutableStateOf("docx") }
    val filePick = LocalFilePick.current
    val filePickMany = LocalFilePickMany.current
    val pickAny = LocalPickAny.current
    val pickMime = LocalPickMime.current
    var note by remember { mutableStateOf("") }
    // a message of an operation goes by itself after five seconds (one that stays, a finished or a stuck job, covered the list)
    androidx.compose.runtime.LaunchedEffect(note) { if (note.isNotEmpty()) { kotlinx.coroutines.delay(5000); note = "" } }
    var viewing by remember { mutableStateOf<File?>(null) }
    var propsOf by remember { mutableStateOf<File?>(null) }
    var finder by remember { mutableStateOf<String?>(null) }
    var sel by remember { mutableStateOf(setOf<String>()) }
    var query by rememberSaveable { mutableStateOf("") }
    // sort: one order for every folder, unless a folder has its own (folderSort); both are kept on the phone
    var sortAll by remember { mutableStateOf(exReadInt(ctx, EX_SORT_ALL, 0)) }  // not saveable: the settings screen can change it
    // type filter: remembered for all folders or just this one ("all" = none; "ext:a,b" = custom extensions)
    var filtAll by remember { mutableStateOf(com.umutk.pulse.filesPrefs(ctx).getString("ex_filt_all", "all") ?: "all") }
    var filtDir by remember { mutableStateOf(exRead(ctx, "ex_filt_dir").associate { it.substringBeforeLast('|') to it.substringAfterLast('|') }) }
    var folderSort by remember { mutableStateOf(exReadSortMap(ctx)) }
    // the view: a folder's own choice when it has one, else the global list / grid, and the detailed list when that is picked
    var viewDir by remember { mutableStateOf(exReadViewMap(ctx)) }
    var viewMenu by remember { mutableStateOf(false) }
    var detailAll by remember { mutableStateOf(exReadInt(ctx, "ex_detail", 0) == 1) }
    val viewOwn = viewDir[here]
    // the item count of the folders in this folder: its own setting when it has one, else the Settings switch
    var countDir by remember { mutableStateOf(exReadCountMap(ctx)) }
    val countOwn = countDir[here]
    // a folder whose rows show the name only (no size, date or count under it)
    var namesDir by remember { mutableStateOf(exReadNamesSet(ctx)) }
    val namesOnly = here in namesDir
    val countNow = countOwn?.let { it == 1 } ?: FilesPrefs.infoCount
    val viewNow = viewOwn ?: if (FilesPrefs.grid) 1 else if (detailAll) 2 else 0
    val gridNow = viewNow == 1
    val detailNow = viewNow == 2
    var drawer by remember { mutableStateOf(false) }
    // not saved: leaving the Files page for another and coming back finds the search closed
    var searchOpen by remember { mutableStateOf(false) }
    // the bottom bar's Search opens the search field
    LaunchedEffect(com.umutk.pulse.files.home.FilesHomeNav.openSearch) { if (com.umutk.pulse.files.home.FilesHomeNav.openSearch) { searchOpen = true; com.umutk.pulse.files.home.FilesHomeNav.openSearch = false } }
    var freq by remember { mutableStateOf(exRead(ctx, EX_FREQ)) }
    var sortMenu by remember { mutableStateOf(false) }
    var menuOf by remember { mutableStateOf<File?>(null) }
    var about by remember { mutableStateOf(false) }
    val openToolFn = com.umutk.pulse.LocalOpenTool.current
    var archiveOf by remember { mutableStateOf<File?>(null) }
    var arc by remember { mutableStateOf<ArcReq?>(null) }
    var archiveList by remember { mutableStateOf<List<Pair<String, Long>>?>(null) }
    // an archive opened like a folder: the file and the folder inside it ("" = its root, "a/b/")
    var arcFile by remember { mutableStateOf<File?>(null) }
    var arcCwd by remember { mutableStateOf("") }
    // entries picked inside an open archive (their paths); copy or extract takes them out
    var arcSel by remember { mutableStateOf(emptySet<String>()) }
    // the row of the open archive whose three-dot menu is showing
    var arcMenu by remember { mutableStateOf<String?>(null) }
    var arcInfo by remember { mutableStateOf<String?>(null) }
    // an HTML page shown in the app
    var htmlView by remember { mutableStateOf<File?>(null) }
    var vcfView by remember { mutableStateOf<File?>(null) }
    var binView by remember { mutableStateOf<File?>(null) }
    var imgView by remember { mutableStateOf<File?>(null) }
    var hitSel by remember { mutableStateOf(emptySet<String>()) }
    // the code editor (extras/code): a code file opens in it, and any text file can be opened in it from its menu
    var codeView by remember { mutableStateOf<File?>(null) }
    // a JSON or XML file (Android binary XML and binary plists too) in the tree / text viewer
    var treeView by remember { mutableStateOf<Pair<File, String>?>(null) }
    var moreView by remember { mutableStateOf<Pair<File, String>?>(null) }
    var lrcView by remember { mutableStateOf<File?>(null) }
    // bumped after a cut rewrote the archive, so its entries are read again
    var arcRev by remember { mutableStateOf(0) }
    val wantedArc = FilesLaunch.archive
    LaunchedEffect(wantedArc) { if (wantedArc != null) { arcFile = wantedArc; arcCwd = ""; arcSel = emptySet(); FilesLaunch.archive = null } }
    // a password-protected zip asks for its password before it opens
    var pwFor by remember { mutableStateOf<File?>(null) }
    LaunchedEffect(arcFile) {
        val f = arcFile
        if (f != null && ArchiveKeys.get(f) == null && withContext(Dispatchers.IO) { isEncryptedZip(f) }) pwFor = f
    }
    pwFor?.let { f -> ArchivePasswordDialog(f, onDismiss = { pwFor = null; arcFile = null }) { pw -> ArchiveKeys.put(f, pw); pwFor = null; arcRev++ } }
    val arcAll by produceState<List<AEntry>?>(null, arcFile, arcRev) {
        value = arcFile?.let { f -> withContext(Dispatchers.IO) { runCatching { archiveEntries(f) }.getOrDefault(emptyList()) } }
    }
    var showHidden by remember { mutableStateOf(FilesPrefs.hidden) }
    // the plain list shows names only: sizes and dates belong to the Detailed list (the menu switch below turns them on in the plain list too)
    var showSizes by rememberSaveable { mutableStateOf(false) }
    var recentView by rememberSaveable { mutableStateOf(filePick == null && FilesPrefs.openRecent) }
    LaunchedEffect(com.umutk.pulse.files.home.FilesHomeNav.openRecent) {
        if (com.umutk.pulse.files.home.FilesHomeNav.openRecent) { com.umutk.pulse.files.home.FilesHomeNav.openRecent = false; recentView = true }
    }
    // the search page of its own (the whole phone, searched by the Rust walk, with the searches typed before)
    var fsPage by rememberSaveable { mutableStateOf(false) }
    // the Search tab of the bottom bar opens the page
    LaunchedEffect(com.umutk.pulse.files.home.FilesHomeNav.openFsPage) { if (com.umutk.pulse.files.home.FilesHomeNav.openFsPage) { fsPage = true; com.umutk.pulse.files.home.FilesHomeNav.openFsPage = false } }
    var marks by remember { mutableStateOf(exRead(ctx, EX_MARKS)) }
    var recents by remember { mutableStateOf(exRead(ctx, EX_RECENT).filter { java.io.File(it).exists() }) }
    // the last operations can be undone one after the other (newest first); the undo button leaves 15 seconds after the last operation
    var undoStack by remember { mutableStateOf(listOf<ExUndo>()) }
    var undoAt by remember { mutableStateOf(0L) }
    fun pushUndo(u: ExUndo?) { if (u != null) { undoStack = (undoStack + u).takeLast(10); undoAt = System.currentTimeMillis() } }
    LaunchedEffect(undoAt) { if (undoAt > 0) { delay(15_000); undoStack = emptyList() } }
    var found by remember { mutableStateOf<List<File>?>(null) }
    // files waiting for the delete confirm box; the box calls deleteNow
    var bulk by remember { mutableStateOf<List<File>?>(null) }
    // files waiting for the compress box; the box starts a background zip (ExplorerZip.kt)
    var zipAsk by remember { mutableStateOf<List<File>?>(null) }
    // a file cut as it is into parts (name.001, .002, …)
    var splitAsk by remember { mutableStateOf<List<File>>(emptyList()) }
    // the share sheet of the selection: the files themselves, their paths or their names
    var shareSheet by remember { mutableStateOf<List<File>?>(null) }
    // the bin (when on) keeps the files and Undo brings them back
    // what is being deleted leaves the list at once, and stays out while the disk still shows it (a deleted file stood there as an empty 0 B row)
    var goneNow by remember { mutableStateOf(emptySet<String>()) }
    // files waiting for the lock question of a held Delete
    var keepAsk by remember { mutableStateOf<List<File>?>(null) }
    val deleteNow: (List<File>) -> Unit = del@{ all ->
        // locked items (and folders holding one) stay where they are
        val kept = FilesKeep.blocked(all)
        val files = if (kept.isEmpty()) all else all.filter { it !in kept }
        sel = emptySet()
        if (files.isEmpty()) { note = FilesKeep.note(kept.size); return@del }
        goneNow = goneNow + files.map { it.path }
        found = found?.filter { it.path !in goneNow }
        scope.launch {
            val u = withContext(Dispatchers.IO) {
                val r = if (FilesPrefs.recycle) exTrash(top, files) else { FileJobs.deleteTracked(ctx, files); null }
                FileJobs.scanGone(ctx, files)
                r
            }
            pushUndo(u)
            // gone from the disk: no longer held back (a new file of the same name shows); one the disk still shows a moment later is held back a while longer
            val paths = files.map { it.path }.toSet()
            goneNow = goneNow - files.filter { !it.exists() }.map { it.path }.toSet()
            if (goneNow.any { it in paths }) launch { delay(3_000); goneNow = goneNow - files.filter { !it.exists() }.map { it.path }.toSet(); delay(20_000); goneNow = goneNow - paths }
            // only what is really still on the disk counts as not deleted (a file that could not go to the bin but was deleted said "Could not delete")
            val left = withContext(Dispatchers.IO) { files.count { File(it.path).exists() } }
            note = listOfNotNull(if (left > 0) tr("Could not delete $left", "$left öğe silinemedi") else null, if (kept.isNotEmpty()) FilesKeep.note(kept.size) else null).joinToString("  ·  ")
            refresh++
        }
    }
    // a move to the bin asks nothing (it can be undone, and its question came twice); only a delete for good asks first
    // locked items are left out of the question (deleteNow says how many stayed)
    // a file of the system itself: never without the warning, whatever the delete settings say
    var brick by remember { mutableStateOf<List<File>?>(null) }
    val askDelete: (List<File>) -> Unit = ask@{ all ->
        if (all.any { RootFs.isSystem(it.path) }) { brick = all; return@ask }
        val kept = FilesKeep.blocked(all)
        val rest = all.filter { it !in kept }
        if (rest.isEmpty()) { note = FilesKeep.note(kept.size) }
        else if (FilesPrefs.confirm && !FilesPrefs.recycle) { bulk = rest; if (kept.isNotEmpty()) note = FilesKeep.note(kept.size) } else deleteNow(all)
    }
    // a held Delete: lock the items against deletion (or unlock them)
    val askKeep: (List<File>) -> Unit = { if (it.isNotEmpty()) keepAsk = it }
    val dir = File(here)
    val sort = folderSort[here] ?: sortAll
    // the free space is read again after every operation (refresh), when the app comes back, and every few seconds while it is on screen
    var space by remember { mutableStateOf(exStorage(top)) }
    com.umutk.pulse.LaunchedVisible(refresh, drawer) {
        while (true) {
            space = withContext(Dispatchers.IO) { exStorage(top) }
            delay(if (drawer) 2000 else 5000)
        }
    }
    val (total, free) = space
    // folders the app cannot read (/data, ...) are listed through su or Shizuku when either is there
    // a state, not a constant: the root check below may finish after the first frame, and the drawer's root rows must appear then
    // (read live: a grant that comes later, from any page, opens the folder at once)
    val canRoot = Shell.root == true || Shell.shizuku == 2
    // the drawer's root entries (/, /data, /data/data) need the root state even when the Files app opens on a normal folder
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { RootFs.ensureChecked() } }
    LaunchedEffect(here) { if (here.startsWith("/data") && Shell.root != true) withContext(Dispatchers.IO) { Shell.needRoot() } }
    // why a root listing came back empty (root cannot see the folder, su refused), shown where "No files here" would be
    var rootErr by remember { mutableStateOf("") }
    // which folder each background result below belongs to: a produced value stays until the new one comes, so for a moment after a move it still holds the folder just left
    // (the list then showed that folder's rows, a size sort ordered the new folder with the old sizes and jumped, and the place kept for the folder was set on rows that then went away)
    var rootFor by remember { mutableStateOf<String?>(null) }
    var sizesFor by remember { mutableStateOf<String?>(null) }
    var listedFor by remember { mutableStateOf<String?>(null) }
    var shownFor by remember { mutableStateOf<String?>(null) }
    val viaRoot by produceState<List<File>?>(null, here, refresh, canRoot) {
        val forDir = here
        rootErr = ""
        // under /data and Android/data, Android/obb the other apps' folders only list through root: Android returns just Pulse's own folder there, so a partial normal listing must not win
        val restricted = dir.path.startsWith("/data") || dir.path.contains("/Android/data") || dir.path.contains("/Android/obb")
        // /data/data lists every installed app from PackageManager (root's ls shows only a few of them there)
        value = when {
            canRoot && dir.path == "/data/data" -> withContext(Dispatchers.IO) { AppDataFolders.list(ctx).map { RootFile(it.path, true) } }
            canRoot && (restricted || withContext(Dispatchers.IO) { dir.listFiles() == null }) -> withContext(Dispatchers.IO) { exRootList(dir) { rootErr = it } }
            else -> null
        }
        rootFor = forDir
    }
    // the size of each folder here, measured one after the other in the background (shown under the name; the size sort uses it)
    val dirSizes by produceState(emptyMap<String, Long>(), here, refresh, viaRoot, rootFor) {
        val forDir = here
        if (rootFor != forDir) return@produceState
        // folders the app cannot walk (other apps' Android/data and obb, /data): one du through root or Shizuku measures them all
        if (canRoot && RootFs.needsRoot(dir.path) && dir.path != "/data") {
            val list = viaRoot.orEmpty().filter { it.isDirectory }
            if (list.isEmpty()) { value = emptyMap(); sizesFor = forDir; return@produceState }
            val byName = withContext(Dispatchers.IO) { runCatching { RootFs.sizes(dir) }.getOrDefault(emptyMap()) }
            value = list.mapNotNull { f -> byName[f.name]?.let { f.path to it } }.toMap()
            sizesFor = forDir
            return@produceState
        }
        // read off the main thread: a folder filling up from an extraction answered slowly and froze the screen (ANR)
        val dirs = withContext(Dispatchers.IO) { (viaRoot ?: dir.listFiles()?.toList()).orEmpty().filter { it.isDirectory && !it.path.startsWith("/data") && !it.path.contains("/Android/data") && !it.path.contains("/Android/obb") } }
        val acc = HashMap<String, Long>()
        withContext(Dispatchers.IO) { dirs.forEach { d -> ExDirSizes.cached(d)?.let { acc[d.path] = it } } }
        value = acc.toMap(); sizesFor = forDir
        // the sizes are handed to the list a few at a time (each hand-over sorted and drew the whole folder again, which made a folder of many folders stutter)
        var last = android.os.SystemClock.uptimeMillis()
        for (d in dirs) {
            if (d.path in acc) continue
            acc[d.path] = withContext(Dispatchers.IO) { ExDirSizes.measure(d) }
            val now = android.os.SystemClock.uptimeMillis()
            if (now - last > 250) { value = acc.toMap(); last = now }
        }
        value = acc.toMap()
    }
    // how many items each folder here holds, counted off the main thread (each row counted its folder while drawing, which stalled the scroll)
    val dirCounts by produceState(emptyMap<String, Int>(), here, refresh, viaRoot) {
        value = withContext(Dispatchers.IO) { (viaRoot ?: dir.listFiles()?.toList()).orEmpty().filter { it.isDirectory && !it.path.startsWith("/data") }.associate { it.path to (it.list()?.size ?: 0) } }
    }
    // the folder is read and sorted off the main thread, once, with each file's kind kept (no stat while sorting or filtering): a folder of thousands of pictures opens without a freeze
    val prevHere = remember { arrayOf<String?>(null) }
    val listing by produceState<ExListing?>(null, here, refresh, showHidden, com.umutk.pulse.files.home.FilesHomeNav.onlyHiddenAt, sort, viaRoot, rootFor, if (sort / 2 == 1) dirSizes else null, if (sort / 2 == 1) sizesFor else null) {
        val forDir = here
        if (prevHere[0] != forDir) value = null
        prevHere[0] = forDir
        // wait for this folder's own root answer, and in the size sort for its own sizes (the kept ones come at once): the rows then open in their order, not in the plain order first
        if (rootFor != forDir || (sort / 2 == 1 && sizesFor != forDir)) return@produceState
        val l = withContext(Dispatchers.Default) {
            // the folder is read in one native pass (Rust) when the library is there: kind, size and time come with the names, no stat for each file
            // what was hidden in Pulse only (its name unchanged) is left out too, unless the hidden files are shown
            val appHid = FilesPrefs.appHidden
            // "Hidden" from the home page: the storage shows only what starts with a dot
            val onlyHid = com.umutk.pulse.files.home.FilesHomeNav.onlyHiddenAt == here
            val fast = if (viaRoot == null) FileSearch.list(dir, showHidden || onlyHid)?.filter { (showHidden || onlyHid || it.file.path !in appHid) && (!onlyHid || it.file.name.startsWith(".")) } else null
            if (fast != null) exSortEntries(fast.filter { FilesLock.listed(it.file.path) }, sort, dirSizes)
            else exSortList((viaRoot ?: dir.listFiles()?.toList()).orEmpty().filter { (showHidden || onlyHid || (!it.name.startsWith(".") && it.path !in appHid)) && FilesLock.listed(it.path) && (!onlyHid || it.name.startsWith(".")) }, sort, dirSizes)
        }
        value = l; listedFor = forDir
    }
    // back from the recent apps or the home screen: the folder is read again (a change inside a sub-folder or a deleted file did not show)
    val lifeOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifeOwner) {
        var paused = false
        // files picked and sent to another app: the pick is dropped after 10 s in the background (back sooner, it stays)
        val drop = Runnable { sel = emptySet() }
        val hd = android.os.Handler(android.os.Looper.getMainLooper())
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_STOP) { paused = true; FilesLock.relock(); hd.removeCallbacks(drop); hd.postDelayed(drop, 10_000L) }
            if (e == androidx.lifecycle.Lifecycle.Event.ON_START) hd.removeCallbacks(drop)
            if (e == androidx.lifecycle.Lifecycle.Event.ON_START && paused) { paused = false; if (FilesLock.gate(here) != null) here = top.path; AppDataFolders.forget(); refresh++ }
        }
        lifeOwner.lifecycle.addObserver(obs)
        onDispose { lifeOwner.lifecycle.removeObserver(obs); hd.removeCallbacks(drop) }
    }
    // a file that came into the folder from another app (a download, a picture taken) shows without leaving the page: the folder's own time is looked at every two seconds (one cheap stat)
    com.umutk.pulse.LaunchedVisible(here, arcFile) {
        if (arcFile != null) return@LaunchedVisible
        var last = withContext(Dispatchers.IO) { dir.lastModified() }
        while (true) {
            delay(2000)
            val now = withContext(Dispatchers.IO) { dir.lastModified() }
            if (now != last) { last = now; refresh++ }
        }
    }
    var resultsFor by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(resultsFor) { hitSel = emptySet() }
    // the search looks under this folder; the button beside the field widens it to the whole storage
    var searchAll by remember { mutableStateOf(false) }
    // this folder only, or the folders under it too (the setting, or a long press on the search button for this search)
    var searchDeep by remember { mutableStateOf(FilesPrefs.searchDeep) }
    // the Search tab of the standalone app opens the search over every folder
    LaunchedEffect(com.umutk.pulse.files.home.FilesHomeNav.openSearchAll) {
        if (com.umutk.pulse.files.home.FilesHomeNav.openSearchAll) {
            searchAll = true; com.umutk.pulse.files.home.FilesHomeNav.openSearchAll = false
            // the names of the whole phone are read now, so the first search answers at once
            withContext(Dispatchers.IO) { FileIndex.ready(ctx, top) }
        }
    }
    var finding by remember { mutableStateOf(false) }
    LaunchedEffect(resultsFor, here, showHidden, searchAll, searchDeep) {
        found = null; finding = false
        val q = resultsFor ?: return@LaunchedEffect
        // the names come in as they are found (media index first, then the walk); a new text cancels this search at once (the old one used to block until its walk ended)
        // the floating search looks in this folder and under it only; the whole phone is the top search (FilesSearchPage)
        finding = true
        var names: List<File> = emptyList()
        val flat = !searchAll && !searchDeep
        fun keep(l: List<File>) = if (flat) l.filter { it.parentFile?.path == dir.path } else l
        FileSearch.stream(ctx, if (searchAll) top else dir, q, showHidden).collect { names = keep(it.files); found = names }
        finding = false
        if (found == null) found = emptyList()
        // then the documents whose text holds the words
        val inside = withContext(Dispatchers.IO) { DocText.contentHits(ctx, if (searchAll) top else dir, q, showHidden, budgetMs = 5_000) }
        if (inside.isNotEmpty()) found = (names + keep(inside)).distinct()
    }
    // typing searches this folder and everything under it by itself, a moment after the last key
    LaunchedEffect(query, searchOpen) {
        if (!searchOpen) return@LaunchedEffect
        if (query.trim().length < 2) { resultsFor = null; return@LaunchedEffect }
        delay(350); resultsFor = query.trim()
    }
    val filtNow = filtDir[here] ?: filtAll
    val shownState by produceState<List<File>?>(null, listing, query, filtNow, recentView, recents, arcFile, pickMime, goneNow) {
        val l = listing
        val forDir = if (l != null && arcFile == null && !recentView) listedFor else here
        // an app asking for one kind of file (an APK installer: APKs only) sees only those files; folders stay so it can go into them
        val kindOk: (File, Boolean) -> Boolean = { f, isDir -> pickMime == null || isDir || pickMatches(pickMime, f) }
        value = withContext(Dispatchers.Default) {
            when {
                arcFile != null -> emptyList()
                recentView -> recents.map { File(it) }.filter { it.exists() && kindOk(it, it.isDirectory) }
                l == null -> null
                else -> {
                    val q = query.trim()
                    val out = ArrayList<File>(l.files.size)
                    val gone = goneNow
                    for (i in l.files.indices) { val f = l.files[i]; if (gone.isNotEmpty() && f.path in gone) continue
                        if ((q.isEmpty() || f.name.contains(q, ignoreCase = true)) && exFilterOk(f, filtNow, l.dir[i]) && kindOk(f, l.dir[i])) out += f }
                    out
                }
            }
        }
        shownFor = forDir
    }
    // the rows of the folder just left are not drawn under the new folder's name
    val shownHere = if (shownFor == here) shownState else null
    val listingReady = shownHere != null
    val shown: List<File> = shownHere ?: emptyList()
    // a folder of thousands (Camera) is shown in pages: one scrolled column cannot be taller than the layout system allows, so thousands of rows at once crashed the app
    var page by remember { mutableIntStateOf(0) }
    val pages = (shown.size + EX_PAGE - 1) / EX_PAGE
    // a new search, filter or sort starts on the first page; a folder you come back to opens on the page you left it on (a refresh or a folder size coming in no longer sent the list to page one)
    val pageFor = remember { arrayOf<String?>(null) }
    LaunchedEffect(here, query, filtNow, recentView, sort) { page = if (pageFor[0] != here && query.isEmpty() && !recentView) ExScroll.pages[here] ?: 0 else 0; pageFor[0] = here }
    val pg = page.coerceIn(0, (pages - 1).coerceAtLeast(0))
    // only the rows near the screen are composed (see ExWindowed), so a page can be long
    val shownNow = if (shown.size > EX_PAGE) shown.subList(pg * EX_PAGE, minOf(shown.size, (pg + 1) * EX_PAGE)) else shown
    // the rows on screen, so a finger dragged over them picks them
    val hits = remember { ExHits() }
    var listBox by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    val filt = filtDir[here] ?: filtAll
    val bookmarks = marks.filter { File(it).isDirectory }
    val picked = sel.map { File(it) }

    fun go(p: String) {
        if (com.umutk.pulse.files.home.FilesHomeNav.onlyHiddenAt != null && com.umutk.pulse.files.home.FilesHomeNav.pendingDir == null) com.umutk.pulse.files.home.FilesHomeNav.onlyHiddenAt = null; FilesLock.gate(p)?.let { l -> FilesLock.ask(ctx, l) { go(p) }; return }; ExScroll.live?.let { ExScroll.memo[here] = it.value }; ExScroll.pages[here] = page; freq = exBump(ctx, p); arcFile = null; arcCwd = ""; arcSel = emptySet(); here = p; sel = emptySet(); query = ""; recentView = false; searchOpen = false }
    fun showTab(i: Int) {
        val p = folderTabs.getOrNull(i) ?: return
        FilesLock.gate(p)?.let { l -> FilesLock.ask(ctx, l) { showTab(i) }; return }
        tabAt = i; resultsFor = null; go(p)
    }
    fun newTab(p: String) {
        if (FilesLock.gate(p) != null) { FilesLock.ask(ctx, FilesLock.gate(p)!!) { newTab(p) }; return }
        val now = folderTabs.ifEmpty { listOf(here) }
        if (now.size >= 12) { note = tr("12 tabs are open", "12 sekme açık"); return }
        folderTabs = now + p; tabAt = now.size; resultsFor = null; go(p)
    }
    fun closeTab(i: Int) {
        if (folderTabs.size < 2 || i !in folderTabs.indices) return
        val left = folderTabs.filterIndexed { n, _ -> n != i }
        val at = if (i < tabAt) tabAt - 1 else tabAt.coerceAtMost(left.lastIndex)
        val moved = i == tabAt
        folderTabs = left; tabAt = at
        if (moved) showTab(at) else FolderTabs.write(ctx, left, at)
    }
    // Browse pressed again in the bottom bar: back to the top folder from wherever we went into
    // the three lines on the home page open this drawer (the Browse tab's side list)
    // a folder picked in the home page's folder list opens here
    LaunchedEffect(com.umutk.pulse.files.home.FilesHomeNav.pendingDir) {
        com.umutk.pulse.files.home.FilesHomeNav.pendingDir?.let { p -> resultsFor = null; go(p); com.umutk.pulse.files.home.FilesHomeNav.pendingDir = null; com.umutk.pulse.files.home.FilesHomeNav.pendingSelect?.let { f -> sel = setOf(f); com.umutk.pulse.files.home.FilesHomeNav.pendingSelect = null } }
    }
    LaunchedEffect(com.umutk.pulse.files.home.FilesHomeNav.openDrawer) {
        if (com.umutk.pulse.files.home.FilesHomeNav.openDrawer) { drawer = true; com.umutk.pulse.files.home.FilesHomeNav.openDrawer = false }
    }
    LaunchedEffect(com.umutk.pulse.files.home.FilesHomeNav.toRoot) { if (com.umutk.pulse.files.home.FilesHomeNav.toRoot) { com.umutk.pulse.files.home.FilesHomeNav.toRoot = false; resultsFor = null; go(top.path) } }
    // Back steps out of the current view first (selection, search, recents), then up one folder; only at the top does it leave the page
    androidx.activity.compose.BackHandler(enabled = hitSel.isNotEmpty() || resultsFor != null || searchOpen || arcFile != null || sel.isNotEmpty() || query.isNotBlank() || recentView || dir != top) {
        when {
            hitSel.isNotEmpty() -> hitSel = emptySet()
            resultsFor != null -> resultsFor = null
            searchOpen -> { searchOpen = false; query = "" }
            arcFile != null -> if (arcCwd.isEmpty()) arcFile = null else arcCwd = arcCwd.trimEnd('/').substringBeforeLast('/', "").let { if (it.isEmpty()) "" else "$it/" }
            sel.isNotEmpty() -> sel = emptySet()
            query.isNotBlank() -> query = ""
            recentView -> recentView = false
            else -> go((dir.parentFile ?: top).path)
        }
    }
    // inside a window of a Windows desktop (every launcher look) a file opens in a window of its own, not in another app; an APK and an archive keep their own ways
    val inDeskWindow = com.umutk.pulse.extras.launcher.LocalDesktopWin.current != null
    // an APK asks first: view its contents, or install it (a tap on other files opens them as before)
    fun openFile(f: File) {
        // a file of the shared storage nobody but root may read (copied there by a root tool) is given back to the storage first
        if (Shell.root == true && !RootFs.needsRoot(f.path) && !File(f.path).canRead() && File(f.path).isFile) { scope.launch { if (withContext(Dispatchers.IO) { com.umutk.pulse.files.root.RootDo.heal(f) }) openFile(File(f.path)) }; return }
        if (filePick != null) { if (!pickMatches(pickMime, f)) return; if (pickAny || f.extension.lowercase() in com.umutk.pulse.OF_EXTS || com.umutk.pulse.ofIsText(f)) filePick(f); return }
        // a download a browser left with its working name (.crdownload, .part, .download …) that is a whole APK or XAPK inside: it takes its real name and installs
        if (f.isFile && f.extension.lowercase() in setOf("crdownload", "part", "download", "partial", "tmp", "opdownload", "baredownload", "chromedownload", "bin")) {
            exAppInside(f)?.let { ext ->
                val base = f.name.substringBeforeLast('.').let { b -> if (b.contains('.') && b.substringAfterLast('.').lowercase() in setOf("apk", "xapk", "apks", "apkm")) b.substringBeforeLast('.') else b }
                var to = File(f.parentFile, "$base.$ext"); var n = 1
                while (to.exists()) to = File(f.parentFile, "$base (${n++}).$ext")
                if (f.renameTo(to)) { if (apkDirect(to)) apkInstall(ctx, to) else apkAsk = to; sel = emptySet(); return }
            }
        }
        // an APK and an app bundle (XAPK, APKS, APKM) go straight to the install window; the details, the content and "Save APKs" are in the file's menu (Archive)
        if (f.isFile && f.extension.lowercase() in setOf("apk", "xapk", "apks", "apkm")) { recents = exAddRecent(ctx, f); if (apkDirect(f)) apkInstall(ctx, f) else apkAsk = f; sel = emptySet(); return }
        if (inDeskWindow && f.isFile && !isArchiveFile(f)) { recents = exAddRecent(ctx, f); com.umutk.pulse.extras.launcher.DesktopWindows.open("view:" + f.path, f.name); return }
        if (isArchiveFile(f)) { arcFile = f; arcCwd = ""; sel = emptySet(); return }
        // a video plays in Pulse's own player straight away; "Open as" holds the gallery and the other apps
        if (!FilesPrefs.openAsk && f.extension.lowercase() in EX_VIDEO) { recents = exAddRecent(ctx, f); if (exOpenInPulseVideo(ctx, f)) return }
        // web pages open as a page straight away (before "Open as"; the code view stays in its menu) (a file with no extension that holds a page too; SVG and MHTML pages too)
        if (f.extension.lowercase() in setOf("html", "htm", "xhtml", "svg", "mht", "mhtml") || (f.extension.isEmpty() && exLooksHtml(f))) { recents = exAddRecent(ctx, f); htmlView = f; return }
        // a contacts file: the people in it, with a button that adds the missing ones
        if (f.extension.lowercase() == "vcf" && f.length() <= 8_000_000L) { recents = exAddRecent(ctx, f); vcfView = f; return }
        if (FilesPrefs.openAsk) { recents = exAddRecent(ctx, f); if (exHandOver(ctx, f, false)) return }
        // JSON and XML (an AndroidManifest.xml taken out of an APK is binary XML: it is turned into readable XML): a tree that folds open, and the text
        ExTree.kind(f)?.let { k -> recents = exAddRecent(ctx, f); treeView = f to k; return }
        // fonts (a preview), SQLite databases (tables and rows) and certificates open in viewers of their own
        ExMore.kind(f)?.let { k -> recents = exAddRecent(ctx, f); moreView = f to k; return }
        // program and binary files (Dalvik .dex, .so, .class ...): their header, the text inside them and a hex view
        if (f.extension.lowercase() in EX_BIN) { recents = exAddRecent(ctx, f); binView = f; return }
        // music files play right here, in a thin player at the bottom, not in another app
        if (f.extension.lowercase() in EX_AUDIO) { recents = exAddRecent(ctx, f); ExAudio.play(f); return }
        if (f.extension.lowercase() in com.umutk.pulse.OF_EXTS) { recents = exAddRecent(ctx, f); com.umutk.pulse.ofOpen(ctx, f, if (ctx is com.umutk.pulse.FilesActivity) "material" else null); return }
        if (f.extension.lowercase() in com.umutk.pulse.RAW_EXTS) { recents = exAddRecent(ctx, f); com.umutk.pulse.rawOpen(ctx, f); return }
        if (f.extension.lowercase() in com.umutk.pulse.IMG_EXTS || f.extension.lowercase() in setOf("heic", "heif", "avif") || f.extension.lowercase() in ExMore.IMAGE_MORE) {
            // a picture opens in Pulse's own viewer on top of Files: quick, and Back returns to the same folder, selection and scroll
            recents = exAddRecent(ctx, f); imgView = f
            return
        }
        // lyrics with times: the lyrics editor (the song of the same name plays beside it)
        if (f.extension.lowercase() == "lrc" && f.length() <= 2_000_000L) { recents = exAddRecent(ctx, f); lrcView = f; return }
        // a code file: the code editor (colours by language, folding, search); other text goes to the text editor as before
        if (f.extension.lowercase() in com.umutk.pulse.extras.code.PulseCode.tapExts && f.extension.lowercase() != "md" && f.length() <= 6_000_000L) { recents = exAddRecent(ctx, f); codeView = f; return }
        // .torrent and other small text-like files with no viewer of their own show in the text viewer first (never the system "open with" list)
        if (f.extension.lowercase() in setOf("torrent", "magnet", "nfo", "diz", "srt", "vtt", "ass", "sub") && f.length() <= 6_000_000L) { recents = exAddRecent(ctx, f); com.umutk.pulse.ofOpenText(ctx, f); return }
        if (com.umutk.pulse.ofIsText(f)) { recents = exAddRecent(ctx, f); com.umutk.pulse.ofOpenText(ctx, f); return }
        // plain text of any name or extension (.md, .log, .conf, .env ...): opens in Files' own text viewer as it did (the code editor is in the file's menu and "Open as")
        if (f.isFile && f.length() in 1..6_000_000L && (exLooksText(f) || FileDecode.wideText(f))) { recents = exAddRecent(ctx, f); com.umutk.pulse.ofOpenText(ctx, f); return }
        // a file of no known type always asks how to open it (with or without an extension)
        if (f.extension.isEmpty() || fileMime(f) == "*/*") { openAsAsk = f; return }
        recents = exAddRecent(ctx, f)
        if (FilesPrefs.openAsk && exHandOver(ctx, f, false)) return
        Downloads.openFile(ctx, f)
    }
    // a file tapped on the home page: this tab is already in its folder, the archive opens inside it
    LaunchedEffect(com.umutk.pulse.files.home.FilesHomeNav.pendingFile) {
        com.umutk.pulse.files.home.FilesHomeNav.pendingFile?.let { f -> com.umutk.pulse.files.home.FilesHomeNav.pendingFile = null; openFile(f) }
    }
    // the last row picked: a long press on a row further down picks everything between the two (as in the Samsung gallery)
    var lastPick by remember { mutableStateOf<String?>(null) }
    // a second long press only picks the rows between when it follows the last pick within two seconds; after a longer pause it is a new start (that row alone)
    var lastPickAt by remember { mutableStateOf(0L) }
    fun toggle(p: String) { sel = if (p in sel) sel - p else sel + p; lastPick = p; lastPickAt = android.os.SystemClock.uptimeMillis() }
    fun longPick(p: String) {
        val a = lastPick?.let { x -> shownNow.indexOfFirst { it.path == x } } ?: -1
        val b = shownNow.indexOfFirst { it.path == p }
        val quick = android.os.SystemClock.uptimeMillis() - lastPickAt < 2000L
        sel = if (sel.isNotEmpty() && quick && a >= 0 && b >= 0) sel + (minOf(a, b)..maxOf(a, b)).map { shownNow[it].path } else sel + p
        lastPick = p; lastPickAt = android.os.SystemClock.uptimeMillis()
    }
    fun mark(p: String) { marks = if (p in marks) marks - p else marks + p; exWrite(ctx, EX_MARKS, marks) }
    // paste = into the folder on screen; cut moves (and the clipboard empties), copy copies (the clipboard stays); name clashes get a "1-" prefix (see paste)
    val canPaste = clip?.let { c -> !(c.move && c.files.all { it.parentFile == dir }) } == true
    val doPaste: () -> Unit = {
        if (!canPaste) note = tr("Already in this folder", "Zaten bu klasörde")
        else clip?.let { c ->
            // the same files already on their way into this folder: a second tap does not start a second copy
            val keys = c.files.map { it.path + ">" + dir.path }
            if (keys.any { it in exPasting }) { note = tr("Already copying here", "Zaten buraya kopyalanıyor"); return@let }
            exPasting += keys
            note = tr("Pasting…", "Yapıştırılıyor…")
            scope.launch {
                val moved = mutableListOf<Pair<File, File>>()
                val err = try { withContext(Dispatchers.IO) { paste(ctx, c, dir, moved) } } finally { exPasting -= keys.toSet() }
                val n = c.files.size
                // status line: a failure note wins, else say what happened (a copy keeps the clipboard, a cut empties it)
                note = err.ifEmpty { if (c.move) tr("Moved $n items", "$n öğe taşındı") else tr("Pasted $n items", "$n öğe yapıştırıldı") }
                if (moved.isNotEmpty()) pushUndo(ExUndo(moved))
                // what came out of an archive is a one-time copy: after it lands the paste offer is gone
                if (clip === c) clip = null
                refresh++
            }
        }
    }
    val sortUi: @Composable () -> Unit = {
        ExSortMenu(sortMenu, sort, here in folderSort, filt, FilesPrefs.ext, { FilesPrefs.ext = !FilesPrefs.ext; FilesPrefs.save(ctx) }, showHidden, { showHidden = !showHidden }, { sortMenu = false }, { mode ->
            if (here in folderSort) { folderSort = folderSort + (here to mode); exWriteSortMap(ctx, folderSort) }
            else { sortAll = mode; exWriteInt(ctx, EX_SORT_ALL, mode) }
            sortMenu = false
        }, { type ->
            sortMenu = false
            if (here in filtDir) { filtDir = filtDir + (here to type); exWrite(ctx, "ex_filt_dir", filtDir.map { "${it.key}|${it.value}" }) }
            else { filtAll = type; com.umutk.pulse.filesPrefs(ctx).edit().putString("ex_filt_all", type).apply() }
        }, { on ->
            // one switch for sort and filter in this folder; the menu stays open
            folderSort = if (on) folderSort + (here to sort) else folderSort - here
            exWriteSortMap(ctx, folderSort)
            filtDir = if (on) filtDir + (here to filt) else filtDir - here
            exWrite(ctx, "ex_filt_dir", filtDir.map { "${it.key}|${it.value}" })
        })
    }
    var ovf by remember { mutableStateOf(false) }
    var selMore by remember { mutableStateOf(false) }
    var selArchiveMenu by remember { mutableStateOf(false) }
    var selArchiveFiles by remember { mutableStateOf(emptyList<File>()) }
    var selDeletePolicy by remember { mutableStateOf(ArchiveDeletePolicy.NONE) }
    val archiveDeletePolicy = remember { mutableStateMapOf<String, ArchiveDeletePolicy>() }
    var pendingArchivePick by remember { mutableStateOf<ArcReq?>(null) }
    val archiveFolderPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        com.umutk.pulse.PulsePick.PickFolder(),
    ) { path ->
        val request = pendingArchivePick
        pendingArchivePick = null
        if (!path.isNullOrBlank() && request != null) {
            arc = ArcReq("destination", request.file, request.files, request.deletePolicy, destination = File(path))
        }
    }

    // the copy button's long-press menu: "Copy to…" / "Move to…" pick the folder, then the picked files go there
    var copyMenu by remember { mutableStateOf(false) }
    var copyToReq by remember { mutableStateOf<Pair<List<File>, Boolean>?>(null) }
    val copyToPicker = androidx.activity.compose.rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.PickFolder()) { path ->
        val req = copyToReq; copyToReq = null
        if (!path.isNullOrBlank() && req != null) scope.launch {
            val (files, move) = req; val dir = File(path)
            note = withContext(Dispatchers.IO) { runCatching {
                var n = 0
                for (f in files) {
                    var t = File(dir, f.name); var k = 2
                    while (t.exists()) { t = File(dir, (if (f.isDirectory) f.name else f.nameWithoutExtension) + " ($k)" + (if (f.isDirectory || f.extension.isEmpty()) "" else "." + f.extension)); k++ }
                    if (move && com.umutk.pulse.files.root.RootDo.move(f, t)) { FilesKeep.moved(f, t); n++; continue }
                    runCatching { if (f.isDirectory) f.copyRecursively(t) else f.copyTo(t); Unit }.getOrElse { if (!com.umutk.pulse.files.root.RootDo.copy(f, t)) throw it }
                    if (move) { FilesKeep.moved(f, t); f.deleteRecursively() }
                    n++
                }
                if (move) tr("$n moved to ${dir.name}", "$n öğe ${dir.name} içine taşındı") else tr("$n copied to ${dir.name}", "$n öğe ${dir.name} içine kopyalandı")
            }.getOrElse { it.message ?: "Error" } }
            refresh++
        }
    }
    var arcPasteNow: () -> Unit = {}
    // a physical keyboard: Ctrl+C / X / V copy, cut and paste the picked files into the folder on screen, Ctrl+A picks all, Delete deletes, F2 renames, Ctrl+N makes a folder,
    // Ctrl+F searches, F5 reads the folder again, Backspace or Alt+Left goes up, Esc drops the pick. While a field or a dialog is open the keys belong to it.
    val rootFr = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(searchOpen, dialog, arcFile) { if (!searchOpen && dialog == null) runCatching { rootFr.requestFocus() } }
    val onKey: (androidx.compose.ui.input.key.KeyEvent) -> Boolean = handler@{ e ->
        if (e.type != androidx.compose.ui.input.key.KeyEventType.KeyDown || searchOpen || dialog != null || arcFile != null) return@handler false
        val k = e.key
        val ctrl = e.isCtrlPressed
        when {
            ctrl && k == androidx.compose.ui.input.key.Key.C -> if (picked.isNotEmpty()) { clip = Clip(picked, false); sel = emptySet(); note = tr("${picked.size} copied", "${picked.size} öğe kopyalandı"); true } else false
            ctrl && k == androidx.compose.ui.input.key.Key.X -> if (picked.isNotEmpty()) { clip = Clip(picked, true); sel = emptySet(); note = tr("${picked.size} cut", "${picked.size} öğe kesildi"); true } else false
            ctrl && k == androidx.compose.ui.input.key.Key.V -> if (clip != null) { doPaste(); true } else false
            ctrl && k == androidx.compose.ui.input.key.Key.A -> { sel = shown.map { it.path }.toSet(); true }
            ctrl && k == androidx.compose.ui.input.key.Key.F -> { searchOpen = true; true }
            ctrl && k == androidx.compose.ui.input.key.Key.N -> { name = ""; dialog = "newfolder" to dir; true }
            k == androidx.compose.ui.input.key.Key.Delete -> if (picked.isNotEmpty()) { askDelete(picked); true } else false
            k == androidx.compose.ui.input.key.Key.F2 -> picked.singleOrNull()?.let { f -> name = f.name; dialog = "rename" to f; true } ?: false
            k == androidx.compose.ui.input.key.Key.F5 -> { refresh++; true }
            k == androidx.compose.ui.input.key.Key.Backspace || (e.isAltPressed && k == androidx.compose.ui.input.key.Key.DirectionLeft) -> if (dir.path != top.path) { go(dir.parentFile?.path ?: top.path); true } else false
            k == androidx.compose.ui.input.key.Key.Escape -> if (sel.isNotEmpty()) { sel = emptySet(); true } else false
            else -> false
        }
    }
    // the buttons of the picked files: drawn in the top row of the page (see the Box below), next to the menu button
    fun archivesIn(selected: List<File>): List<File> {
        val splitArchive = arcPick(selected)
        return when {
            splitArchive != null -> listOf(splitArchive)
            selected.isNotEmpty() && selected.all(::isArchiveFile) -> selected
            else -> emptyList()
        }
    }
    @Composable
    fun ArchiveExtractMenuItems(archives: List<File>, deletePolicy: ArchiveDeletePolicy, onDeletePolicy: (ArchiveDeletePolicy) -> Unit, onAction: (String) -> Unit) {
        // one archive is not compressed again; several picked archives can be packed together
        if (archives.size != 1) ThemedMenuItem(tr("Compress", "Sıkıştır"), { onAction("compress") }, leading = { FilesIc("zip", com.umutk.pulse.LocalMenuStyle.current.sub, com.umutk.pulse.LocalMenuStyle.current.iconSize) })
        if (archives.size == 1) {
            val archive = archives.single()
            ThemedMenuItem(tr("Open archive", "Arşivi aç"), { onAction("open") }, leading = { FilesIc("zip", com.umutk.pulse.LocalMenuStyle.current.sub, com.umutk.pulse.LocalMenuStyle.current.iconSize) })
            // one Extract: into a folder named after the archive
            ThemedMenuItem(tr("Extract to ${archive.nameWithoutExtension}/", "${archive.nameWithoutExtension}/ içine çıkar"), { onAction("named") }, iconKey = "extract")
            ThemedMenuItem(tr("Extract to…", "Şuraya çıkar…"), { onAction("pick") }, leading = { FilesIc("openWith", com.umutk.pulse.LocalMenuStyle.current.sub, com.umutk.pulse.LocalMenuStyle.current.iconSize) })
        } else {
            // each archive into a folder of its own name, right here (as 7-Zip's "Extract to *\\"), or all into a folder picked
            ThemedMenuItem(tr("Extract each to its own folder (${archives.size})", "Her birini kendi klasörüne çıkar (${archives.size})"), { onAction("each") }, iconKey = "extract")
            ThemedMenuItem(tr("Extract to…", "Şuraya çıkar…"), { onAction("pick") }, leading = { FilesIc("openWith", com.umutk.pulse.LocalMenuStyle.current.sub, com.umutk.pulse.LocalMenuStyle.current.iconSize) })
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Delete originals", "Arşivleri sil"), Modifier.weight(1f), color = T.text, fontSize = 13.sp)
            Box(Modifier.size(42.dp).combinedClickable(
                onClick = { onDeletePolicy(if (deletePolicy == ArchiveDeletePolicy.EACH_SUCCESS) ArchiveDeletePolicy.NONE else ArchiveDeletePolicy.EACH_SUCCESS) },
                onLongClick = { android.widget.Toast.makeText(ctx, tr("Delete each source archive as soon as its extraction succeeds", "Her arşiv başarıyla çıkar çıkmaz kaynağını sil"), android.widget.Toast.LENGTH_SHORT).show() },
            ).semantics { contentDescription = tr("Delete each archive after its extraction succeeds", "Her arşiv başarıyla çıkarılınca sil") }, contentAlignment = Alignment.Center) {
                FilesIc("delete", if (deletePolicy == ArchiveDeletePolicy.EACH_SUCCESS) Look.accent else T.sub, 23.dp)
            }
            Box(Modifier.size(42.dp).combinedClickable(
                onClick = { onDeletePolicy(if (deletePolicy == ArchiveDeletePolicy.ALL_SUCCESS) ArchiveDeletePolicy.NONE else ArchiveDeletePolicy.ALL_SUCCESS) },
                onLongClick = { android.widget.Toast.makeText(ctx, tr("Delete all source archives only after every extraction succeeds", "Tüm arşivleri yalnızca hepsi başarıyla çıkarılırsa sil"), android.widget.Toast.LENGTH_SHORT).show() },
            ).semantics { contentDescription = tr("Delete all archives only when every extraction succeeds", "Tüm çıkarma işlemleri başarılı olursa hepsini sil") }, contentAlignment = Alignment.Center) {
                FilesIc("history", if (deletePolicy == ArchiveDeletePolicy.ALL_SUCCESS) Look.accent else T.sub, 23.dp)
                if (deletePolicy == ArchiveDeletePolicy.ALL_SUCCESS) Box(Modifier.align(Alignment.BottomEnd).size(17.dp).background(T.panel, RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                    FilesIc("delete", Look.accent, 11.dp)
                }
            }
        }
        ThemedMenuItem(tr("Add to archive…", "Arşive ekle…"), { onAction("add") }, leading = { FilesIc("zip", com.umutk.pulse.LocalMenuStyle.current.sub, com.umutk.pulse.LocalMenuStyle.current.iconSize) })
        ThemedMenuItem(if (archives.size == 1) tr("Split into parts", "Parçalara böl") else tr("Split each into parts (${archives.size})", "Her birini parçalara böl (${archives.size})"), { onAction("split") }, leading = { FilesIc("cut", com.umutk.pulse.LocalMenuStyle.current.sub, com.umutk.pulse.LocalMenuStyle.current.iconSize) })
        if (archives.size == 1) ThemedMenuItem(tr("Archive info", "Arşiv bilgisi"), { onAction("info") }, iconKey = "info")
    }
    fun runArchiveAction(archives: List<File>, kind: String, deletePolicy: ArchiveDeletePolicy = ArchiveDeletePolicy.NONE) {
        val first = archives.first()
        when (kind) {
            "compress" -> zipAsk = archives
            "split" -> splitAsk = archives
            "open" -> { arcFile = first; arcCwd = ""; arcSel = emptySet(); sel = emptySet() }
            "add" -> arc = ArcReq("add", first, archives)
            "info" -> arc = ArcReq(if (first.extension.lowercase() in setOf("apk", "xapk", "apks", "apkm")) "apk" else "info", first)
            "pick" -> {
                pendingArchivePick = ArcReq("destination", first, archives, deletePolicy)
                archiveFolderPicker.launch(Unit)
            }
            else -> arc = ArcReq(kind, first, archives, deletePolicy)
        }
    }
    val archiveAction: (List<File>) -> Unit = { selected ->
        val archives = archivesIn(selected)
        if (archives.isNotEmpty()) {
            selArchiveFiles = archives
            val policies = archives.map { archiveDeletePolicy[it.path] ?: ArchiveDeletePolicy.NONE }.distinct()
            selDeletePolicy = policies.singleOrNull() ?: ArchiveDeletePolicy.NONE
            selArchiveMenu = true
        } else zipAsk = selected
    }
    val pickFiles = if (filePickMany != null) picked.filter { it.isFile && pickMatches(pickMime, it) } else emptyList()
    SideEffect { PickConfirm.action = if (pickFiles.isNotEmpty()) ({ filePickMany?.invoke(pickFiles); sel = emptySet() }) else null }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { PickConfirm.action = null } }
        // copy (to the clipboard, then paste into any folder) or extract here, for the entries picked inside an archive
        fun arcCopy(here: Boolean) {
            val af = arcFile ?: return
            val picks = arcSel
            val entries = arcAll.orEmpty()
            arcSel = emptySet()
            // the work runs outside this screen (a notification shows it until it ends): leaving Files no longer stops it half way
            FileJobs.scope.launch {
                val dest = if (here) dir else File(ctx.cacheDir, "arcsel/${System.nanoTime()}")
                val total = archivePicked(picks, entries).sumOf { it.size }.coerceAtLeast(1L)
                val job = FileJobs.begin(ctx, tr("Extracting ${af.name}", "${af.name} çıkarılıyor"), total)
                val files = try { withContext(Dispatchers.IO) { archiveExtractSel(af, picks, entries, dest, job) } } finally {
                    FileJobs.end(ctx, job, if (job.cancelled) tr("Cancelled", "İptal edildi") else tr("Done", "Bitti"))
                }
                if (here) { note = tr("Extracted ${files.size}", "${files.size} öğe çıkarıldı"); refresh++ }
                else {
                    // a picked folder is copied as the folder, not as the files inside it: the clipboard holds the top-level picks only
                    val tops = picks.map { p -> File(dest, p.removePrefix(p.substringBeforeLast('/', "")).trimStart('/')) }.filter { it.exists() }.distinct()
                    clip = Clip(tops.ifEmpty { files }, false, once = true); note = tr("Copied ${tops.size.coerceAtLeast(1)}: paste in a folder", "${tops.size.coerceAtLeast(1)} öğe kopyalandı: bir klasörde yapıştır")
                }
            }
        }
        // cut: the picks go to the clipboard as a move (paste them in a folder or an archive), and leave the archive
        // so its space comes back (zip-family only)
        fun arcCut() {
            val af = arcFile ?: return
            val picks = arcSel
            val entries = arcAll.orEmpty()
            val expected = archivePicked(picks, entries).size
            scope.launch {
                val dest = File(ctx.filesDir, "arcclip/${System.nanoTime()}")
                // shortcut: the clipboard keeps the top-level picks only; same-named picks from two folders collide in dest
                val done = withContext(Dispatchers.IO) {
                    val files = archiveExtractSel(af, picks, entries, dest)
                    // only what was written out is removed from the archive: a partial extract removes nothing
                    val r = if (files.size != expected) "partial:${files.size}/$expected" else archiveRemove(af, picks)
                    var tops: List<File>? = null
                    if (r.isEmpty()) tops = picks.map { p -> File(dest, p.removePrefix(p.substringBeforeLast('/', "")).trimStart('/')) }.filter { it.exists() }.distinct()
                    else dest.deleteRecursively()
                    CutResult(tops, r)
                }
                val tops = done.tops
                val res = done.reason
                // the archive cannot lose entries (apk, 7z, rar, a failed rewrite): the picks are taken out into this folder instead,
                // and the compress box opens with them so they can go back into a new archive
                if (res.isNotEmpty() && !res.startsWith("partial")) {
                    val out = withContext(Dispatchers.IO) { archiveExtractSel(af, picks, entries, dir) }
                    arcSel = emptySet()
                    val topFiles = picks.map { p -> File(dir, p.removePrefix(p.substringBeforeLast('/', "")).trimStart('/')) }.filter { it.exists() }.distinct()
                    note = tr("Cannot cut from this archive: ${out.size} extracted here instead", "Bu arşivden kesilemiyor: ${out.size} öğe bunun yerine buraya çıkarıldı")
                    if (topFiles.isNotEmpty()) zipAsk = topFiles
                    refresh++
                    return@launch
                }
                arcSel = emptySet()
                arcRev++
                note = when {
                    res.isEmpty() -> { clip = Clip(tops.orEmpty(), true); tr("Cut $expected: paste in a folder or archive", "$expected öğe kesildi: klasöre ya da arşive yapıştır") }
                    res.startsWith("partial") -> tr("Only some could be extracted, nothing removed (${res.substringAfter(':')})", "Bazı öğeler çıkarılamadı, hiçbiri silinmedi (${res.substringAfter(':')})")
                    res == "apk" -> tr("APK files cannot be cut: removing entries breaks the signature", "APK'lerden kesilemez: imza bozulur")
                    res == "unsupported" -> tr("Cut works on zip files only", "Kesme yalnızca zip dosyalarında çalışır")
                    else -> tr("Could not rewrite the archive: $res", "Arşiv yeniden yazılamadı: $res")
                }
                refresh++
            }
        }
        // paste the clipboard into the archive folder on screen (a cut from a folder takes the originals out after it lands)
        fun arcPaste() {
            val af = arcFile ?: return
            val c = clip ?: return
            val entries = c.files.flatMap { f ->
                val base = f.parentFile
                if (base == null) emptyList() else f.walkTopDown().map { e -> (arcCwd + e.relativeTo(base).path.replace(File.separatorChar, '/')) to e }.toList()
            }
            scope.launch {
                val res = withContext(Dispatchers.IO) { archiveAddZip(af, entries) }
                note = when (res) {
                    "" -> tr("Pasted ${c.files.size} items", "${c.files.size} öğe yapıştırıldı")
                    "unsupported" -> tr("Paste into an archive works on zip files only", "Arşive yapıştırma yalnızca zip dosyalarında çalışır")
                    else -> tr("Could not paste: $res", "Yapıştırılamadı: $res")
                }
                if (res.isEmpty()) {
                    if (c.move) { withContext(Dispatchers.IO) { c.files.forEach { it.deleteRecursively() } }; clip = null }
                    else if (clip === c) clip = null
                    arcRev++
                }
            }
        }
        // delete: the picks leave the archive for good (zip-family only)
        fun arcDelete() {
            val af = arcFile ?: return
            val picks = arcSel
            scope.launch {
                val r = withContext(Dispatchers.IO) { archiveRemove(af, picks) }
                arcSel = emptySet(); arcRev++
                note = when (r) {
                    "" -> tr("Deleted ${picks.size} from the archive", "${picks.size} öğe arşivden silindi")
                    "apk" -> tr("APK files cannot be edited: removing entries breaks the signature", "APK'ler düzenlenemez: imza bozulur")
                    "unsupported" -> tr("Deleting works on zip files only", "Silme yalnızca zip dosyalarında çalışır")
                    else -> tr("Could not rewrite the archive: $r", "Arşiv yeniden yazılamadı: $r")
                }
                refresh++
            }
        }
        arcPasteNow = { arcPaste() }
        val arcBar: @Composable () -> Unit = {
            arcFile?.let { af ->
                ArcSelBar(af, arcAll.orEmpty(), arcCwd, arcSel, scope, clip != null, { arcSel = it }, { arcCopy(it) }, { arcCut() }, { arcPaste() }, { arcDelete() },
                    { shareSheet = it }, { zipAsk = it }, { copyToReq = it to false; copyToPicker.launch(Unit) }, { arcInfo = it }, { note = it }, { arcRev++; refresh++ })
            }
        }
    val selBar: @Composable () -> Unit = {
            // the buttons spread over the whole width of the card (no empty strip on the right); more of them than fit: the row scrolls
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
            val barW = maxWidth
            Row(Modifier.then(if (FilesPrefs.selIcons) Modifier.horizontalScroll(rememberScrollState()).widthIn(min = barW) else Modifier.fillMaxWidth()), horizontalArrangement = if (FilesPrefs.selIcons) Arrangement.spacedBy(4.dp, Alignment.End) else Arrangement.Start, verticalAlignment = Alignment.CenterVertically) {
                DenseSelSquare(T.sub, { sel = emptySet() }) { ExIcon("close", T.sub, 24.dp) }
                Text("${sel.size}", (if (FilesPrefs.selIcons) Modifier.padding(start = 4.dp, end = 8.dp) else Modifier.weight(1f).padding(start = 4.dp)), color = T.text, fontSize = 11.sp, maxLines = 1)
                DenseSelSquare(T.text, { sel = shown.map { it.path }.toSet() }) { ExIcon("selectAll", T.text, 24.dp) }
                // picking for another app: the check sends every selected file back
                if (filePickMany != null) { val files = picked.filter { it.isFile && pickMatches(pickMime, it) }; if (files.isNotEmpty()) DenseSelSquare(Look.accent, { filePickMany(files); sel = emptySet() }, big = true) { ExIcon("check", Look.accent, 24.dp) } }
                // several APKs picked: one button (left of cut) installs them all in one go, in the installer
                if (picked.size >= 2 && picked.all { it.isFile && it.extension.lowercase() in setOf("apk", "xapk", "apks", "apkm") }) DenseSelSquare(Look.accent, {
                    val i = Intent().setClassName(ctx, "com.umutk.pulse.features.InstallActivity").putStringArrayListExtra("apks", ArrayList(picked.map { it.path })).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { ctx.startActivity(i) }; sel = emptySet()
                }, big = true) { ExGlyph(Icons.Outlined.Android, "installer", Look.accent, 24.dp) }
                if (picked.size == 2 && picked.all { it.isFile } && StorageCare.on(ctx, StorageCare.VERIFY)) DenseSelSquare(Look.accent, { verify = picked[0] to picked[1] }, big = true) { ExIcon("compare", Look.accent, 24.dp) }
                DenseSelSquare(T.text, { clip = Clip(picked, true); sel = emptySet(); note = tr("${picked.size} cut", "${picked.size} öğe kesildi") }, big = true) { ExIcon("cut", T.text, 24.dp) }
                Box {
                    DenseSelSquare(T.text, { clip = Clip(picked, false); sel = emptySet(); note = tr("${picked.size} copied", "${picked.size} öğe kopyalandı") }, big = true, onLong = { copyMenu = true }) { ExIcon("copy", T.text, 24.dp) }
                    // held: everything copying does, as the archive button's menu
                    ThemedMenu(copyMenu, { copyMenu = false }) {
                        val items = picked
                        ThemedMenuItem(tr("Copy", "Kopyala"), { copyMenu = false; clip = Clip(items, false); sel = emptySet(); note = tr("${items.size} copied", "${items.size} öğe kopyalandı") }, iconKey = "copy")
                        ThemedMenuItem(tr("Cut", "Kes"), { copyMenu = false; clip = Clip(items, true); sel = emptySet(); note = tr("${items.size} cut", "${items.size} öğe kesildi") }, leading = { FilesIc("cut", com.umutk.pulse.LocalMenuStyle.current.sub, com.umutk.pulse.LocalMenuStyle.current.iconSize) })
                        ThemedMenuItem(tr("Copy to…", "Şuraya kopyala…"), { copyMenu = false; copyToReq = items to false; sel = emptySet(); copyToPicker.launch(Unit) }, iconKey = "folder")
                        ThemedMenuItem(tr("Move to…", "Şuraya taşı…"), { copyMenu = false; copyToReq = items to true; sel = emptySet(); copyToPicker.launch(Unit) }, iconKey = "move")
                        ThemedMenuItem(tr("Duplicate here", "Burada çoğalt"), { copyMenu = false; sel = emptySet(); scope.launch {
                            note = withContext(Dispatchers.IO) { runCatching {
                                items.forEach { f ->
                                    val base = if (f.isDirectory) f.name else f.nameWithoutExtension; val ext = if (f.isDirectory || f.extension.isEmpty()) "" else "." + f.extension
                                    var n = 1; var t: File
                                    do { t = File(f.parentFile, "$base (${if (n == 1) tr("copy", "kopya") else "${tr("copy", "kopya")} $n"})$ext"); n++ } while (t.exists())
                                    if (f.isDirectory) f.copyRecursively(t) else f.copyTo(t)
                                }
                                tr("${items.size} duplicated", "${items.size} öğe çoğaltıldı")
                            }.getOrElse { it.message ?: "Error" } }; refresh++ } }, iconKey = "copy")
                        ThemedMenuItem(tr("Copy path", "Yolu kopyala"), { copyMenu = false; exCopy(ctx, items.joinToString("\n") { it.path }); note = tr("Path copied", "Yol kopyalandı") }, iconKey = "clipboard")
                        ThemedMenuItem(tr("Copy name", "Adı kopyala"), { copyMenu = false; exCopy(ctx, items.joinToString("\n") { it.name }); note = tr("Name copied", "Ad kopyalandı") }, iconKey = "rename")
                    }
                }
                if (canPaste) DenseSelSquare(Look.accent, { sel = emptySet(); doPaste() }, big = true) { ExIcon("paste", Look.accent, 24.dp) }
                // the share button opens the share sheet (files, paths or names); folders in the pick are left out of files and paths
                // Delete one place further left than before (asked by the owner), before Share
                if (!FilesPrefs.selIcons) DenseSelSquare(T.text, { askDelete(picked) }, onLong = { askKeep(picked) }) { ExIcon("delete", T.text, 24.dp) }
                // always in its place (dimmed when only folders are picked), so Rename and Properties never slide along the row
                if (FilesPrefs.selIcons) DenseSelSquare(T.text, { shareSheet = picked }) { ExIcon("share", T.text, 24.dp) }
                else if (picked.isNotEmpty()) DenseSelSquare(T.text, { shareSheet = picked }) { ExIcon("share", T.text, 24.dp) }
                // every other action is an icon of its own (the setting in the top ⋮ menu puts them back in a menu of words). The row has the same places for one file and for several:
                // Rename and Properties stay (dimmed when more than one is picked) and Delete is always the third from the right, so the buttons never move under a finger
                if (FilesPrefs.selIcons) {
                    // Delete one place further left: the fourth from the right, before the archive button
                    DenseSelSquare(T.text, { askDelete(picked) }, onLong = { askKeep(picked) }) { ExIcon("delete", T.text, 24.dp) }
                    Box {
                        DenseSelSquare(T.text, { archiveAction(picked) }) { ExGlyph(Icons.Outlined.FolderZip, "zip", T.text, 24.dp) }
                        ThemedMenu(selArchiveMenu, { selArchiveMenu = false }) {
                            ArchiveExtractMenuItems(
                                selArchiveFiles,
                                selDeletePolicy,
                                onDeletePolicy = { policy ->
                                    selDeletePolicy = policy
                                    selArchiveFiles.forEach { archiveDeletePolicy[it.path] = policy }
                                },
                                onAction = { kind ->
                                    selArchiveMenu = false
                                    sel = emptySet()
                                    runArchiveAction(selArchiveFiles, kind, selDeletePolicy)
                                },
                            )
                        }
                    }
                    val one = picked.singleOrNull()
                    DenseSelSquare(T.text, { if (one != null) { name = one.name; dialog = "rename" to one } else if (picked.size > 1) { bulkRen = picked } }) { ExGlyph(Icons.Outlined.DriveFileRenameOutline, "rename", T.text, 24.dp) }
                    Box(Modifier.alpha(if (one != null) 1f else .3f)) { DenseSelSquare(T.text, { one?.let { f -> propsOf = f } }) { ExGlyph(Icons.Outlined.Info, "info", T.text, 24.dp) } }
                } else Box {
                    DenseSelSquare(T.text, {
                        val archives = archivesIn(picked)
                        val policies = archives.map { archiveDeletePolicy[it.path] ?: ArchiveDeletePolicy.NONE }.distinct()
                        selDeletePolicy = policies.singleOrNull() ?: ArchiveDeletePolicy.NONE
                        selMore = true
                    }) { ExGlyph(Icons.Outlined.MoreVert, "more", T.text, 24.dp) }
                    ThemedMenu(selMore, { selMore = false }) {
                        // the quick actions first, as one row of icons: cut, copy, rename, delete, share
                        Row(Modifier.padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            val mc = com.umutk.pulse.LocalMenuStyle.current.ink
                            @Composable fun q(k: String, on: Boolean = true, long: (() -> Unit)? = null, act: () -> Unit) = Box(Modifier.size(44.dp).alpha(if (on) 1f else .3f).clip(RoundedCornerShape(22.dp)).combinedClickable(enabled = on, onLongClick = long?.let { l -> { selMore = false; l() } }) { selMore = false; act() }, contentAlignment = Alignment.Center) { ExIcon(k, mc, 22.dp) }
                            q("cut") { clip = Clip(picked, true); sel = emptySet(); note = tr("${picked.size} cut", "${picked.size} öğe kesildi") }
                            q("copy") { clip = Clip(picked, false); sel = emptySet(); note = tr("${picked.size} copied", "${picked.size} öğe kopyalandı") }
                            q("rename") { val one = picked.singleOrNull(); if (one != null) { name = one.name; dialog = "rename" to one } else { bulkRen = picked } }
                            q("delete", long = { askKeep(picked) }) { askDelete(picked) }
                            q("share", picked.isNotEmpty()) { shareSheet = picked }
                        }
                        Box(Modifier.fillMaxWidth().padding(vertical = 2.dp).height(1.dp).background(com.umutk.pulse.LocalMenuStyle.current.sub.copy(alpha = .3f)))
                        val archives = archivesIn(picked)
                        if (archives.isEmpty()) {
                            ThemedMenuItem(tr("Compress", "Sıkıştır"), { selMore = false; zipAsk = picked }, icon = Icons.Outlined.FolderZip)
                            if (picked.all { it.isFile && !isFirstPart(it) }) ThemedMenuItem(if (picked.size == 1) tr("Split into parts", "Parçalara böl") else tr("Split each into parts (${picked.size})", "Her birini parçalara böl (${picked.size})"), { selMore = false; splitAsk = picked; sel = emptySet() }, leading = { FilesIc("cut", com.umutk.pulse.LocalMenuStyle.current.sub, com.umutk.pulse.LocalMenuStyle.current.iconSize) })
                        } else {
                            ArchiveExtractMenuItems(
                                archives,
                                selDeletePolicy,
                                onDeletePolicy = { policy ->
                                    selDeletePolicy = policy
                                    archives.forEach { archiveDeletePolicy[it.path] = policy }
                                },
                                onAction = { kind ->
                                    selMore = false
                                    sel = emptySet()
                                    runArchiveAction(archives, kind, selDeletePolicy)
                                },
                            )
                        }
                        // Share is in this menu too, for one file or for several (folders in the pick are left out)
                        if (picked.any { it.isFile }) ThemedMenuItem(tr("Share", "Paylaş"), { selMore = false; shareSheet = picked }, icon = Icons.Outlined.Share)
                        picked.singleOrNull()?.let { f -> ThemedMenuItem(tr("Rename", "Yeniden adlandır"), { selMore = false; name = f.name; dialog = "rename" to f }, icon = Icons.Outlined.DriveFileRenameOutline) }
                        if (picked.size > 1) ThemedMenuItem(tr("Rename all", "Hepsini yeniden adlandır"), { selMore = false; bulkRen = picked }, icon = Icons.Outlined.DriveFileRenameOutline)
                        picked.singleOrNull()?.let { f -> ThemedMenuItem(tr("Properties", "Özellikler"), { selMore = false; propsOf = f }, icon = Icons.Outlined.Info) }
                    }
                }
            }
            }
        }
    // the ⋮ menu: drawn under the ⋮ of the list header, or of the column view (whichever is on screen), so it opens from both
    val ovfMenu: @Composable () -> Unit = {
            val openTool = com.umutk.pulse.LocalOpenTool.current
            val sep: @Composable () -> Unit = { Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(T.line)) }
            ThemedMenu(ovf, { ovf = false }) {
                @Composable fun row(label: String, ic: androidx.compose.ui.graphics.vector.ImageVector, checked: Boolean? = null, act: () -> Unit) =
                    ThemedMenuItem(label, { ovf = false; act() }, icon = ic, checked = checked)
                row(if (FilesPrefs.grid) tr("List", "Liste") else tr("Grid", "Izgara"), if (FilesPrefs.grid) Icons.Outlined.ViewList else Icons.Outlined.GridView) { FilesPrefs.grid = !FilesPrefs.grid; FilesPrefs.save(ctx) }
                val colFit = exColumnsFit()
                row(tr("Columns", "Sütunlar"), Icons.Outlined.ViewColumn, FilesPrefs.columns && colFit) { if (!colFit) { FilesPrefs.columnsAll = true; FilesPrefs.columns = true } else FilesPrefs.columns = !FilesPrefs.columns; FilesPrefs.save(ctx) }
                row(tr("Icons for picked files", "Seçilenler için simgeler"), Icons.Outlined.GridView, FilesPrefs.selIcons) { FilesPrefs.selIcons = !FilesPrefs.selIcons; FilesPrefs.save(ctx) }
                row(tr("Sort", "Sırala"), Icons.Outlined.Sort) { sortMenu = true }
                // said plainly what it does, and kept for the next start
                row(if (showHidden) tr("Hide hidden files", "Gizli dosyaları gizle") else tr("Show hidden files", "Gizli dosyaları göster"), if (showHidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility) {
                    showHidden = !showHidden; FilesPrefs.hidden = showHidden; FilesPrefs.save(ctx)
                }
                row(tr("Sizes and dates", "Boyut ve tarih"), Icons.Outlined.Straighten, showSizes) { showSizes = !showSizes }
                row(tr("Recycle bin", "Çöp kutusu"), Icons.Outlined.Delete) { onTab("bin") }
                // servers, a remote desktop, cloud folders, Google Photos, a Telegram channel (files/remote)
                row(tr("Connect", "Bağlan"), Icons.Outlined.Cloud) { onTab("connect") }
                row(tr("Recent", "Son"), Icons.Outlined.History, recentView) { recentView = !recentView; query = "" }
                row(tr("Empty folders", "Boş klasörler"), Icons.Outlined.FolderOff) { finder = "empty" }
                row(tr("Large files", "Büyük dosyalar"), Icons.Outlined.SdStorage) { finder = "large" }
                row(tr("Same names", "Aynı adlılar"), Icons.Outlined.ContentCopy) { finder = "dupes" }
                // the private (locked) folder: reachable from here, it opens after the unlock
                row(tr("Private folder", "Özel klasör"), Icons.Outlined.VisibilityOff) { go(FilesLock.defaultBox(ctx).path) }
                sep()
                row(tr("Select all", "Tümünü seç"), Icons.Outlined.SelectAll) { sel = shown.map { it.path }.toSet() }
                row(tr("Invert selection", "Seçimi ters çevir"), Icons.Outlined.Deselect) { sel = shown.map { it.path }.toSet() - sel }
                sep()
                row(if (dir.path in marks) tr("Remove bookmark", "Yer imini kaldır") else tr("Add bookmark", "Yer imi ekle"), if (dir.path in marks) Icons.Outlined.Star else Icons.Outlined.StarBorder) { mark(dir.path) }
                row(tr("Home", "Ana klasör"), Icons.Outlined.Home) { go(top.path) }
                row(tr("Refresh", "Yenile"), Icons.Outlined.Refresh) { AppDataFolders.forget(); refresh++ }
                row(tr("Properties", "Özellikler"), Icons.Outlined.Info) { propsOf = dir }
                undoStack.lastOrNull()?.let { u -> row(tr("Undo", "Geri al") + if (undoStack.size > 1) " (${undoStack.size})" else "", Icons.Outlined.Undo) { scope.launch { undoStack = undoStack.dropLast(1); note = withContext(Dispatchers.IO) { exUndo(u) }; goneNow = goneNow - u.moves.map { it.second.path }.toSet(); refresh++ } } }
                sep()
                row(tr("Folder sizes", "Klasör boyutları"), Icons.Outlined.Straighten) { onTab("tree") }
                row(tr("File types", "Dosya türleri"), Icons.Outlined.Category) { onTab("types") }
                row(tr("Cleanup", "Temizlik"), Icons.Outlined.AutoDelete) { onTab("cleanup") }
                row(tr("Clean cache", "Önbelleği temizle"), Icons.Outlined.CleaningServices) { onTab("cache") }
                row(tr("Empty folders", "Boş klasörler"), Icons.Outlined.FolderOff) { finder = "empty" }
                row(tr("Large files", "Büyük dosyalar"), Icons.Outlined.SdStorage) { finder = "large" }
                row(tr("Duplicates", "Kopyalar"), Icons.Outlined.FileCopy) { finder = "dupes" }
                @Composable fun tool(label: String, key: String, act: () -> Unit) = ThemedMenuItem(label, { ovf = false; act() }, iconKey = key)
                if (tabsOn) tool(tr("New tab", "Yeni sekme"), "add") { newTab(here) }
                if (StorageCare.on(ctx, StorageCare.DUAL)) tool(tr("Two folders", "İki klasör"), "columns") { onTab("dual") }
                if (StorageCare.on(ctx, StorageCare.PHOTOS)) tool(tr("Similar and blurry photos", "Benzer ve bulanık fotoğraflar"), "image") { onTab("photos") }
                if (StorageCare.on(ctx, StorageCare.GROWTH)) tool(tr("What grew", "Ne büyüdü"), "sizes") { onTab("grew") }
                if (StorageCare.on(ctx, StorageCare.LEFTOVERS)) tool(tr("Leftovers of removed apps", "Kaldırılan uygulamaların artıkları"), "trash") { onTab("leftovers") }
                row(tr("Settings", "Ayarlar"), Icons.Outlined.Settings) { openTool("files_settings") }
            }
    }
    // the list's scroll, kept out here so the + button can follow it
    val exScroll = rememberScrollState()
    Box(Modifier.fillMaxSize().onPreviewKeyEvent(onKey).focusRequester(rootFr).focusable()) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // the header stays on screen while the list scrolls under it
        Column(Modifier.padding(horizontal = 12.dp)) {
        if (tabsOn && folderTabs.size > 1 && arcFile == null && resultsFor == null) FolderTabStrip(folderTabs, tabAt, top.path, { showTab(it) }, { closeTab(it) }, { newTab(here) })
        // the column view draws its own top row (back, path, filter, ⋮): this one folds away to nothing there, leaving no empty strip with a lone ⋮ (its menu still opens from it)
        val colHead = exColumnsFit() && FilesPrefs.columns && !recentView && arcFile == null && resultsFor == null && !searchOpen && query.isBlank()
        if (standalone) Row(Modifier.then(if (colHead) Modifier.height(0.dp).clipToBounds() else Modifier), verticalAlignment = Alignment.CenterVertically) {
            // declutter: menu, title, search and one overflow menu
            Box(Modifier.size(40.dp).clickable { drawer = true }, contentAlignment = Alignment.Center) { ExGlyph(Icons.Outlined.Menu, "menu", T.text, 24.dp) }
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                // the standalone app has no "Files" title at the top: the status bar clips it
                if (arcFile != null || dir.path != top.path) Text(if (arcFile != null) arcFile!!.name else if (dir.path == top.path) "Files" else dir.name.ifEmpty { "/" }, color = T.text, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (arcFile == null) {
                    val nd = shown.count { it.isDirectory }
                    Text("$nd ${tr("folders", "klasör")}, ${shown.size - nd} ${tr("files", "dosya")}", color = T.sub, fontSize = 12.sp, maxLines = 1)
                }
            }
            // a wide screen: the way back to the columns (the list view's own button; it is also in the menu)
            if (exColumnsFit() && !FilesPrefs.columns) Box(Modifier.size(40.dp).clickable { FilesPrefs.columns = true; FilesPrefs.save(ctx) }, contentAlignment = Alignment.Center) { ExGlyph(Icons.Outlined.ViewColumn, "columns", T.text, 22.dp) }
                        Box {
                Box(Modifier.size(40.dp).clickable { ovf = true }, contentAlignment = Alignment.Center) { ExGlyph(Icons.Outlined.MoreVert, "more", T.text, 22.dp) }
                if (!colHead) ovfMenu()
                if (!colHead) sortUi()
            }
        } else Row(Modifier.then(if (colHead) Modifier.height(0.dp).clipToBounds() else Modifier), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clickable { drawer = true }, contentAlignment = Alignment.Center) { ExGlyph(Icons.Outlined.Menu, "menu", T.text, 24.dp) }
            // files picked: their buttons take the rest of this row (the path bar under it stays as it is)
            if (arcFile != null && arcSel.isNotEmpty()) Box(Modifier.weight(1f).padding(start = 4.dp)) { arcBar() }
            else if (sel.isNotEmpty() && arcFile == null) Box(Modifier.weight(1f).padding(start = 4.dp)) { selBar() } else {
            Spacer(Modifier.weight(1f))
            // tap: the folder sizes of the whole storage; hold: the same tree, opened in the folder you are in
            if (FilesPrefs.analysis) ExToolbar({ onTab(it) }) { k -> if (k == "tree") openTreeAt(dir); onTab(k) }
            val openTool = com.umutk.pulse.LocalOpenTool.current
            if (!full) Box(Modifier.size(36.dp).clickable(onClick = onToggleFull), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.OpenInFull, null, Modifier.size(20.dp), T.sub) }
            }
        }
        // clipboard cue: no longer drawn (paste is on the action bar; the pill took a row of its own)
        if (false) clip?.let { c ->
            Row(Modifier.padding(top = 6.dp).clip(RoundedCornerShape(20.dp)).background(Look.accent.copy(alpha = .16f)).padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (c.move) Icons.Outlined.ContentCut else Icons.Outlined.ContentCopy, null, Modifier.size(16.dp), Look.accent)
                val n = c.files.size
                Text(if (c.move) tr("Cut $n", "$n kesildi") else tr("Copied $n", "$n kopyalandı"), Modifier.padding(horizontal = 8.dp), color = T.text, fontSize = 13.sp)
                if (canPaste) Box(Modifier.size(36.dp).clickable { doPaste() }, contentAlignment = Alignment.Center) { Icon(Icons.Outlined.ContentPaste, null, Modifier.size(20.dp), Look.accent) }
                Box(Modifier.size(36.dp).clickable { clip = null }, contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Close, null, Modifier.size(18.dp), T.sub) }
            }
        }
        }
        // pull the list down from its top to reload it: the drag is counted here, a release past the line refreshes
        var pull by remember { mutableFloatStateOf(0f) }
        // after a release past the line the arrow keeps turning a moment, so the reload is seen
        var pulled by remember { mutableStateOf(false) }
        LaunchedEffect(pulled) { if (pulled) { kotlinx.coroutines.delay(700); pulled = false } }
        val pullLine = with(androidx.compose.ui.platform.LocalDensity.current) { 72.dp.toPx() }
        val pullConn = remember {
            object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
                    if (pull > 0f && available.y < 0f) { val d = maxOf(available.y, -pull); pull += d; return androidx.compose.ui.geometry.Offset(0f, d) }
                    return androidx.compose.ui.geometry.Offset.Zero
                }
                override fun onPostScroll(consumed: androidx.compose.ui.geometry.Offset, available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
                    if (source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput && available.y > 0f) { pull = (pull + available.y * .5f).coerceAtMost(pullLine * 1.5f); return androidx.compose.ui.geometry.Offset(0f, available.y) }
                    return androidx.compose.ui.geometry.Offset.Zero
                }
                override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                    if (pull >= pullLine) { AppDataFolders.forget(); refresh++; pulled = true }
                    pull = 0f
                    return androidx.compose.ui.unit.Velocity.Zero
                }
                // a release with no fling at all still ends the pull (some devices give no fling then)
                override suspend fun onPostFling(consumed: androidx.compose.ui.unit.Velocity, available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                    if (pull >= pullLine) { AppDataFolders.forget(); refresh++; pulled = true }
                    pull = 0f
                    return androidx.compose.ui.unit.Velocity.Zero
                }
            }
        }
        if (pull > 0f) Box(Modifier.fillMaxWidth().height(with(androidx.compose.ui.platform.LocalDensity.current) { pull.toDp() }), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Refresh, null, Modifier.size(22.dp).graphicsLayer { rotationZ = pull / pullLine * 270f; alpha = (pull / pullLine).coerceIn(0f, 1f) }, Look.accent)
        } else if (pulled) Box(Modifier.fillMaxWidth().height(40.dp), contentAlignment = Alignment.Center) {
            androidx.compose.material3.CircularProgressIndicator(Modifier.size(22.dp), color = Look.accent, strokeWidth = 2.dp)
        }
        // the folder you left keeps its place: coming back lands where you were
        SideEffect { ExScroll.live = exScroll }
        // the folder whose list is being put back at its old place (hidden until then)
        var placing by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(Unit) { withContext(Dispatchers.IO) { TempCopies.sweep(ctx) } }
        LaunchedEffect(here) {
            val forDir = here
            val want = ExScroll.memo[forDir] ?: 0
            // the jump back waits for this folder's own rows: the folder just left stayed on screen a moment, the jump landed on its rows, and when they went the list fell back to the top
            // the list stays hidden until it is in place, so the top is not seen first and then the jump
            if (want > 0) placing = forDir
            try {
                snapshotFlow { shownFor == forDir && shownState != null }.first { it }
                // and never over a finger: a scrollTo stopped a fling that had just started (the list "did not glide")
                if (want > 0) { kotlinx.coroutines.withTimeoutOrNull(1500) { snapshotFlow { exScroll.maxValue }.first { it >= want } }; if (!exScroll.isScrollInProgress) exScroll.scrollTo(want.coerceAtMost(exScroll.maxValue)) } else if (!exScroll.isScrollInProgress) exScroll.scrollTo(0)
            } finally { if (placing == forDir) placing = null }
            // kept as it moves, so a file opened and closed (or a turn of the phone) comes back to the same row, not the top
            snapshotFlow { exScroll.value }.collect { v -> if (v > 0 || exScroll.maxValue > 0) ExScroll.memo[forDir] = v }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
        // a wide screen (a tablet turned sideways): columns, as in a file manager of a computer, instead of one list with an empty right side (the list view is one tap away)
        // a folder that opens slides in a little from the right and fades up
        val folderIn = remember { androidx.compose.animation.core.Animatable(1f) }
        LaunchedEffect(here) { if (FilesAnim.on(ctx)) { folderIn.snapTo(0f); folderIn.animateTo(1f, androidx.compose.animation.core.tween(150, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) } }
        // a selection stays in the columns (a hold there used to drop back to the list)
        // the ⋮ of one file or folder with its whole menu: the list rows, the grid tiles and the column view all use this one
        val fileMore: @Composable (File) -> Unit = { f ->
                Box {
                    Box(Modifier.size(36.dp).clickable { menuOf = f }, contentAlignment = Alignment.Center) { MoreIcon(T.sub, 20.dp) }
                    var archiveOpen by remember(f.path) { mutableStateOf(false) }
                val deletePolicy = archiveDeletePolicy[f.path] ?: ArchiveDeletePolicy.NONE
                    // the quick actions are icons on one line; the archive icon opens a menu of its own with every archive job
                    val quick = buildList<Triple<String, String, () -> Unit>> {
                        add(Triple("Cut", "move", { clip = Clip(listOf(f), true) }))
                        add(Triple("Copy", "copy", { clip = Clip(listOf(f), false) }))
                        if (canPaste) add(Triple("Paste", "paste", { doPaste() }))
                        add(Triple("Rename", "rename", { name = f.name; dialog = "rename" to f }))
                        add(Triple("Delete", "delete", { askDelete(listOf(f)) }))
                        // a file that is no archive has one job only (Compress): the menu is skipped and the compress question opens at once
                        add(Triple("Archive", "zip", { if (isArchiveFile(f) || isFirstPart(f)) archiveOpen = true else zipAsk = listOf(f) }))
                    }
                    // the rest, in groups: open, send, folder, details
                    val groups = listOf(
                        buildList<Triple<String, String, () -> Unit>> {
                            add(Triple("Open", "view", { if (f.isDirectory) go(f.path) else openFile(f) }))
                            if (!f.isDirectory && f.length() <= 6_000_000L && (com.umutk.pulse.ofIsText(f) || com.umutk.pulse.extras.code.PulseCode.detect(f.name) != null)) add(Triple("Code editor", "code", { recents = exAddRecent(ctx, f); codeView = f }))
                            if (!f.isDirectory) add(Triple("Open with", "openWith", { if (exHandOver(ctx, f, false)) recents = exAddRecent(ctx, f) else note = "Could not open ${f.name}" }))
                        },
                        buildList<Triple<String, String, () -> Unit>> {
                            add(Triple("Share", "share", { shareSheet = listOf(f) }))
                            if (!f.isDirectory) add(Triple("Save as", "copy", { saveAsFile = f }))
                            // Samsung's Secure Folder (the user 150): the file goes to the same folder there, as Samsung's own Files does (root or Shizuku)
                            if (FilesPrefs.secure && f.path.startsWith("/storage/emulated/0/")) add(Triple("Move to Secure Folder", "lock", {
                                val rel = f.path.removePrefix("/storage/emulated/0/")
                                note = "Moving to Secure Folder…"
                                Thread {
                                    // the Secure Folder is a user of its own; its number is read from the phone (150 on most Samsung phones, but not on all)
                                    val users = com.umutk.pulse.extras.blackout.Privilege.run("pm list users").text
                                    val sfId = Regex("UserInfo\\{(\\d+):(?:Secure Folder|Güvenli Klasör|Secure folder)[^}]*\\}", RegexOption.IGNORE_CASE).find(users)?.groupValues?.get(1) ?: "150"
                                    val dest = "/data/media/$sfId/$rel"
                                    val q = { x: String -> "'" + x.replace("'", "'\\''") + "'" }
                                    val dir = dest.substringBeforeLast('/')
                                    // copied first, checked, and only then is the original removed: a failed step leaves the file where it was (it used to be moved at once and could be lost)
                                    val script = "set -e; mkdir -p " + q(dir) + "; cp -p " + q(f.path) + " " + q(dest) + "; " +
                                        "[ \"$(stat -c %s " + q(f.path) + ")\" = \"$(stat -c %s " + q(dest) + ")\" ]; " +
                                        "chown --reference=" + q(dir) + " " + q(dest) + " 2>/dev/null || true; restorecon " + q(dest) + " 2>/dev/null || true; rm " + q(f.path)
                                    val o = com.umutk.pulse.extras.blackout.Privilege.run(script)
                                    // a failed run removes the half copy and nothing else
                                    if (o.code != 0) com.umutk.pulse.extras.blackout.Privilege.run("rm -f " + q(dest))
                                    // the gallery and the other media lists still hold the file's old row: scanning the path that is gone removes it
                                    if (o.code == 0) runCatching { android.media.MediaScannerConnection.scanFile(ctx, arrayOf(f.path), null, null) }
                                    android.os.Handler(android.os.Looper.getMainLooper()).post { if (o.code == 0) refresh++; note = if (o.code == 0) "Moved to Secure Folder: $rel" else "Not moved (Secure Folder needs root, or Shizuku with access); the file is where it was" }
                                }.start()
                            }))
                        },
                        buildList<Triple<String, String, () -> Unit>> {
                            if (f.isDirectory) {
                                add(Triple(if (f.path in marks) "Remove bookmark" else "Add bookmark", "bookmark", { mark(f.path) }))
                                add(Triple("Create shortcut", "link", { mark(f.path) }))
                            }
                        },
                        listOf(Triple("Properties", "info", { propsOf = f })),
                    ).filter { it.isNotEmpty() }
                    // the actions of the menu as the user set them (Settings > File menu): each one an icon (rows of five) or a word (the list under the icons), or hidden
                    val byLabel = (quick + groups.flatten()).associateBy { it.first }
                    fun bg(job: () -> String) { scope.launch { note = withContext(Dispatchers.IO) { runCatching { job() }.getOrElse { it.message ?: "Error" } }; refresh++ } }
                    val acts: Map<String, () -> Unit> = buildMap {
                        byLabel["Cut"]?.let { put("cut", it.third) }; byLabel["Copy"]?.let { put("copy", it.third) }
                        byLabel["Rename"]?.let { put("rename", it.third) }; byLabel["Delete"]?.let { put("delete", it.third) }; byLabel["Archive"]?.let { put("archive", it.third) }
                        byLabel["Properties"]?.let { put("info", it.third) }; byLabel["Create shortcut"]?.let { put("shortcut", it.third) }
                        (byLabel["Add bookmark"] ?: byLabel["Remove bookmark"])?.let { put("bookmark", it.third) }
                        byLabel["Share"]?.let { put("share", it.third) }; byLabel["Open with"]?.let { put("openWith", it.third) }; byLabel["Save as"]?.let { put("saveAs", it.third) }
                        byLabel["Move to Secure Folder"]?.let { put("secure", it.third) }; byLabel["Code editor"]?.let { put("code", it.third) }
                        put("copyPath") { exCopy(ctx, f.path); note = tr("Path copied", "Yol kopyalandı") }
                        put("copyName") { exCopy(ctx, f.name); note = tr("Name copied", "Ad kopyalandı") }
                        put("duplicate") { bg {
                            val base = if (f.isDirectory) f.name else f.nameWithoutExtension; val ext = if (f.isDirectory || f.extension.isEmpty()) "" else "." + f.extension
                            var n = 1; var t: File
                            do { t = File(f.parentFile, "$base (${if (n == 1) tr("copy", "kopya") else "${tr("copy", "kopya")} $n"})$ext"); n++ } while (t.exists())
                            if (f.isDirectory) f.copyRecursively(t) else f.copyTo(t); tr("Made ${t.name}", "${t.name} yapıldı")
                        } }
                        put("hide") { hideAsk = f }
                        if (f.isDirectory) put("lock") { if (FilesLock.isLocked(f.path)) FilesLock.ask(ctx, f.path) { note = FilesLock.toggle(ctx, f); refresh++ } else { note = FilesLock.toggle(ctx, f); refresh++ } }
                        if (!FilesLock.isLocked(f.path)) put("moveLocked") {
                            val boxes = FilesLock.locked.map(::File).filter { it.isDirectory && !f.path.startsWith(it.path + "/") && it.path != f.path }
                            if (boxes.size > 1) lockPick = f else bg { val b = boxes.firstOrNull() ?: FilesLock.defaultBox(ctx); FilesLock.moveInto(ctx, f, b) }
                        }
                        if (f.isFile) put("checksum") { bg {
                            val md = java.security.MessageDigest.getInstance("SHA-256"); f.inputStream().use { i -> val buf = ByteArray(1 shl 16); while (true) { val r = i.read(buf); if (r < 0) break; md.update(buf, 0, r) } }
                            val hex = md.digest().joinToString("") { "%02x".format(it) }
                            android.os.Handler(android.os.Looper.getMainLooper()).post { exCopy(ctx, hex) }; "SHA-256: $hex"
                        } }
                        put("touch") { bg { if (f.setLastModified(System.currentTimeMillis())) tr("Date set to now", "Tarih şimdi yapıldı") else tr("Not changed", "Değişmedi") } }
                        if (f.isFile) put("intoFolder") { bg {
                            var d = File(f.parentFile, f.nameWithoutExtension.ifEmpty { f.name }); var n = 2
                            while (d.exists()) { d = File(f.parentFile, "${f.nameWithoutExtension} $n"); n++ }
                            if (if (d.mkdirs() && f.renameTo(File(d, f.name))) { FilesKeep.moved(f, File(d, f.name)); true } else false) tr("Moved into ${d.name}", "${d.name} klasörüne taşındı") else tr("Not moved", "Taşınmadı")
                        } }
                        if (f.isFile) put("useAs") { runCatching {
                            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
                            ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_ATTACH_DATA).setDataAndType(uri, ctx.contentResolver.getType(uri) ?: "*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), tr("Use as", "Farklı kullan")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }.onFailure { note = tr("No app can use it", "Kullanabilecek uygulama yok") } }
                        put("calcSize") { bg { "${f.name}: " + exSize(if (f.isDirectory) f.walkTopDown().filter { it.isFile }.sumOf { it.length() } else f.length()) } }
                        f.parentFile?.let { par -> if (par.path != dir.path) put("openParent") { go(par.path) } }
                        // the private (locked) folder itself: opens after the unlock
                        put("private") { go(FilesLock.defaultBox(ctx).path) }
                        if (tabsOn && f.isDirectory) put("newTab") { newTab(f.path) }
                        if (f.isFile && StorageCare.on(ctx, StorageCare.VERIFY)) put("verify") { verify = f to null }
                        if (StorageCare.on(ctx, StorageCare.CHMOD) && chmodAvailable()) put("chmod") { chmodOf = f }
                        put("never") {
                            if (f.path in StorageCare.never(ctx)) { StorageCare.removeNever(ctx, f.path); note = tr("Cleaning may touch it again", "Temizlik artık dokunabilir") }
                            else { StorageCare.addNever(ctx, f.path); note = tr("Cleaning will never touch it", "Temizlik buna asla dokunmayacak") }
                        }
                    }
                    // Copy always leads the menu
                    val chosen = FilesPrefs.menuActs.split(',').filter { it.isNotBlank() }.mapNotNull { e -> val k = e.substringBefore(':'); acts[k]?.let { Triple(k, e.endsWith(":w"), it) } }.sortedBy { if (it.first == "copy") 0 else 1 }
                    // a held icon writes its name over the row in the menu's own text colour (as Info, Cut, Copy); Copy held on a folder opens its copy choices in this same menu
                    var hintK by remember(f.path) { mutableStateOf<String?>(null) }
                    var copyAsk by remember(f.path) { mutableStateOf(false) }
                    LaunchedEffect(hintK) { if (hintK != null) { kotlinx.coroutines.delay(1600); hintK = null } }
                    ThemedMenu(menuOf == f, { menuOf = null; copyAsk = false }) {
                        val st = com.umutk.pulse.LocalMenuStyle.current
                        if (copyAsk) {
                            // the copy choices as icons on one line: the menu keeps the width of the ⋮ menu; a held icon names itself
                            var copyHint by remember(f.path) { mutableStateOf<String?>(null) }
                            LaunchedEffect(copyHint) { if (copyHint != null) { kotlinx.coroutines.delay(1600); copyHint = null } }
                            Text(copyHint ?: tr("Copy", "Kopyala"), color = if (copyHint != null) st.ink else st.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                            Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                // a file: its path or its name; a folder: its path or its tree
                                if (!f.isDirectory) listOf<Triple<String, String, () -> Unit>>(
                                    Triple("link", tr("Copy path", "Yolu kopyala"), { menuOf = null; copyAsk = false; exCopy(ctx, f.path); note = tr("Path copied", "Yol kopyalandı") }),
                                    Triple("ext", tr("Copy name", "Adı kopyala"), { menuOf = null; copyAsk = false; exCopy(ctx, f.name); note = tr("Name copied", "Ad kopyalandı") }),
                                ) else listOf<Triple<String, String, () -> Unit>>(
                                    Triple("link", tr("Copy path", "Yolu kopyala"), { menuOf = null; copyAsk = false; exCopy(ctx, f.path); note = tr("Path copied", "Yol kopyalandı") }),
                                    Triple("folder", tr("Copy tree (names)", "Ağacı kopyala (adlar)"), { menuOf = null; copyAsk = false; scope.launch { exCopy(ctx, withContext(Dispatchers.IO) { exTree(f) }); note = tr("Tree copied", "Ağaç kopyalandı") } }),
                                    Triple("copy", tr("Copy tree (paths)", "Ağacı kopyala (yollar)"), { menuOf = null; copyAsk = false; scope.launch { exCopy(ctx, withContext(Dispatchers.IO) { exTreePaths(f) }); note = tr("Paths copied", "Yollar kopyalandı") } }),
                                ).forEach { (ic, label, go) ->
                                    Box(Modifier.size(42.dp).clip(androidx.compose.foundation.shape.CircleShape).combinedClickable(onLongClick = { copyHint = label }, onClick = go), contentAlignment = Alignment.Center) { ExIcon(ic, st.ink, 20.dp) }
                                }
                            }
                            return@ThemedMenu
                        }
                        hintK?.let { Text(FilesPrefs.menuName(it), color = st.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) }
                        @Composable fun iconRow(items: List<Triple<String, Boolean, () -> Unit>>) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                items.forEach { (k, _, act) ->
                                    val label = FilesPrefs.menuName(k)
                                    Box(Modifier.size(42.dp).clip(androidx.compose.foundation.shape.CircleShape)
                                        .combinedClickable(onLongClick = {
                                            // Copy held: the copy choices in this same menu (a file: its path or its name; a folder: its path or its tree, every folder and file name under it)
                                            if (k == "copy") copyAsk = true
                                            // Delete held: lock this one against deletion (or unlock it)
                                            else if (k == "delete") { menuOf = null; askKeep(listOf(f)) }
                                            else hintK = k
                                        }, onClick = { menuOf = null; act() }), contentAlignment = Alignment.Center) {
                                        if (k == "secure" || k == "moveLocked") Box(contentAlignment = Alignment.Center) {
                                            // a padlock with an arrow going in: the file moves into the Secure Folder
                                            ExIcon("lock", st.ink, 18.dp)
                                            Box(Modifier.align(Alignment.BottomEnd).size(12.dp).clip(androidx.compose.foundation.shape.CircleShape).background(st.ink), contentAlignment = Alignment.Center) { ExIcon("forward", st.bg, 9.dp) }
                                        }
                                        else ExIcon(if (T.id == "win11") W11_KEY[k] ?: FilesPrefs.menuIcon(k) else FilesPrefs.menuIcon(k), if (k == "archive") Look.accent else st.ink, 20.dp)
                                    }
                                }
                            }
                        }
                        // a last row of one icon alone goes up into the first row (the rows hold up to seven then)
                        val icons = chosen.filter { !it.second }.chunked(6).toMutableList().also { r -> if (r.size > 1 && r.last().size == 1) { val one = r.removeAt(r.lastIndex); r[0] = one + r[0] } }
                        icons.forEachIndexed { i, r -> if (i > 0) Box(Modifier.fillMaxWidth().padding(vertical = 2.dp).height(1.dp).background(st.sub.copy(alpha = .25f))); iconRow(r) }
                        val words = chosen.filter { it.second }
                        if (words.isNotEmpty()) {
                            if (icons.isNotEmpty()) Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(st.sub.copy(alpha = .25f)))
                            words.forEach { (k, _, act) -> ThemedMenuItem(FilesPrefs.menuName(k), { menuOf = null; act() }, leading = { ExIcon(FilesPrefs.menuIcon(k), st.sub, 18.dp) }) }
                        }
                    }
                    // every archive job in one place: compress, and for an archive open / extract / add / info, for a split file join the parts
                    ThemedMenu(archiveOpen, { archiveOpen = false }) {
                        if (isArchiveFile(f)) {
                            ArchiveExtractMenuItems(
                                listOf(f),
                                deletePolicy,
                                onDeletePolicy = { archiveDeletePolicy[f.path] = it },
                                onAction = { kind ->
                                    archiveOpen = false
                                    runArchiveAction(listOf(f), kind, archiveDeletePolicy[f.path] ?: ArchiveDeletePolicy.NONE)
                                },
                            )
                        } else ThemedMenuItem("Compress", { archiveOpen = false; zipAsk = listOf(f) }, leading = { FilesIc("zip", com.umutk.pulse.LocalMenuStyle.current.sub, com.umutk.pulse.LocalMenuStyle.current.iconSize) })
                        // an archive has Split in its own entries already
                        if (f.isFile && !isFirstPart(f) && !isArchiveFile(f)) ThemedMenuItem(tr("Split into parts", "Parçalara böl"), { archiveOpen = false; splitAsk = listOf(f) }, leading = { FilesIc("cut", com.umutk.pulse.LocalMenuStyle.current.sub, com.umutk.pulse.LocalMenuStyle.current.iconSize) })
                        if (isFirstPart(f)) {
                            ThemedMenuItem(tr("Join parts", "Parçaları birleştir"), { archiveOpen = false; scope.launch { note = withContext(Dispatchers.IO) { joinParts(f, ctx) }; refresh++ } }, leading = { FilesIc("zip", com.umutk.pulse.LocalMenuStyle.current.sub, com.umutk.pulse.LocalMenuStyle.current.iconSize) })
                        }
                    }
                }
        }
        val columnsNow = exColumnsFit() && FilesPrefs.columns && !recentView && arcFile == null && resultsFor == null && !searchOpen && query.isBlank()
        if (columnsNow) ExColumnsPane(dir, top, showHidden, onGo = { go(it) }, onOpen = { openFile(it) }, onList = { FilesPrefs.columns = false; FilesPrefs.save(ctx) }, onMenu = { drawer = true }, filter = filtNow, onFilter = { sortMenu = true }, sort = sort,
            sel = sel, refresh = refresh, selBar = selBar, setSel = { sel = it }, onToggle = { f -> sel = if (f.path in sel) sel - f.path else sel + f.path },
            onSelect = { f -> sel = sel + f.path }, onMore = { ovf = true }, moreMenu = ovfMenu, sortMenuUi = sortUi, fileMore = fileMore, onBack = { val p = File(here).parentFile; if (here != top.path && p != null) go(p.path) else { FilesPrefs.columns = false; FilesPrefs.save(ctx) } })
        else Column(Modifier.fillMaxSize().graphicsLayer { alpha = 0.5f + 0.5f * folderIn.value; translationX = (1f - folderIn.value) * 16.dp.toPx(); compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha }.onGloballyPositioned { ExScroll.viewTop = it.positionInRoot().y }.nestedScroll(pullConn).verticalScroll(exScroll).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        // the bookmarked folders as a row of chips above the list: off by default (it took room at the top; they are in the menu), a setting turns it on
        if (FilesPrefs.barMarks && bookmarks.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            bookmarks.forEach { p -> PChip(here == p, if (p == top.path) "Storage" else File(p).name) { go(p) } }
        }
        // hold anywhere on the card and slide: a loading-style bar along its bottom sets the item size (left = smaller, right = larger);
        // the path and the buttons stay on screen while it runs
        var sizing by remember { mutableStateOf(false) }
        // the path bar stays at the top while the list scrolls under it (it used to scroll away with the files); its own place in the list is read before the shift
        var pathTop by remember { mutableStateOf(0f) }
        ExPathCard(Modifier.onPlaced { pathTop = it.positionInParent().y }.zIndex(1f).graphicsLayer { translationY = (exScroll.value - pathTop).coerceAtLeast(0f) }.sizeDrag(ctx) { sizing = it }.sizeOverlay(sizing, T.panel, Look.accent)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (dir != top || arcFile != null) Box(Modifier.clickable { if (arcFile != null) { if (arcCwd.isEmpty()) arcFile = null else arcCwd = arcCwd.trimEnd('/').substringBeforeLast('/', "").let { if (it.isEmpty()) "" else "$it/" } } else go((dir.parentFile ?: top).path) }) { FilesIc("chevron", T.text, 22.dp, Modifier.rotate(180f)) }
                val cur = buildList<Triple<String, String, () -> Unit>> {
                    val inTop = dir.path == top.path || dir.path.startsWith(top.path + "/")
                    val base = if (inTop) top.path else ""
                    add(Triple("d:" + base, if (!inTop) "/" else if (top.path == android.os.Environment.getExternalStorageDirectory().path || top.name == "0") tr("Internal storage", "Dahili depolama") else top.name, { go(base.ifEmpty { "/" }) }))
                    var acc = base
                    dir.path.removePrefix(base).split('/').filter { it.isNotEmpty() }.forEach { n -> acc += "/$n"; val q = acc; add(Triple("d:$q", n, { go(q) })) }
                    arcFile?.let { af ->
                        // a forward crumb after going back reopens the archive too (arcFile is cleared by go)
                        add(Triple("a:" + af.path, af.name, { arcFile = af; arcCwd = "" }))
                        var c = ""
                        arcCwd.split('/').filter { it.isNotEmpty() }.forEach { n -> c += "$n/"; val q = c; add(Triple("c:$q", n, { arcFile = af; arcCwd = q })) }
                    }
                }
                // forward trail: stepping back keeps the deeper segments (dimmed); a different folder replaces it
                val hold = remember { arrayOf(listOf<Triple<String, String, () -> Unit>>()) }
                val trail = if (hold[0].size >= cur.size && cur.indices.all { hold[0][it].first == cur[it].first }) hold[0] else cur
                hold[0] = trail
                // the whole path as text: a hold on a segment copies the path up to it (inside an archive: the archive and the folder in it) and offers the ⋮ menu's copy choices for a folder
                fun pathOf(key: String): String = when {
                    key.startsWith("d:") -> key.removePrefix("d:").ifEmpty { "/" }
                    key.startsWith("a:") -> key.removePrefix("a:")
                    else -> (arcFile?.path ?: "") + "/" + key.removePrefix("c:").trimEnd('/')
                }
                val copyPath: (String) -> Unit = { t ->
                    exCopy(ctx, t)
                    note = tr("Path copied", "Yol kopyalandı")
                }
                // a folder of the phone gets the same choices as Copy held in the ⋮ menu (its full path, or its tree); a folder inside an archive is copied at once
                fun copyAt(key: String) {
                    val p = pathOf(key)
                    if (key.startsWith("d:") && File(p).isDirectory) ExCopyTree.dir = File(p) else copyPath(p)
                }
                ExCrumbs(trail.map { it.second to it.third }, cur.lastIndex, Modifier.weight(1f).padding(horizontal = 4.dp).pointerInput(Unit) {
                    // five quick taps on the path: the hidden way into the locked folders (their own lock is still asked)
                    awaitEachGesture { awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial); if (FilesLock.secretTap()) FilesLock.locked.firstOrNull { File(it).isDirectory }?.let { go(it) } }
                }, trail.map { it.first }) { copyAt(it) }
                if (!standalone) {
                    Box {
                        // hold: the folder sizes tree, opened in the folder on screen
                        ExAct(listOf("sortName", "sortSize", "sortDate")[sort / 2], if (here in folderSort) Look.accent else T.sub, if (sort % 2 == 1) 180f else 0f,
                            onLong = { if (arcFile == null && !RootFs.needsRoot(dir.path)) { openTreeAt(dir); onTab("tree") } }) { sortMenu = true }
                        if (filt != "all") Box(Modifier.align(Alignment.TopEnd).padding(top = 1.dp, end = 3.dp).size(7.dp).background(Look.accent, CircleShape))
                        sortUi()
                    }
                    undoStack.lastOrNull()?.let { u ->
                        ExAct("undo", Look.accent) {
                            scope.launch {
                                undoStack = undoStack.dropLast(1)
                                note = withContext(Dispatchers.IO) { exUndo(u) }
                                goneNow = goneNow - u.moves.map { it.second.path }.toSet()
                                undoAt = System.currentTimeMillis()
                                refresh++
                            }
                        }
                    }
                    // list or grid, icon shows the one a tap switches to (same convention as the standalone app's overflow row)
                    Box {
                        ExAct("view", if (viewOwn != null) Look.accent else T.sub) { viewMenu = true }
                        ThemedMenu(viewMenu, { viewMenu = false }) {
                            val cur = viewNow
                            fun pick(m: Int) {
                                viewMenu = false
                                if (viewOwn != null) { viewDir = viewDir + (here to m); exWriteViewMap(ctx, viewDir) }
                                else {
                                    FilesPrefs.grid = m == 1; detailAll = m == 2; FilesPrefs.save(ctx); exWriteInt(ctx, "ex_detail", if (m == 2) 1 else 0)
                                    // the choice is for every folder: the folders that had a view of their own (set with "Only for this folder") follow it too
                                    if (viewDir.isNotEmpty()) { viewDir = emptyMap(); exWriteViewMap(ctx, viewDir) }
                                }
                            }
                            ThemedMenuItem(tr("List", "Liste"), { pick(0) }, checked = cur == 0)
                            ThemedMenuItem(tr("Grid", "Izgara"), { pick(1) }, checked = cur == 1)
                            ThemedMenuItem(tr("Detailed list", "Detaylı liste"), { pick(2) }, checked = cur == 2)
                            Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(com.umutk.pulse.LocalMenuStyle.current.sub.copy(alpha = .3f)))
                            ThemedMenuItem(tr("Item count in folders here", "Burada klasör öğe sayısı"), {
                                viewMenu = false
                                countDir = if (countOwn != null) countDir - here else countDir + (here to (if (countNow) 0 else 1))
                                exWriteCountMap(ctx, countDir)
                            }, checked = countNow)
                            ThemedMenuItem(tr("Names only here", "Burada yalnızca isim"), {
                                viewMenu = false
                                namesDir = if (namesOnly) namesDir - here else namesDir + here
                                exWriteNamesSet(ctx, namesDir)
                            }, checked = namesOnly)
                            ThemedMenuItem(if (dir.path in marks) tr("Remove bookmark", "Yer imini kaldır") else tr("Add bookmark", "Yer imi ekle"), { viewMenu = false; mark(dir.path) }, checked = dir.path in marks)
                            ThemedMenuItem(tr("Only for this folder", "Yalnızca bu klasör"), {
                                viewDir = if (viewOwn != null) viewDir - here else viewDir + (here to cur)
                                exWriteViewMap(ctx, viewDir)
                            }, checked = viewOwn != null)
                        }
                    }
                    ExAct("home", T.text) { go(top.path) }
                }
                // paste sits outside the standalone check, so the Files app shows it too; inside an archive it writes into the archive
                if (arcFile != null) { if (clip != null) ExAct("paste", Look.accent) { arcPaste() } }
                else if (canPaste) ExAct("paste", Look.accent) { doPaste() }
            }
        }
        // compressions still running (they go on when this screen closes) and the result of the last one
        val zipJobs by ZipJobs.jobs.collectAsState()
        val zipEnd by ZipJobs.last.collectAsState()
        LaunchedEffect(zipEnd) { if (zipEnd.isNotEmpty()) { note = zipEnd; ZipJobs.clearLast(); refresh++ } }
        zipJobs.forEach { ZipProgressLine(it) }
        FileJobLines()
        if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 12.sp)
        if (rootErr == StorageFuse.message() && Shell.root == true) Text(tr("Repair", "Onar"), color = T.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 6.dp).clip(RoundedCornerShape(8.dp)).clickable { scope.launch(Dispatchers.IO) { StorageFuse.repair(ctx) } }.padding(horizontal = 12.dp, vertical = 6.dp))
        if (shown.isEmpty() && listingReady && arcFile == null) Text(if (recentView) "No recent files" else if (RootFs.needsRoot(here) && (!canRoot || Shell.root != true)) tr("Root is needed to list this folder", "Bu klasörü listelemek için root gerekir") else if (rootErr.isNotEmpty()) rootErr else "No files here", color = T.sub, fontSize = 13.sp)
        val item: @Composable (File) -> Unit = { f ->
            val grid = gridNow
            val isz = (24 + FilesPrefs.icon.coerceIn(0, 9) * 5).let { if (grid) it * 3 / 2 else it }
            // the names grow with the icons (list rows, and the tiles of the grid)
            val ts = (isz / 40f).coerceIn(1f, 1.5f)
            val tsg = (isz / 60f).coerceIn(1f, 1.6f)
            val shownName = if (!FilesPrefs.ext && !f.isDirectory) f.nameWithoutExtension.ifEmpty { f.name } else f.name
            val isMark = f.path in marks
            val isPicked = f.path in sel
            val cutA = if (clip?.let { it.move && f in it.files } == true) .5f else 1f
            val copied = clip?.let { !it.move && f in it.files } == true
            // folders keep their card; files are plain rows in a list
            val rowBody: @Composable () -> Unit = {
                // one row: the name on the left, the three dots (menu) on the right of the same line
                val more: @Composable () -> Unit = { fileMore(f) }
                // picking for another app that wants one kind of file: the files of other kinds are greyed out
                val dimmed = filePick != null && !pickMatches(pickMime, f)
                if (grid) Box(Modifier.fillMaxWidth().alpha(if (dimmed) .32f else 1f).padding(vertical = 2.dp).background(if (isPicked) Look.accent.copy(alpha = .18f) else if (f.path == fresh) Look.accent.copy(alpha = freshGlow.value) else Color.Transparent, SEL_SHAPE)) {
                    Column(Modifier.fillMaxWidth().combinedClickable(
                    onClick = { if (sel.isNotEmpty()) toggle(f.path) else if (f.isDirectory) go(f.path) else openFile(f) }), horizontalAlignment = Alignment.CenterHorizontally) {
                    // an app's data folder shows that app's icon; other folders keep the folder icon
                    val thumb = if (f.isDirectory) AppDataFolders.icon(ctx, f.path) else (exThumb(f) ?: exPreview(f))
                    ExBadged(f, isz.dp) {
                        // one rounded square for every file: the picture when there is one, the type icon on the panel colour otherwise
                        val square = RoundedCornerShape(percent = 22)
                        if (thumb != null) Image(thumb, null, Modifier.size(isz.dp).clip(square), contentScale = ContentScale.Crop, filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium)
                        else Box(Modifier.size(isz.dp).clip(square).background(T.panel), contentAlignment = Alignment.Center) {
                            if (f.isDirectory) ExFolderIcon(f, Look.accent, (isz * 11 / 20).dp) else ExIcon("filetypes", Look.accent, (isz * 11 / 20).dp)
                        }
                    }
                    Text(shownName, Modifier.fillMaxWidth().padding(top = 4.dp), color = T.text, fontSize = (12 * tsg).sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                    Box(Modifier.align(Alignment.TopEnd)) { more() }
                }
                // the pick pill is thicker than the row's content (4 dp above and below it); the gaps between rows stay small
                else Row(Modifier.fillMaxWidth().alpha(if (dimmed) .32f else 1f).padding(horizontal = 6.dp, vertical = 1.dp).background(if (isPicked) Look.accent.copy(alpha = .18f) else if (f.path == fresh) Look.accent.copy(alpha = freshGlow.value) else Color.Transparent, SEL_SHAPE).padding(vertical = 2.dp).heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).heightIn(min = 44.dp).combinedClickable(
                    onClick = { if (sel.isNotEmpty()) toggle(f.path) else if (f.isDirectory) go(f.path) else openFile(f) }), verticalAlignment = Alignment.CenterVertically) {
                    // an app's data folder shows that app's icon; other folders keep the folder icon
                    val thumb = if (f.isDirectory) AppDataFolders.icon(ctx, f.path) else (exThumb(f) ?: exPreview(f))
                    // held, the picture beside the name grows into a big preview (a folder shows where it is and what is in it); let go, it goes back
                    var peeking by remember(f.path) { mutableStateOf(false) }
                    // a hold only shows the preview (it never picks the row: the list's hold-and-slide picker sees ExPeekHold and stays out); letting go closes it
                    Box(Modifier.pointerInput(f.path, sel.isEmpty()) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            var timedOut = true
                            val up = withTimeoutOrNull(ExPeekHold.DELAY) { waitForUpOrCancellation().also { timedOut = false } }
                            if (!timedOut) {
                                if (up != null) { up.consume(); if (sel.isNotEmpty()) toggle(f.path) else if (f.isDirectory) go(f.path) else openFile(f) }
                                return@awaitEachGesture
                            }
                            // one preview at a time: a new one takes the place of any other
                            ExPeekHold.on = true; ExPeekHold.path = f.path; peeking = true
                            // a held folder is also indexed in the background, so a search inside it answers from memory
                            if (f.isDirectory) exIndexFolder(ctx, f)
                            try {
                                do { val e = awaitPointerEvent(); e.changes.forEach { it.consume() } } while (e.changes.any { it.pressed })
                            } finally { peeking = false; ExPeekHold.on = false; if (ExPeekHold.path == f.path) ExPeekHold.path = null }
                        }
                    }) {
                        ExBadged(f, maxOf(isz, 40).dp) {
                            if (thumb != null) Image(thumb, null, Modifier.size(maxOf(isz, 40).dp).clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop, filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium)
                            else if (f.isDirectory) ExFolderIcon(f, Look.accent, (isz * 11 / 20).dp) else ExIcon("filetypes", Look.accent, (isz * 11 / 20).dp)
                        }
                        if (peeking && ExPeekHold.path == f.path) {
                            // Back closes the preview
                            androidx.activity.compose.BackHandler { peeking = false; ExPeekHold.path = null }
                            ExPeek(f, top)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                        Text(shownName, color = T.text, fontSize = (16 * ts).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val sub = if (namesOnly && !detailNow) "" else when {
                            found != null -> exRel(f, top)
                            !f.isDirectory && (showSizes || detailNow) -> (if (detailNow) f.extension.uppercase().takeIf { it.isNotEmpty() }?.let { "$it  ·  " } ?: "" else "") + exInfoParts(false, 0, f.length(), f.lastModified(), all = detailNow)
                            // the folder's own total size was already measured in the background either way (dirSizes above); it just was not shown
                            // outside the standalone app — now the embedded Files tab gets it too
                            // a folder listed through root: the date and its size from du (the count is not read)
                            f is RootFile && f.isDirectory && (showSizes || detailNow) -> exInfoParts(true, 0, dirSizes[f.path], f.lastModified(), false, all = detailNow)
                            f.isDirectory && (showSizes || detailNow) && !f.path.startsWith("/data") -> exInfoParts(true, dirCounts[f.path] ?: 0, dirSizes[f.path], f.lastModified(), (countNow || detailNow) && f.path in dirCounts, all = detailNow)
                            else -> ""
                        }
                        if (sub.isNotEmpty()) Text(sub, color = T.sub, fontSize = (11 * ts).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                more()
                }
            }
            if (standalone) {
                // same row for folders and files; optional card look (own background, rounded, 2dp gaps)
                if (FilesPrefs.cards) {
                    val base = if (FilesLook.theme == "amoled") Color(0xFF0A0A0A) else T.panel
                    val bgc = if (FilesPrefs.alt && shownNow.indexOf(f) % 2 == 1) T.text.copy(alpha = .05f).compositeOver(base) else base
                    Box(Modifier.fillMaxWidth().padding(vertical = 1.dp).clip(RoundedCornerShape(listOf(8, 14, 22)[FilesPrefs.radius.coerceIn(0, 2)].dp)).background(bgc).padding(horizontal = 10.dp, vertical = 2.dp)) { Box(Modifier.alpha(cutA)) { rowBody(); if (copied) Icon(Icons.Outlined.ContentCopy, null, Modifier.align(Alignment.TopEnd).padding(end = 40.dp).size(12.dp), Look.accent) } }
                } else Box(Modifier.fillMaxWidth().padding(vertical = 1.dp)) { Box(Modifier.alpha(cutA)) { rowBody(); if (copied) Icon(Icons.Outlined.ContentCopy, null, Modifier.align(Alignment.TopEnd).padding(end = 40.dp).size(12.dp), Look.accent) } }
            } else if (f.isDirectory && (FilesPrefs.folderCards || !T.material)) ExPathCard(Modifier.fillMaxWidth()) { Box(Modifier.alpha(cutA)) { rowBody(); if (copied) Icon(Icons.Outlined.ContentCopy, null, Modifier.align(Alignment.TopEnd).padding(end = 40.dp).size(12.dp), Look.accent) } } else Box(Modifier.fillMaxWidth().padding(vertical = 1.dp)) { Box(Modifier.alpha(cutA)) { rowBody(); if (copied) Icon(Icons.Outlined.ContentCopy, null, Modifier.align(Alignment.TopEnd).padding(end = 40.dp).size(12.dp), Look.accent) } }
        }
        arcFile?.let { af ->
            val all = arcAll
            val rows = remember(all, arcCwd, sort) { arcSorted(childrenOf(all.orEmpty(), arcCwd), sort) }
            val fmt = remember { java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT) }
            if (all == null) Text(tr("Reading…", "Okunuyor…"), color = T.sub, fontSize = 13.sp)
            else if (rows.isEmpty()) Text(tr("Empty", "Boş"), color = T.sub, fontSize = 13.sp)
            // shortcut: only the first 400 rows of an archive folder are drawn, a lazy list is the upgrade
            rows.take(400).forEach { r ->
                val p = arcCwd + r.name
                val picked = p in arcSel
                // tap opens (or enters a folder); once something is picked, tap toggles, and a long press picks
                Row(Modifier.fillMaxWidth().clip(SEL_SHAPE).background(if (picked) Look.accent.copy(alpha = .18f) else Color.Transparent).combinedClickable(
                    onClick = {
                        if (arcSel.isNotEmpty()) arcSel = if (picked) arcSel - p else arcSel + p
                        else if (r.dir) { arcCwd = "$p/" } else scope.launch {
                            val out = File(ctx.cacheDir, "arc/${System.nanoTime()}/${r.name}")
                            val ok = withContext(Dispatchers.IO) { runCatching { archiveExtractOne(af, p, out) }.getOrDefault(false) }
                            // a picture inside an archive opens in Pulse's own viewer, not through the "Open as" chooser
                            if (ok && out.extension.lowercase() in com.umutk.pulse.IMG_EXTS) com.umutk.pulse.imgOpen(ctx, out)
                            else if (ok) openFile(out) else note = tr("Could not read the entry", "Öğe okunamadı")
                        }
                    },
                    onLongClick = { arcSel = if (picked) arcSel - p else arcSel + p },
                ).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ArcThumb(af, p, r.name, r.dir, r.size)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.name, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val sub = ((if (r.size > 0 || !r.dir) exSize(r.size) + "  " else "") + (if (r.time > 0) exDate(r.time, FilesPrefs.dateFmt) else "")).trim()
                        if (sub.isNotEmpty()) Text(sub, color = T.sub, fontSize = 11.sp)
                    }
                    // the three dots: delete and info for this row (open, cut, copy and paste are a tap and the selection bar)
                    Box {
                        Box(Modifier.size(36.dp).clickable { arcMenu = p }, contentAlignment = Alignment.Center) { MoreIcon(T.sub, 20.dp) }
                        ThemedMenu(arcMenu == p, { arcMenu = null }) {
                            val items = buildList<Triple<String, String, () -> Unit>> {
                                add(Triple(tr("Delete", "Sil"), "delete", { arcSel = setOf(p); arcDelete() }))
                                add(Triple(tr("Info", "Bilgi"), "info", { arcInfo = p }))
                            }
                            items.forEach { (label, key, act) -> ThemedMenuItem(label, { arcMenu = null; act() }, leading = { ExIcon(key, com.umutk.pulse.LocalMenuStyle.current.sub, 18.dp) }) }
                        }
                    }
                }
            }
        }
        // the call recordings folder has a page of its own: the people called, and the calls by day
        // long press a row, then slide the finger over the others: every row it passes is picked (and the list follows at the edges)
        Box(Modifier.fillMaxWidth().onGloballyPositioned { listBox = it }.pointerInput(shownNow) {
            val order = HashMap<String, Int>().also { m -> shownNow.forEachIndexed { i, f -> m[f.path] = i } }
            var last = -1
            // the picks from before the slide and the row it started on: the finger picks the rows between that row and where it is now, so going back over rows lets them go again
            var anchor = -1
            var base: Set<String> = emptySet()
            fun hitAt(p: androidx.compose.ui.geometry.Offset): Int {
                val root = listBox?.takeIf { it.isAttached }?.localToRoot(p) ?: return -1
                for ((path, c) in hits.map) if (c.isAttached && c.boundsInRoot().contains(root)) return order[path] ?: -1
                return -1
            }
            detectDragGesturesAfterLongPress(
                // the first long press picks the row and goes straight on into the slide (the row itself has no long press of its own any more, so nothing has to be picked first)
                onDragStart = { p -> if (ExPeekHold.on) { last = -1; anchor = -1 } else { last = hitAt(p); anchor = last; if (last >= 0) { longPick(shownNow[last].path); base = sel; shownNow[last].takeIf { it.isDirectory }?.let { exIndexFolder(ctx, it) } } } },
                onDragEnd = { last = -1; anchor = -1 }, onDragCancel = { last = -1; anchor = -1 },
                onDrag = { change, _ ->
                    change.consume()
                    if (anchor < 0) return@detectDragGesturesAfterLongPress
                    val i = hitAt(change.position)
                    if (i >= 0 && anchor >= 0) {
                        sel = base + (minOf(anchor, i)..maxOf(anchor, i)).map { shownNow[it].path }
                        last = i; lastPick = shownNow[i].path
                    }
                    val y = listBox?.takeIf { it.isAttached }?.localToRoot(change.position)?.y ?: 0f
                    val dm = ctx.resources.displayMetrics
                    if (y < ExScroll.viewTop + 72 * dm.density) scope.launch { exScroll.scrollBy(-20f) }
                    else if (y > dm.heightPixels - 200 * dm.density) scope.launch { exScroll.scrollBy(20f) }
                },
            )
        }) {
        if (arcFile == null && isCallRecordings(dir)) CallPane(shownNow) { f -> recents = exAddRecent(ctx, f); ExAudio.play(f) }
        else if (gridNow) BoxWithConstraints(Modifier.fillMaxWidth()) {
            // a tile is its icon plus a little room for the name; the gap between tiles is the same small one at every size,
            // so a bigger icon only means fewer columns, and the cells share the width evenly
            val gap = 4.dp
            val tile = ((24 + FilesPrefs.icon.coerceIn(0, 9) * 5) * 3 / 2 + 8).dp
            val cols = ((maxWidth + gap) / (tile + gap)).toInt().coerceAtLeast(1)
            val cell = (maxWidth - gap * (cols - 1)) / cols
            val chunks = remember(shownNow, cols) { shownNow.chunked(cols) }
            ExWindowed(chunks.size, exScroll, 0.dp, "g$cols/${FilesPrefs.icon}", { placing == here }) { i ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    chunks[i].forEach { f -> Box(Modifier.width(cell).clipToBounds(), contentAlignment = Alignment.TopCenter) { key(f.path) { ExHit(f.path, hits) { item(f) } } } }
                }
            }
        } else ExWindowed(shownNow.size, exScroll, 3.dp, "l${FilesPrefs.icon}", { placing == here }) { i ->
            val f = shownNow[i]
            key(f.path) { ExHit(f.path, hits) { item(f) } }
            if (FilesPrefs.rowSep && i < shownNow.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(T.line))
        }
        }
        // pages of a long folder: back, the range shown, forward
        if (pages > 1) Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clickable(enabled = pg > 0) { page = pg - 1; scope.launch { exScroll.scrollTo(0) } }.alpha(if (pg > 0) 1f else .3f), contentAlignment = Alignment.Center) { ExIcon("back", T.text, 22.dp) }
            Text("${pg * EX_PAGE + 1}–${minOf(shown.size, (pg + 1) * EX_PAGE)} / ${shown.size}", color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 12.dp))
            Box(Modifier.size(44.dp).clickable(enabled = pg < pages - 1) { page = pg + 1; scope.launch { exScroll.scrollTo(0) } }.alpha(if (pg < pages - 1) 1f else .3f).rotate(180f), contentAlignment = Alignment.Center) { ExIcon("back", T.text, 22.dp) }
        }
        Spacer(Modifier.height(88.dp))
        }
        // a thin handle on the right edge: drag it to run through a long list quickly
        val fsScope = rememberCoroutineScope()
        BoxWithConstraints(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(28.dp)) {
            val track = constraints.maxHeight.toFloat()
            if (exScroll.maxValue > track * 2) {
                val thumbH = 56.dp
                val thumbPx = with(androidx.compose.ui.platform.LocalDensity.current) { thumbH.toPx() }
                val frac = exScroll.value.toFloat() / exScroll.maxValue
                Box(Modifier.offset { androidx.compose.ui.unit.IntOffset(0, ((track - thumbPx) * frac).toInt()) }.align(Alignment.TopEnd).width(28.dp).height(thumbH)
                    .pointerInput(Unit) {
                        detectDragGestures { c, drag ->
                            c.consume()
                            val room = (track - thumbPx).coerceAtLeast(1f)
                            val f2 = (exScroll.value.toFloat() / exScroll.maxValue + drag.y / room).coerceIn(0f, 1f)
                            fsScope.launch { exScroll.scrollTo((f2 * exScroll.maxValue).toInt()) }
                        }
                    }, contentAlignment = Alignment.CenterEnd) {
                    Box(Modifier.padding(end = 3.dp).width(5.dp).height(thumbH).clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp)).background(Look.accent.copy(alpha = .65f)))
                }
            }
        }
        }
    }
        resultsFor?.let { q ->
            Column(Modifier.fillMaxSize().background(T.bg)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clickable { resultsFor = null; searchOpen = false; query = "" }, contentAlignment = Alignment.Center) { ExIcon("back", T.text, 22.dp) }
                    Text(q, Modifier.weight(1f), color = T.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val hits = found?.filterNot { FilesLock.hiddenFromSearch(it) }
                if (hitSel.isNotEmpty()) SearchSelectBar(hitSel.size, hits.orEmpty().size, { hitSel = emptySet() }, { hitSel = hits.orEmpty().map { it.path }.toSet() },
                    onClip = { move -> val picked = hits.orEmpty().filter { it.path in hitSel }; clip = Clip(picked, move); hitSel = emptySet(); resultsFor = null; searchOpen = false; query = ""
                        note = if (move) tr("${picked.size} cut", "${picked.size} öğe kesildi") else tr("${picked.size} copied", "${picked.size} öğe kopyalandı") }) {
                    val pick = hits.orEmpty().filter { it.path in hitSel }; val kept = FilesKeep.blocked(pick)
                    val n = searchTrash(ctx, pick); found = found?.filterNot { it.path in hitSel && it !in kept }; hitSel = emptySet(); refresh++
                    note = tr("$n moved to the bin", "$n öğe geri dönüşüme taşındı") + if (kept.isNotEmpty()) "  ·  " + FilesKeep.note(kept.size) else ""
                }
                Box(Modifier.fillMaxWidth().height(3.dp)) { if (finding) com.umutk.pulse.Busy(modifier = Modifier.fillMaxWidth()) }
                if (hits.isNullOrEmpty()) Text(if (finding || hits == null) tr("Searching…", "Aranıyor…") else tr("Nothing found", "Bulunamadı"), Modifier.padding(16.dp), color = T.sub, fontSize = 13.sp)
                else androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 96.dp)) {
                    items(hits.size, key = { hits[it].path }) { i ->
                        val f = hits[i]
                        SearchHitRow(f, top, { if (hitSel.isNotEmpty()) hitSel = if (f.path in hitSel) hitSel - f.path else hitSel + f.path else if (f.isDirectory) { resultsFor = null; searchOpen = false; go(f.path) } else openFile(f) },
                            { resultsFor = null; searchOpen = false; go(if (f.isDirectory) f.path else f.parentFile?.path ?: top.path) },
                            onLong = { hitSel = if (f.path in hitSel) hitSel - f.path else hitSel + f.path }, picked = f.path in hitSel)
                    }
                }
            }
        }
        if (arcFile == null && !fsPage) ExSearchBar(false, searchOpen, { searchAll = false; searchDeep = FilesPrefs.searchDeep; searchOpen = true }, query, { query = it }, { if (query.isNotBlank()) resultsFor = query.trim() }, { searchOpen = false; query = ""; resultsFor = null; searchAll = false }, searchAll, deep = searchDeep, onDeep = { searchDeep = !searchDeep }, onLongOpen = { searchAll = false; searchDeep = true; searchOpen = true }) { searchAll = !searchAll; if (query.trim().length >= 2) resultsFor = query.trim() }
        if (recentView) RecentScreen({ openFile(it) }, { recentView = false }, { f -> f.parentFile?.let { d -> com.umutk.pulse.files.home.FilesHomeNav.pendingDir = d.path; com.umutk.pulse.files.home.FilesHomeNav.pendingSelect = f.path; recentView = false } })
        ExMiniPlayer()
        if (fsPage) FilesSearchPage(top, showHidden, onOpen = { f -> fsPage = false; if (f.isDirectory) go(f.path) else { f.parentFile?.let { go(it.path) }; openFile(f) } }, onClose = { fsPage = false })
        vcfView?.let { v -> VcfView(v) { vcfView = null } }
        htmlView?.let { h -> ExHtmlViewer(h, { htmlView = null }) { htmlView = null; com.umutk.pulse.ofOpenText(ctx, h) } }
        binView?.let { b -> ExBinViewer(b) { binView = null } }
        imgView?.let { f -> ExImgOverlay(f, shown) { imgView = null; refresh++ } }
        codeView?.let { c -> com.umutk.pulse.extras.code.CodeEditorDialog(c) { codeView = null } }
        treeView?.let { (t, k) -> ExTreeViewer(t, k, { treeView = null }) { treeView = null; codeView = t } }
        moreView?.let { (m, k) -> when (k) { "font" -> ExFontViewer(m) { moreView = null }; "db" -> ExDbViewer(m) { moreView = null }; else -> ExCertViewer(m) { moreView = null } } }
        lrcView?.let { c -> com.umutk.pulse.extras.code.LrcEditorDialog(c) { lrcView = null } }
        arcInfo?.let { p ->
            val af = arcFile
            val all = arcAll.orEmpty()
            val e = all.firstOrNull { it.path == p }
            val under = all.filter { it.path.startsWith("$p/") && !it.dir }
            com.umutk.pulse.WinAlert({ arcInfo = null }, title = { Text(p.substringAfterLast('/'), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(tr("Path", "Yol") + ": " + p, fontSize = 13.sp)
                        if (af != null) Text(tr("In", "İçinde") + ": " + af.name, fontSize = 13.sp)
                        if (e != null && !e.dir) {
                            Text(tr("Size", "Boyut") + ": " + exSize(e.size), fontSize = 13.sp)
                            Text(tr("Packed", "Sıkıştırılmış") + ": " + exSize(e.packed), fontSize = 13.sp)
                        } else {
                            Text(tr("Files", "Dosya") + ": ${under.size}", fontSize = 13.sp)
                            Text(tr("Size", "Boyut") + ": " + exSize(under.sumOf { it.size }), fontSize = 13.sp)
                        }
                        if (e != null && e.time > 0) Text(tr("Modified", "Değiştirilme") + ": " + exDate(e.time, FilesPrefs.dateFmt), fontSize = 13.sp)
                    }
                },
                confirmButton = { androidx.compose.material3.TextButton({ arcInfo = null }) { Text(tr("Close", "Kapat")) } })
        }
        androidx.compose.runtime.DisposableEffect(Unit) { onDispose { ExAudio.stop() } }
        if (arcFile == null && resultsFor == null) clip?.let { c -> ExPasteFab(c.files.size, c.move, { doPaste() }) { clip = null } }
        // inside an archive the same button writes into the archive (the bar's paste can be pushed out of view by its other buttons)
        if (arcFile != null && resultsFor == null) clip?.let { c -> ExPasteFab(c.files.size, c.move, { arcPasteNow() }) { clip = null } }
        // the + steps out of the way: gone while the list moves down and while something is picked (it covered the ⋮ of the rows under it), back on the way up
        // the + stays in its corner while the list moves (it went away on the way down and was missed); it steps aside only while something is picked
        val fabShown = true
        if (arcFile == null && resultsFor == null && sel.isEmpty()) androidx.compose.animation.AnimatedVisibility(fabShown, Modifier.fillMaxSize(),
            enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(initialScale = .6f), exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.scaleOut(targetScale = .6f)) {
            Box(Modifier.fillMaxSize()) { ExNewFab { k -> name = ""; if (k == "folder") dialog = "newfolder" to dir else { newExt = k; dialog = "newfile" to dir } } }
        }
        if (drawer) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .45f)).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { drawer = false })
            Column(Modifier.fillMaxHeight().width(280.dp).background(T.panel).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                val pick: (String) -> Unit = { go(it); drawer = false }
                var rm by remember { mutableStateOf<String?>(null) }
                ExDrawerRow("disk", tr("Internal storage", "Dahili depolama"), here == top.path, sub = if (FilesPrefs.storageInfo) tr("${Guard.gb(free)} free of ${Guard.gb(total)}", "${Guard.gb(total)} içinde ${Guard.gb(free)} boş") else null,
                    bar = if (FilesPrefs.storageInfo && total > 0) (total - free).toFloat() / total else null) { pick(top.path) }
                // an inserted SD card or USB drive is a slot of its own: the other app-specific dirs sit on the removable volumes
                ctx.getExternalFilesDirs(null).drop(1).filterNotNull().map { it.path.substringBefore("/Android") }.filter { File(it).canRead() }.forEach { v ->
                    ExDrawerRow("disk", tr("SD card", "SD kart") + " · " + File(v).name, here.startsWith(v)) { pick(v) }
                }
                if (canRoot) ExDrawerRow("folder", tr("Root (/)", "Kök (/)"), here == "/") { pick("/") }
                if (canRoot) ExDrawerRow("folder", tr("App data (/data/data)", "Uygulama verisi (/data/data)"), here == "/data/data") { pick("/data/data") }
                // Termux's home (its files, scripts and packages): one tap, through root
                val termux = remember { File("/data/data/com.termux/files/home").path.takeIf { runCatching { ctx.packageManager.getPackageInfo("com.termux", 0) }.isSuccess } }
                if (canRoot && termux != null) ExDrawerRow("code", "Termux", here.startsWith("/data/data/com.termux")) { pick(termux) }
                // Pulse's own shell home
                val pshell = remember { File(ctx.filesDir, "home").takeIf { it.isDirectory }?.path }
                if (pshell != null) ExDrawerRow("code", tr("Pulse shell home", "Pulse kabuk ana dizini"), here == pshell) { pick(pshell) }
                if (!canRoot && com.umutk.pulse.BuildConfig.ROOT_ALLOWED) ExDrawerRow("refresh", tr("Root: check again", "Root: yeniden dene"), false, dim = true) { scope.launch(Dispatchers.IO) { Shell.detectRoot() } }
                // the Library: the usual folders of internal storage; each one can be switched off in Files settings (Library)
                val lib = FilesPrefs.libFolders.filter { it !in FilesPrefs.libHidden }.map { File(top, it).path }.filter { File(it).isDirectory }
                if (FilesPrefs.stdFolders && lib.isNotEmpty()) { ExDrawerDivider(); ExDrawerHead(tr("Library", "Kütüphane")) }
                if (FilesPrefs.stdFolders) lib.forEach { p ->
                    ExDrawerRow("folderY", File(p).name, here == p, glyph = when (File(p).name) {
                        "DCIM" -> Icons.Outlined.PhotoCamera; "Download" -> Icons.Outlined.Download; "Pictures" -> Icons.Outlined.Image
                        "Screenshots" -> Icons.Outlined.Image; "Movies" -> Icons.Outlined.Movie; "Music" -> Icons.Outlined.MusicNote; else -> Icons.Outlined.Description }) { pick(p) }
                }
                if (FilesPrefs.bookmarks && marks.isNotEmpty()) {
                    ExDrawerDivider(); ExDrawerHead(tr("Bookmarks", "Yer imleri"))
                    marks.forEach { p -> Box {
                        ExDrawerRow("bookmark", File(p).name.ifEmpty { "/" }, here == p, onLong = { rm = p }) { pick(p) }
                        ThemedMenu(rm == p, { rm = null }) { ThemedMenuItem(tr("Remove", "Kaldır"), { rm = null; mark(p) }, leading = { ExIcon("delete", com.umutk.pulse.LocalMenuStyle.current.sub, 18.dp) }) }
                    } }
                }
                // connections pinned from Connect (servers, Drive, Google Photos …): one tap opens them
                val pins = com.umutk.pulse.files.remote.RemotePins.pinned(ctx)
                if (pins.isNotEmpty()) {
                    ExDrawerDivider(); ExDrawerHead(tr("Connected", "Bağlantılar"))
                    pins.forEach { c -> ExDrawerRow("cloud", c.name.ifBlank { c.host.ifBlank { c.k.label } }, false) {
                        drawer = false; com.umutk.pulse.files.remote.RemotePins.openNow = c.id; onTab("connect") } }
                }
                ExDrawerRow("recent", tr("Recent", "Son"), false) { drawer = false; sel = emptySet(); recentView = true }
                // the most opened folders, apart from the fixed ones above
                val defaults = listOf(File(top, "DCIM").path, File(top, "Download").path)
                val often = freq.mapNotNull { l -> l.substringAfterLast('|').toIntOrNull()?.let { l.substringBeforeLast('|') to it } }
                    .sortedByDescending { it.second }.map { it.first }.filter { it !in defaults }.take(6)
                if (often.isNotEmpty()) ExDrawerHead(tr("Frequent", "Sık kullanılanlar"))
                often.forEach { p -> ExDrawerRow("history", File(p).name.ifEmpty { "/" }, here == p) { pick(p) } }
                ExDrawerDivider()
                if (FilesPrefs.recycle) ExDrawerRow("delete", tr("Trash", "Çöp kutusu"), false) { drawer = false; onTab("bin") }
                ExDrawerRow("settings", tr("Settings", "Ayarlar"), false) { drawer = false; openToolFn("files_settings") }
                ExDrawerRow("info", tr("About", "Hakkında"), false) { drawer = false; about = true }
                // the play build's ad at the foot of the side menu (nothing in the foss build)
                if (com.umutk.pulse.ads.PulseAds.ENABLED) com.umutk.pulse.ads.PulseAds.Banner(Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }
            // the buttons of the picked files stand in the top row, to the right of the menu button (the path bar stays where it is, under them)
            if (sel.isNotEmpty() && arcFile == null && standalone && !(exColumnsFit() && FilesPrefs.columns && !recentView && resultsFor == null && !searchOpen && query.isBlank())) Row(Modifier.align(Alignment.TopStart).fillMaxWidth().padding(start = 56.dp, end = 4.dp).height(44.dp).background(T.bg), verticalAlignment = Alignment.CenterVertically) { selBar() }
        }

    // every window and sheet of this screen: a composable of its own, or the screen's function passes the size one method may have
    val dialogs: @Composable () -> Unit = dialogs@{
        LockPinDialog()
        if (about) WinAlert(onDismissRequest = { about = false }, title = { Text("Pulse Files") },
            text = { Text(tr("Files for Pulse. Browse, search, archives, bookmarks.", "Pulse için dosyalar. Gezin, arayın, arşivler, yer imleri."), color = T.sub, fontSize = 13.sp) },
            confirmButton = { TextButton({ about = false }) { Text(tr("Close", "Kapat")) } })
        arc?.let { r ->
            ArchiveHost(r, { arc = null }, { note = it }, { refresh++ }) { v ->
                val tk = ExTree.kind(v)
                if (tk != null) treeView = v to tk
                else if (v.extension.lowercase() in TEXT_EXT || v.extension.lowercase() in IMAGE_EXT) viewing = v else Downloads.openFile(ctx, v)
            }
        }
        // after the archive window, so a picture opened from inside a zip / 7z shows above that window
        viewing?.let { f -> FileViewer(f, { openFile(it) }) { viewing = null } }

        // the Windows looks: the same Properties window as the desktop's (General, Security, Details tabs)
        // hide: which way, as a small window of its own (and "show again" when it is hidden)
        hideAsk?.let { f ->
            val now = remember(f.path) { exHideState(f) }
            @Composable fun opt(mode: Int, icon: String, title: String, sub: String) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                    hideAsk = null; scope.launch { note = withContext(Dispatchers.IO) { runCatching { exHide(ctx, f, mode) }.getOrElse { it.message ?: "Error" } }; refresh++ }
                }.padding(horizontal = 6.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    ExIcon(icon, if (mode == now) Look.accent else T.text, 22.dp)
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(title, color = if (mode == now) Look.accent else T.text, fontSize = 15.sp)
                        if (sub.isNotEmpty()) Text(sub, color = T.sub, fontSize = 12.sp)
                    }
                    if (mode == now) ExIcon("check", Look.accent, 18.dp)
                }
            }
            com.umutk.pulse.WinAlert(onDismissRequest = { hideAsk = null }, title = { Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }, iconKey = "eyeOff", text = {
                Column {
                    opt(0, "eyeOff", tr("Hide in Pulse Files", "Pulse Dosyalar'da gizle"), tr("Other apps still see it", "Diğer uygulamalar görür"))
                    opt(1, "photos", tr("Hide from gallery and players", "Galeri ve oynatıcılardan gizle"), tr("Name stays the same", "Adı değişmez"))
                    opt(2, "apps", tr("Hide from every app", "Tüm uygulamalardan gizle"), tr("A dot before the name", "Adın önüne nokta"))
                    if (now >= 0) opt(-1, "view", tr("Show again", "Yeniden göster"), "")
                }
            }, confirmButton = { com.umutk.pulse.PButton(tr("Cancel", "İptal")) { hideAsk = null } })
        }
        // more than one locked folder: which one the file goes into
        lockPick?.let { f ->
            com.umutk.pulse.WinAlert(onDismissRequest = { lockPick = null }, title = { Text(tr("Move to locked folder", "Kilitli klasöre taşı")) }, iconKey = "lock", text = {
                Column {
                    FilesLock.locked.map(::File).filter { it.isDirectory && it.path != f.path && !f.path.startsWith(it.path + "/") }.forEach { b ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                            lockPick = null; scope.launch { note = withContext(Dispatchers.IO) { FilesLock.moveInto(ctx, f, b) }; refresh++ }
                        }.padding(horizontal = 6.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box { ExIcon("folder", Look.accent, 24.dp); LockBadge(b, 12.dp, Modifier.align(Alignment.BottomEnd)) }
                            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                                Text(b.name, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(exRel(b, top), color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }, confirmButton = { com.umutk.pulse.PButton(tr("Cancel", "İptal")) { lockPick = null } })
        }
        verify?.let { (a, b) -> CompareHashDialog(a, b) { verify = null } }
        chmodOf?.let { f -> ChmodDialog(f, { chmodOf = null }) { note = it; refresh++ } }
        if (T.id in com.umutk.pulse.winButtonLooks) propsOf?.let { f -> com.umutk.pulse.extras.launcher.FilePropertiesDialog(f, { propsOf = null }) { refresh++ } }
        else propsOf?.let { f -> ExPropsDialog(f) { propsOf = null } }

        finder?.let { kind -> ExFinderDialog(kind, dir, top, { go(it) }) { finder = null } }

        keepAsk?.let { files -> KeepAskDialog(files, { keepAsk = null }) { msg -> keepAsk = null; sel = emptySet(); note = msg } }
        brick?.let { files ->
            WinAlert(onDismissRequest = { brick = null }, title = { Text(tr("System files", "Sistem dosyaları")) },
                text = { Column { Text(files.take(3).joinToString("\n") { it.path } + if (files.size > 3) "\n+${files.size - 3}" else "", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(tr("Careful, brick risk! These belong to Android itself. Without them the phone may not start again.", "Dikkat, brick riski! Bunlar Android'in kendi dosyaları. Silinirse telefon bir daha açılmayabilir."), Modifier.padding(top = 8.dp), color = Color(0xFFE0483C), fontSize = 13.sp) } },
                confirmButton = { com.umutk.pulse.PButton(tr("I know what I am doing", "Ne yaptığımı biliyorum"), danger = true) { brick = null; deleteNow(files) } },
                dismissButton = { com.umutk.pulse.PButton(tr("Cancel", "İptal")) { brick = null } })
        }
        bulk?.let { files ->
            val title = if (files.size > 1) "Delete Items" else if (files[0].isDirectory) "Delete Folder" else "Delete File"
            val msg = if (FilesPrefs.recycle) (if (files.size == 1) tr("Move this item to the Recycle Bin?", "Bu öğe Çöp Kutusuna taşınsın mı?") else tr("Move these ${files.size} items to the Recycle Bin?", "Bu ${files.size} öğe Çöp Kutusuna taşınsın mı?"))
                else (if (files.size == 1) tr("Are you sure you want to permanently delete this item?", "Bu öğeyi kalıcı olarak silmek istediğinizden emin misiniz?") else tr("Are you sure you want to permanently delete these ${files.size} items?", "Bu ${files.size} öğeyi kalıcı olarak silmek istediğinizden emin misiniz?"))
            if (T.material) MaterialDeleteDialog(title, msg, { bulk = null }) { bulk = null; deleteNow(files) }
            else {
            WinAlert(onDismissRequest = { bulk = null },
                title = { Text(if (files.size > 1) "Delete Items" else if (files[0].isDirectory) "Delete Folder" else "Delete File") },
                text = { Text(if (FilesPrefs.recycle) (if (files.size == 1) tr("Move this item to the Recycle Bin?", "Bu öğe Çöp Kutusuna taşınsın mı?") else tr("Move these ${files.size} items to the Recycle Bin?", "Bu ${files.size} öğe Çöp Kutusuna taşınsın mı?"))
                    else (if (files.size == 1) tr("Are you sure you want to permanently delete this item?", "Bu öğeyi kalıcı olarak silmek istediğinizden emin misiniz?") else tr("Are you sure you want to permanently delete these ${files.size} items?", "Bu ${files.size} öğeyi kalıcı olarak silmek istediğinizden emin misiniz?")), fontSize = 13.sp) },
                // the Windows looks draw their own button, so the red text stays on Material only
                confirmButton = { TextButton({ bulk = null; deleteNow(files) }) { Text("Delete", color = if (com.umutk.pulse.LocalWindowLook.current.id in com.umutk.pulse.winButtonLooks) Color.Unspecified else Color(0xFFC42B1C)) } },
                dismissButton = { TextButton({ bulk = null }) { Text(tr("Cancel", "İptal")) } }, iconKey = if (FilesPrefs.recycle) "recycle" else "close")
            }
        }

        splitAsk.takeIf { it.isNotEmpty() }?.let { fs ->
            SplitAskDialog(fs, { splitAsk = emptyList() }) { part -> splitAsk = emptyList(); note = tr("Splitting…", "Bölünüyor…"); scope.launch {
                note = if (fs.size == 1) withContext(Dispatchers.IO) { splitFile(fs[0], part, ctx) } else splitEach(fs, part, ctx) { i -> note = tr("Splitting…", "Bölünüyor…") + " ${i + 1}/${fs.size}  ${fs[i].name}" }
                refresh++
            } }
        }
        zipAsk?.let { files ->
            ZipAskDialog(files, { zipAsk = null }) { name, kind, bytes, pw -> zipAsk = null; note = ""; ZipJobs.clearLast(); ZipJobs.start(ctx, files, name, dir, kind, bytes, pw) }
        }
        ExCopyTree.dir?.let { d ->
            // the screen's own scope: a scope remembered inside this box was cancelled the moment the box closed, so the tree was never copied
            val copyTree: (Boolean) -> Unit = { paths ->
                ExCopyTree.dir = null
                note = tr("Copying…", "Kopyalanıyor…")
                scope.launch {
                    val t = withContext(Dispatchers.IO) { runCatching { if (paths) exTreePaths(d) else exTree(d) }.getOrDefault("") }
                    if (t.isBlank()) note = tr("Could not read the folder", "Klasör okunamadı")
                    else { exCopy(ctx, t); note = tr("Tree copied", "Ağaç kopyalandı") }
                }
            }
            com.umutk.pulse.WinAlert(onDismissRequest = { ExCopyTree.dir = null }, title = { Text(d.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                text = { Column {
                    ThemedMenuItem(tr("Copy path", "Yolu kopyala"), { exCopy(ctx, d.path); note = tr("Path copied", "Yol kopyalandı"); ExCopyTree.dir = null }, leading = { ExIcon("link", T.text, 20.dp) })
                    ThemedMenuItem(tr("Copy tree (names)", "Ağacı kopyala (adlar)"), { copyTree(false) }, leading = { ExIcon("folder", T.text, 20.dp) })
                    ThemedMenuItem(tr("Copy tree (full paths)", "Ağacı kopyala (tam yollar)"), { copyTree(true) }, leading = { ExIcon("link", T.text, 20.dp) })
                } },
                confirmButton = { androidx.compose.material3.TextButton({ ExCopyTree.dir = null }) { Text(tr("Close", "Kapat")) } })
        }
        if (ExMenuEdit.open) com.umutk.pulse.WinAlert(onDismissRequest = { ExMenuEdit.open = false }, title = { Text(tr("File menu", "Dosya menüsü")) },
            text = { Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) { ExMenuEditor() } },
            confirmButton = { androidx.compose.material3.TextButton({ ExMenuEdit.open = false }) { Text(tr("Close", "Kapat")) } })
        shareSheet?.let { picks ->
            ExShareSheet(picks, { shareSheet = null }, { note = it })
        }

        openAsAsk?.let { f ->
            val mat = T.material
            // Material: quiet tonal rows with soft corners and a plain Cancel text button at the right; the Windows looks keep their own buttons
            @Composable fun item(label: String, key: String, go: () -> Unit) {
                if (mat) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(T.text.copy(alpha = .07f)).clickable(onClick = go).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    ExIcon(key, T.accent, 20.dp)
                    Text(label, color = T.text, fontSize = 15.sp, modifier = Modifier.padding(start = 14.dp))
                } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ExIcon(key, T.text, 18.dp)
                    PButton(label, Modifier.weight(1f).padding(start = 8.dp), onClick = go)
                }
            }
            WinAlert(onDismissRequest = { openAsAsk = null }, iconKey = "info",
                title = { Text(tr("Open as", "Şu olarak aç")) },
                text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(f.name, fontSize = 12.sp, color = T.sub, maxLines = 2, modifier = Modifier.padding(bottom = 4.dp))
                    item(tr("Archive", "Arşiv"), "zip") { openAsAsk = null; ArcForce.paths += f.path; arcFile = f; arcCwd = ""; sel = emptySet() }
                    item("HTML", "globe") { openAsAsk = null; recents = exAddRecent(ctx, f); htmlView = f }
                    item(tr("Code editor", "Kod düzenleyici"), "code") { openAsAsk = null; recents = exAddRecent(ctx, f); codeView = f }
                    item(tr("Text", "Metin"), "document") { openAsAsk = null; recents = exAddRecent(ctx, f); com.umutk.pulse.ofOpenText(ctx, f) }
                    item("JSON / XML", "list") { openAsAsk = null; recents = exAddRecent(ctx, f)
                        val head = runCatching { FileDecode.read(f, ExTree.MAX)?.text?.trimStart()?.firstOrNull() }.getOrNull()
                        treeView = f to (if (head == '{' || head == '[') "json" else "xml") }
                    item("Hex", "info") { openAsAsk = null; recents = exAddRecent(ctx, f); binView = f }
                    if (ExMore.isSqlite(f)) item("SQLite", "table") { openAsAsk = null; recents = exAddRecent(ctx, f); moreView = f to "db" }
                    item(tr("Image", "Resim"), "image") { openAsAsk = null; recents = exAddRecent(ctx, f); com.umutk.pulse.imgOpen(ctx, f) }
                    if (f.extension.lowercase() in EX_VIDEO) {
                        item(tr("Video player", "Video oynatıcı"), "video") { openAsAsk = null; recents = exAddRecent(ctx, f); if (!exOpenInPulseVideo(ctx, f)) note = "Could not open ${f.name}" }
                        item(tr("Gallery", "Galeri"), "image") { openAsAsk = null; recents = exAddRecent(ctx, f); if (!exOpenInGallery(ctx, f)) note = "Could not open ${f.name}" }
                    }
                    item(tr("Save as…", "Farklı kaydet…"), "save") { openAsAsk = null; saveAsFile = f }
                    item(tr("Another app…", "Başka uygulama…"), "openWith") { openAsAsk = null; if (exHandOver(ctx, f, false)) recents = exAddRecent(ctx, f) else note = "Could not open ${f.name}" }
                } },
                confirmButton = { TextButton({ openAsAsk = null }) { Text(tr("Cancel", "İptal")) } })
        }
        // Save as: a copy under a name and in a folder the user picks (the file may have no known type to open it with)
        saveAsFile?.let { f ->
            var newName by remember(f) { mutableStateOf(f.name) }
            val roots = listOf(dir, File(top, "Download"), File(top, "Documents"), File(top, "DCIM"), File(top, "Pictures"), File(top, "Music")).filter { it.isDirectory }.distinctBy { it.path }
            var target by remember(f) { mutableStateOf(roots.first()) }
            WinAlert(onDismissRequest = { saveAsFile = null }, title = { Text(tr("Save as", "Farklı kaydet")) },
                text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.umutk.pulse.PNameField(newName, { newName = it }, tr("Name", "Ad"), Modifier.fillMaxWidth())
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        roots.forEach { d -> PChip(target.path == d.path, if (d.path == dir.path) tr("Here", "Burası") else d.name) { target = d } }
                    }
                } },
                confirmButton = { TextButton({
                    val clean = newName.trim().ifEmpty { f.name }.replace(Regex("[\\\\/:*?\"<>|]"), "_")
                    var out = File(target, clean); var n = 2
                    while (out.exists()) out = File(target, clean.substringBeforeLast('.', clean) + " ($n)" + clean.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }.also { n++ })
                    saveAsFile = null
                    scope.launch { note = withContext(Dispatchers.IO) { runCatching { f.copyTo(out); tr("Saved ${out.name}", "${out.name} kaydedildi") }.getOrElse { tr("Could not save", "Kaydedilemedi") } }; refresh++ }
                }) { Text(tr("Save", "Kaydet")) } },
                dismissButton = { TextButton({ saveAsFile = null }) { Text(tr("Cancel", "İptal")) } })
        }
        apkAsk?.let { a -> ApkInfo(a, { apkAsk = null }) { arcFile = a; arcCwd = ""; apkAsk = null } }
        bulkRen?.let { files -> ExBulkRenameDialog(files, { bulkRen = null }) { msg -> note = msg; bulkRen = null; sel = emptySet(); refresh++ } }

        dialog?.let { (kind, f) ->
            // OK, the Enter key and the keyboard's Send all make it
            fun commit() {
                if (kind == "newfile") {
                    val (b, x) = newFileSplit(name, newExt)
                    val made = runCatching { com.umutk.pulse.ofCreateIn(f, b.ifBlank { "New" }, x) }.getOrNull()
                    note = if (made != null) tr("Made ${made.name}", "${made.name} oluşturuldu") else "Could not use that name"
                    if (made != null) { sel = emptySet(); query = ""; fresh = made.path }
                    dialog = null; refresh++
                    return
                }
                val target = if (kind == "rename") File(f.parentFile, name.trim()) else File(f, name.trim())
                val ok = name.isNotBlank() && !target.exists() && runCatching {
                    if (kind == "rename") com.umutk.pulse.files.root.RootDo.move(f, target).also { if (it) FilesKeep.moved(f, target) } else com.umutk.pulse.files.root.RootDo.mkdirs(target)
                }.getOrDefault(false)
                note = if (ok) "" else "Could not use that name"
                // a new folder made while files were picked (or a filter typed) showed nowhere: the pick and the filter are let go, so the folder is in the list
                if (ok && kind != "rename") { sel = emptySet(); query = ""; fresh = target.path; note = tr("Made ${target.name}", "${target.name} oluşturuldu") }
                dialog = null
                refresh++
            }
            WinAlert(onDismissRequest = { dialog = null },
                title = { Text(if (kind == "rename") "Rename" else if (kind == "newfile") tr("New file", "Yeni dosya") + " (." + newFileSplit(name, newExt).second + ")" else "New folder") },
                text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (kind == "rename") {
                        // the name is already selected (without its extension) and the keyboard is up: type to replace it
                        var tv by remember(f) { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(name, androidx.compose.ui.text.TextRange(0, name.lastIndexOf('.').let { if (it > 0) it else name.length }))) }
                        val fr = remember { androidx.compose.ui.focus.FocusRequester() }
                        val kb = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
                        LaunchedEffect(Unit) { delay(150); runCatching { fr.requestFocus() }; kb?.show() }
                        androidx.compose.material3.OutlinedTextField(tv, { tv = it; name = it.text }, singleLine = true, modifier = Modifier.fillMaxWidth().focusRequester(fr),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done), keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { commit() }))
                    } else {
                        // a new folder or file: the field has the cursor and the keyboard is up at once
                        val fr = remember { androidx.compose.ui.focus.FocusRequester() }
                        val kb = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
                        LaunchedEffect(Unit) { delay(120); runCatching { fr.requestFocus() }; kb?.show() }
                        PField(name, { name = it }, tr("Name", "Ad"), Modifier.fillMaxWidth().focusRequester(fr), icon = if (kind == "newfile") "document" else "folder", onDone = { commit() })
                    }
                    if (kind == "newfile") Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        // a chip sets the extension; one already typed in the name is replaced by it
                        (listOf("docx", "xlsx", "pptx", "pdf", "txt") + tr("Other…", "Diğer…")).forEachIndexed { i, e ->
                            val other = i == 5
                            PChip(if (other) newExt !in listOf("docx", "xlsx", "pptx", "pdf", "txt") else newExt == e, if (other) e else ".$e") {
                                val (b, x) = newFileSplit(name, newExt)
                                if (other) { newExt = "other" } else { newExt = e; if (name.trim().let { it.lastIndexOf('.') in 1 until it.length - 1 }) name = "$b.$e" }
                            }
                        }
                    }
                } },
                confirmButton = { TextButton({ commit() }) { Text(tr("OK", "Tamam")) } },
                dismissButton = { TextButton({ dialog = null }) { Text("Cancel") } })
        }
    }
    dialogs()
}

@Composable
private fun ExPropsDialog(f: File, close: () -> Unit) {
    var p by remember(f) { mutableStateOf<ExProps?>(null) }
    LaunchedEffect(f) { p = withContext(Dispatchers.IO) { exProps(f) } }
    WinAlert(onDismissRequest = close,
        title = { Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            val d = p
            if (d == null) Text("Measuring…", color = T.sub, fontSize = 13.sp)
            else Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                val rows = buildList<Pair<String, String>> {
                    add("Path" to f.path)
                    add("Size" to Guard.gb(d.size))
                    add("Modified" to d.modified)
                    if (f.isDirectory) add("Items" to d.count.toString())
                    else { add("MD5" to d.md5); add("SHA-256" to d.sha) }
                }
                InfoRows(rows)
            }
        },
        confirmButton = { TextButton(close) { Text("Close") } })
}

@Composable
private fun ExFinderDialog(kind: String, dir: File, top: File, go: (String) -> Unit, close: () -> Unit) {
    var hits by remember(kind, dir.path) { mutableStateOf<List<File>?>(null) }
    LaunchedEffect(kind, dir.path) { hits = withContext(Dispatchers.IO) { exFinder(kind, dir) } }
    WinAlert(onDismissRequest = close,
        title = { Text(when (kind) { "empty" -> "Empty folders"; "large" -> "Largest files"; else -> "Same names" }) },
        text = {
            val h = hits
            when {
                h == null -> Text("Searching…", color = T.sub, fontSize = 13.sp)
                h.isEmpty() -> Text("Nothing found", color = T.sub, fontSize = 13.sp)
                else -> Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    h.forEach { f ->
                        Column(Modifier.fillMaxWidth().clickable { go(f.parentFile?.path ?: top.path); close() }.padding(vertical = 6.dp)) {
                            Text(f.name, color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(exRel(f, top) + (if (f.isDirectory) "" else "  ·  " + Guard.gb(f.length())), color = T.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(close) { Text("Close") } })
}

@Composable
private fun ExBulkRenameDialog(files: List<File>, close: () -> Unit, done: (String) -> Unit) {
    var bulkBase by remember(files) { mutableStateOf("") }
    var bulkFind by remember(files) { mutableStateOf("") }
    var bulkRepl by remember(files) { mutableStateOf("") }
        // the start number and the letter case belong to one opening of this dialog
        var start by remember(files) { mutableStateOf("1") }
        var case by remember(files) { mutableIntStateOf(0) }
        // the new name of each file: the typed name with a number (01, 02 ... as wide as the count needs) or a pattern, then the word replaced
        // and the case; the extension stays
        fun newNameOf(f: File, i: Int): String {
            var base = if (f.isDirectory) f.name else f.nameWithoutExtension
            val ext = if (f.isDirectory) "" else f.extension
            val n = (start.toIntOrNull() ?: 1) + i
            val wide = ((start.toIntOrNull() ?: 1) + files.size - 1).toString().length
            val typed = bulkBase.trim()
            // {name} the old name, {n} or {n:3} the number, {date} the day the file was changed
            if ('{' in typed) base = Regex("\\{(name|date|n(?::(\\d))?)\\}").replace(typed) { m ->
                when {
                    m.value == "{name}" -> base
                    m.value == "{date}" -> java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(f.lastModified()))
                    else -> n.toString().padStart(m.groupValues[2].toIntOrNull() ?: wide, '0')
                }
            } else if (typed.isNotEmpty()) base = typed + " " + n.toString().padStart(wide, '0')
            if (bulkFind.isNotEmpty()) base = base.replace(bulkFind, bulkRepl, ignoreCase = true)
            base = when (case) {
                1 -> base.lowercase()
                2 -> base.uppercase()
                3 -> base.lowercase().split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                else -> base
            }
            return base + (if (ext.isEmpty()) "" else ".$ext")
        }
        WinAlert(onDismissRequest = { close() },
            title = { Text(tr("Rename ${files.size} items", "${files.size} öğeyi yeniden adlandır")) },
            text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PField(bulkBase, { bulkBase = it }, tr("New name (numbers are added)", "Yeni ad (numara eklenir)"), Modifier.fillMaxWidth())
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("{name}", "{n}", "{n:3}", "{date}").forEach { t -> com.umutk.pulse.PChip(false, t) { bulkBase += t } }
                }
                PField(start, { v -> start = v.filter { it.isDigit() }.take(6) }, tr("First number", "İlk numara"), Modifier.fillMaxWidth())
                PField(bulkFind, { bulkFind = it }, tr("Find in the names", "Adlarda bul"), Modifier.fillMaxWidth())
                PField(bulkRepl, { bulkRepl = it }, tr("Replace with", "Şununla değiştir"), Modifier.fillMaxWidth())
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(tr("As is", "Olduğu gibi"), "abc", "ABC", "Abc").forEachIndexed { i, t -> com.umutk.pulse.PChip(case == i, t) { case = i } }
                }
                files.take(3).forEachIndexed { i, f -> Text(f.name + "  →  " + newNameOf(f, i), color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            } },
            confirmButton = { TextButton({
                var ok = 0; var bad = 0
                files.forEachIndexed { i, f ->
                    val n = newNameOf(f, i)
                    val t = File(f.parentFile, n)
                    if (n == f.name) return@forEachIndexed
                    // only the letter case differs: the storage sees the same name, so it goes through a passing one
                    val renamed = if (n.isBlank() || '/' in n) false else if (n.equals(f.name, ignoreCase = true)) runCatching {
                        val tmp = File(f.parentFile, f.name + ".pulse_tmp")
                        !tmp.exists() && f.renameTo(tmp) && (tmp.renameTo(t) || (tmp.renameTo(f) && false))
                    }.getOrDefault(false) else !t.exists() && runCatching { com.umutk.pulse.files.root.RootDo.move(f, t) }.getOrDefault(false)
                    if (!renamed) bad++ else { ok++; FilesKeep.moved(f, t) }
                }
                done(tr("Renamed $ok", "$ok öğe yeniden adlandırıldı") + if (bad > 0) tr(", $bad not renamed", ", $bad adlandırılamadı") else "")
                
            }) { Text(tr("OK", "Tamam")) } },
            dismissButton = { TextButton({ close() }) { Text(tr("Cancel", "İptal")) } })
    }

/** "name.ext" typed in the new-file box -> (name, extension); without a usable extension the chosen one counts ("other" = txt). */
private fun newFileSplit(typed: String, chosen: String): Pair<String, String> {
    val t = typed.trim()
    val i = t.lastIndexOf('.')
    val typedExt = if (i in 1 until t.length - 1) t.substring(i + 1).filter { it.isLetterOrDigit() || it in "_+-" } else ""
    val ext = typedExt.ifEmpty { if (chosen == "other") "txt" else chosen }.let { if (it.lowercase() in setOf("docx", "xlsx", "pptx", "pdf")) it.lowercase() else it }
    return (if (typedExt.isNotEmpty()) t.substring(0, i) else t) to ext
}

private const val SIZE_PAD_DP = 16

/** The outline of a selected item, in the list, the grid and inside archives: rounded corners, never a half circle. */
private val SEL_SHAPE = RoundedCornerShape(16.dp)

/** Press and hold the row, then slide: the finger position sets the item size live (0 at the left edge, 9 at the right); saved on release. */
private fun Modifier.sizeDrag(ctx: android.content.Context, active: (Boolean) -> Unit): Modifier = pointerInput(Unit) {
    fun setAt(x: Float) {
        val pad = SIZE_PAD_DP.dp.toPx()
        val w = (size.width - 2 * pad).coerceAtLeast(1f)
        FilesPrefs.icon = (((x - pad) / w).coerceIn(0f, 1f) * 9f).roundToInt()
    }
    detectDragGesturesAfterLongPress(
        onDragStart = { o -> active(true); setAt(o.x) },
        onDragEnd = { active(false); FilesPrefs.save(ctx) },
        onDragCancel = { active(false); FilesPrefs.save(ctx) },
        onDrag = { change, _ -> change.consume(); setAt(change.position.x) },
    )
}

/** While [on], the whole card becomes the size bar: the part up to the item size is filled, the rest is dimmed, and a handle marks the edge. */
private fun Modifier.sizeOverlay(on: Boolean, bg: Color, fill: Color): Modifier = drawWithContent {
    drawContent()
    if (!on) return@drawWithContent
    val frac = FilesPrefs.icon.coerceIn(0, 9) / 9f
    // the same x as sizeDrag reads: the usable width sits inside the side padding
    val pad = SIZE_PAD_DP.dp.toPx()
    val x = pad + (size.width - 2 * pad) * frac
    drawRect(bg.copy(alpha = .75f))
    drawRect(fill.copy(alpha = .3f), size = androidx.compose.ui.geometry.Size(x, size.height))
    drawRect(fill, androidx.compose.ui.geometry.Offset(x - 2.dp.toPx(), 0f), androidx.compose.ui.geometry.Size(4.dp.toPx(), size.height))
}

/** The path as clickable segments with chevrons between; it scrolls sideways and stays at the end. A hold on a segment copies its full path. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExCrumbs(segs: List<Pair<String, () -> Unit>>, curIdx: Int, modifier: Modifier, keys: List<String> = emptyList(), onCopy: (String) -> Unit = {}) {
    val sc = rememberScrollState()
    LaunchedEffect(segs.map { it.first }, curIdx) { snapshotFlow { sc.maxValue }.collect { sc.scrollTo(it) } }
    // the folder on screen is light grey, the other segments dark grey; never white (dark looks: both greys sit on the light side, AMOLED included)
    val darkLook = T.bg.luminance() < .5f
    val curC = if (darkLook) Color(0xFFC8C8C8) else Color(0xFF9A9A9A)
    val othC = if (darkLook) Color(0xFF8A8A8A) else Color(0xFF4A4A4A)
    // scrolls by hand only when the path is longer than the room; otherwise the free space belongs to the size drag of the row
    Row(modifier.horizontalScroll(sc, enabled = sc.maxValue > 0), verticalAlignment = Alignment.CenterVertically) {
        segs.forEachIndexed { i, (n, act) ->
            // chevron pointing right between two segments (the down chevron turned a quarter back)
            if (i > 0) FilesIc("chevron", othC, 14.dp, Modifier.rotate(-90f))
            Box(Modifier.padding(end = 2.dp).clip(RoundedCornerShape(6.dp)).combinedClickable(onLongClick = keys.getOrNull(i)?.let { k -> { onCopy(k) } }, onClick = act).padding(horizontal = 6.dp, vertical = 5.dp)) {
                Text(n, color = if (i == curIdx) curC else othC, fontSize = 14.sp, fontWeight = if (i == curIdx) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ExDrawerHead(t: String) = Text(t, Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp), color = T.sub, fontSize = 12.sp)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExDrawerRow(icon: String, label: String, on: Boolean, dim: Boolean = false, glyph: ImageVector? = null, sub: String? = null, bar: Float? = null, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    // Material: a rounded pill marks the open entry and the outline icons keep the theme colours; the other looks keep the flat bar and yellow folders
    // the separate-rows (cards) setting gives the drawer the same pill rows as the file list
    val mat = LocalWindowLook.current.material || FilesPrefs.cards
    val pill = if (mat) RoundedCornerShape(28.dp) else RoundedCornerShape(0.dp)
    Row((if (mat) Modifier.padding(horizontal = 12.dp) else Modifier).fillMaxWidth().clip(pill).background(if (on) Look.accent.copy(alpha = .16f) else Color.Transparent)
        .combinedClickable(enabled = !dim, onLongClick = onLong, onClick = onClick).padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        // Windows 11 takes the Fluent picture for the key (never the Material glyph in a fixed orange)
        if (glyph != null && T.id != "win11") Icon(glyph, null, Modifier.size(20.dp), if (mat) (if (on) Look.accent else T.sub) else Color(0xFFE8B84A))
        else if (icon == "folderY") ExIcon("folder", Color(0xFFE8B84A), 20.dp)
        else ExIcon(icon, if (dim) T.sub else if (on) Look.accent else T.text, 20.dp)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(label, color = if (dim) T.sub else T.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub != null) Text(sub, color = T.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (bar != null) BarMeter(bar, Look.accent, h = 4.dp)
        }
    }
}

@Composable
private fun ExDrawerDivider() = if (FilesPrefs.cards) Spacer(Modifier.height(8.dp))
    else Box(Modifier.fillMaxWidth().padding(vertical = 6.dp).height(1.dp).background(T.line.copy(alpha = .6f)))

/** An entry listed through su: the app itself cannot stat it, so the folder flag comes from the "/" that ls -p adds. */
private class RootFile(path: String, private val dir: Boolean, private val size: Long = 0L, private val mtime: Long = 0L) : File(path) {
    override fun isDirectory() = dir
    override fun isFile() = !dir
    override fun exists() = true
    override fun length() = size
    override fun lastModified() = mtime
}

/** A row of a folder read through root, at the path the person knows it by. */
internal fun exRootFile(path: String, of: File): File = RootFile(path, of.isDirectory, of.length(), of.lastModified())

internal fun exRootList(dir: File, onError: (String) -> Unit = {}): List<File> = when (val r = RootFs.list(dir)) {
    is RootFs.Result.Ok -> r.entries.map { RootFile(File(dir, it.name).path, it.dir, it.size, it.mtime) }
    is RootFs.Result.Failed -> {
        // "Transport endpoint is not connected": the storage service (FUSE) behind /storage/emulated died; root still reads the same folder from /data/media
        val back = StorageFuse.backing(dir.path)
        val alt = if (back != null && Shell.root == true) RootFs.list(File(back)) as? RootFs.Result.Ok else null
        if (alt != null) alt.entries.map { RootFile(File(dir, it.name).path, it.dir, it.size, it.mtime) }
        else { onError(if (StorageFuse.isBroken(r.msg)) StorageFuse.message() else r.msg); emptyList() }
    }
    RootFs.Result.NoRoot -> emptyList()
}

/** The storage service of Android (MediaProvider's FUSE) serves /storage/emulated; when it dies every read there fails with ENOTCONN. */
internal object StorageFuse {
    fun isBroken(msg: String) = msg.contains("Transport endpoint", true) || msg.contains("ENOTCONN", true)
    fun message() = tr("Storage connection lost (Android's media service stopped)", "Depolama bağlantısı koptu (Android medya servisi durdu)")
    /** /storage/emulated/N/... and /sdcard/... as the real folder under /data/media, readable through root. */
    fun backing(p: String): String? {
        Regex("^/storage/emulated/(\\d+)(/.*)?$").find(p)?.let { return "/data/media/" + it.groupValues[1] + it.groupValues[2] }
        Regex("^/(?:sdcard|storage/self/primary)(/.*)?$").find(p)?.let { return "/data/media/0" + it.groupValues[1] }
        return null
    }
    /** True when Pulse itself cannot read the storage root any more. */
    fun brokenNow(): Boolean = runCatching { android.system.Os.stat("/storage/emulated/0"); false }.getOrElse { e -> (e as? android.system.ErrnoException)?.errno == android.system.OsConstants.ENOTCONN || isBroken(e.message.orEmpty()) }
    /** Root: restart the media service so the storage mounts again, then restart Pulse so its view of the storage is fresh. */
    fun repair(ctx: Context) {
        Shell.runRoot("for p in com.google.android.providers.media.module com.android.providers.media.module com.android.providers.media; do pm path \$p >/dev/null 2>&1 && am force-stop \$p; done; sleep 1; content query --uri content://media/external/file --projection _id --where \"_id=0\" >/dev/null 2>&1")
        val i = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
        if (i != null) ctx.startActivity(i)
        android.os.Process.killProcess(android.os.Process.myPid())
    }
}

/** Counts one more visit to [p] ("path|count" lines) and returns the list. */
private fun exBump(ctx: Context, p: String): List<String> {
    val m = exRead(ctx, EX_FREQ).associate { it.substringBeforeLast('|') to (it.substringAfterLast('|').toIntOrNull() ?: 0) }.toMutableMap()
    m[p] = (m[p] ?: 0) + 1
    val l = m.entries.sortedByDescending { it.value }.take(40).map { "${it.key}|${it.value}" }
    exWrite(ctx, EX_FREQ, l)
    return l
}

/** One tappable icon in a row or bar; [rot] turns it (the sort icon turns for descending). */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun ExAct(k: String, tint: Color, rot: Float = 0f, size: Dp = 23.dp, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    Box(Modifier.padding(horizontal = 5.dp).then(if (onLong != null) Modifier.combinedClickable(onLongClick = onLong, onClick = onClick) else Modifier.clickable(onClick = onClick))) { ExIcon(k, tint, size, rot) }
}

/** One button of the selection bar: every action sits in the same rounded square, so all of them are the same size. */
/** The buttons of entries picked inside an archive. A function of its own: ExplorerTab is at the JVM's method size limit. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArcSelBar(
    af: File, entries: List<AEntry>, cwd: String, picks: Set<String>, scope: kotlinx.coroutines.CoroutineScope, canPaste: Boolean,
    onPick: (Set<String>) -> Unit, onCopy: (Boolean) -> Unit, onCut: () -> Unit, onPaste: () -> Unit, onDelete: () -> Unit,
    onShare: (List<File>) -> Unit, onCompress: (List<File>) -> Unit, onExtractTo: (List<File>) -> Unit, onInfo: (String) -> Unit, onNote: (String) -> Unit, onChanged: () -> Unit,
) {
    val ctx = LocalContext.current
    // the picked entries written out to the cache, for the actions that work on real files (share, open with, compress, extract to)
    fun arcOut(then: (tops: List<File>, all: List<File>) -> Unit) {
        scope.launch {
            val dest = File(ctx.cacheDir, "arcsel/${System.nanoTime()}")
            val files = withContext(Dispatchers.IO) { runCatching { archiveExtractSel(af, picks, entries, dest) }.getOrDefault(emptyList()) }
            if (files.isEmpty()) { onNote(tr("Could not read the entry", "Öğe okunamadı")); return@launch }
            onPick(emptySet())
            val tops = picks.map { p -> File(dest, p.removePrefix(p.substringBeforeLast('/', "")).trimStart('/')) }.filter { it.exists() }.distinct()
            then(tops.ifEmpty { files }, files)
        }
    }
    // rename (zip-family only): the entry is written in again under its new name, then the old one is taken out
    fun arcRename(path: String, to: String) {
        val old = path.substringAfterLast('/')
        val name = to.trim()
        if (name.isEmpty() || name == old || '/' in name) return
        if (childrenOf(entries, cwd).any { it.name == name }) { onNote(tr("That name is taken", "Bu ad kullanılıyor")); return }
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                val dest = File(ctx.cacheDir, "arcsel/${System.nanoTime()}")
                runCatching {
                    archiveExtractSel(af, setOf(path), entries, dest)
                    val top = File(dest, old)
                    val add = top.walkTopDown().map { e -> (cwd + name + (if (e == top) "" else "/" + e.relativeTo(top).path.replace(File.separatorChar, '/'))) to e }.toList()
                    if (!top.exists()) "read" else archiveAddZip(af, add).ifEmpty { archiveRemove(af, setOf(path)) }
                }.getOrElse { it.message ?: "?" }.also { dest.deleteRecursively() }
            }
            onPick(emptySet())
            onNote(when (r) {
                "" -> tr("Renamed", "Yeniden adlandırıldı")
                "apk", "unsupported" -> tr("Renaming works on zip files only", "Yeniden adlandırma yalnızca zip dosyalarında çalışır")
                else -> tr("Could not rewrite the archive: $r", "Arşiv yeniden yazılamadı: $r")
            })
            onChanged()
        }
    }
    var arcNaming by remember { mutableStateOf<String?>(null) }
    var arcNewName by remember { mutableStateOf("") }
    arcNaming?.let { p ->
        com.umutk.pulse.WinAlert(onDismissRequest = { arcNaming = null }, title = { Text(tr("Rename", "Yeniden adlandır")) },
            text = { OutlinedTextField(arcNewName, { arcNewName = it }, singleLine = true) },
            confirmButton = { TextButton({ arcNaming = null; arcRename(p, arcNewName) }) { Text("OK") } },
            dismissButton = { TextButton({ arcNaming = null }) { Text(tr("Cancel", "İptal")) } })
    }
    var arcMore by remember { mutableStateOf(false) }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        val one = picks.singleOrNull()
        DenseSelSquare(T.sub, { onPick(emptySet()) }) { ExIcon("close", T.sub, 24.dp) }
        Text("${picks.size}", Modifier.padding(start = 4.dp, end = 8.dp), color = T.text, fontSize = 11.sp, maxLines = 1)
        DenseSelSquare(T.text, { onPick(childrenOf(entries, cwd).map { cwd + it.name }.toSet()) }) { ExIcon("selectAll", T.text, 24.dp) }
        DenseSelSquare(T.text, { onCut() }, big = true) { ExIcon("cut", T.text, 24.dp) }
        DenseSelSquare(T.text, { onCopy(false) }, big = true) { ExIcon("copy", T.text, 24.dp) }
        if (canPaste) DenseSelSquare(Look.accent, { onPaste() }, big = true) { ExIcon("paste", Look.accent, 24.dp) }
        DenseSelSquare(T.text, { arcOut { _, all -> onShare(all) } }) { ExIcon("share", T.text, 24.dp) }
        DenseSelSquare(T.text, { onDelete() }) { ExIcon("delete", T.text, 24.dp) }
        // extract here
        DenseSelSquare(T.text, { onCopy(true) }) { ExIcon("openFolder", T.text, 24.dp) }
        Box {
            DenseSelSquare(T.text, { arcMore = true }) { MoreIcon(T.text, 22.dp) }
            ThemedMenu(arcMore, { arcMore = false }) {
                ThemedMenuItem(tr("Extract to…", "Şuraya çıkar…"), { arcMore = false; arcOut { tops, _ -> onExtractTo(tops) } }, iconKey = "folder")
                ThemedMenuItem(tr("Compress", "Sıkıştır"), { arcMore = false; arcOut { tops, _ -> onCompress(tops) } }, iconKey = "zip")
                if (one != null) {
                    ThemedMenuItem(tr("Open with", "Birlikte aç"), { arcMore = false; arcOut { tops, _ -> tops.firstOrNull { it.isFile }?.let { Downloads.openFile(ctx, it) } } }, iconKey = "open")
                    ThemedMenuItem(tr("Rename", "Yeniden adlandır"), { arcMore = false; arcNewName = one.substringAfterLast('/'); arcNaming = one }, iconKey = "rename")
                    ThemedMenuItem(tr("Properties", "Özellikler"), { arcMore = false; onInfo(one) }, iconKey = "info")
                }
                ThemedMenuItem(tr("Copy path", "Yolu kopyala"), { arcMore = false; val base = af.path; exCopy(ctx, picks.joinToString("\n") { "$base/$it" }); onNote(tr("Path copied", "Yol kopyalandı")) }, iconKey = "clipboard")
                ThemedMenuItem(tr("Copy name", "Adı kopyala"), { arcMore = false; exCopy(ctx, picks.joinToString("\n") { it.substringAfterLast('/') }); onNote(tr("Name copied", "Ad kopyalandı")) }, iconKey = "rename")
            }
        }
    }
}

@Composable
private fun SelSquare(tint: Color, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.padding(horizontal = 2.dp).size(40.dp).clip(RoundedCornerShape(10.dp)).background(T.panel).clickable(onClick = onClick), contentAlignment = Alignment.Center) { content() }
}

/** Selection bar button: a little smaller than [SelSquare] and with no gap between neighbours. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun DenseSelSquare(tint: Color, onClick: () -> Unit, big: Boolean = false, onLong: (() -> Unit)? = null, content: @Composable () -> Unit) {
    // every button of the selection bar is the same size: 80% of the first cut / copy / paste size
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(T.panel).combinedClickable(onLongClick = onLong, onClick = onClick), contentAlignment = Alignment.Center) { content() }
}

/** Header glyph: Fluent on Windows 11 (the app's own icon set), the Material vector everywhere else. */
@Composable
internal fun ExGlyph(material: ImageVector, fluent: String, tint: Color, size: Dp) {
    // every Windows look (95, XP, 7, 10, 11) and One UI / ColorOS draw the look's own glyph; only Material and AMOLED keep the Material outline
    // the drawer button: the classic looks show their own "Folders" picture (the XP / 7 Explorer folder-tree button), not a phone hamburger
    val key = if (fluent == "menu" && T.id in setOf("win95", "xp", "win7")) "openFolder" else fluent
    if (!T.material || T.id == "oneui" || T.id == "coloros") FilesIc(key, tint, size) else Icon(material, null, Modifier.size(size), tint)
}

/** Material outline icons in the Material looks; the Windows looks use the nearest Fluent glyph they already have. */
/** The well-known folders (Download, DCIM, Pictures, Music, Movies, Documents) carry a small sign of what is in them on the folder icon. */
private val EX_FOLDER_SIGN = mapOf("download" to "download", "dcim" to "image", "pictures" to "image", "screenshots" to "image", "camera" to "image",
    "music" to "music", "audio" to "music", "podcasts" to "music", "ringtones" to "music", "recordings" to "music",
    "movies" to "video", "videos" to "video", "documents" to "document")

@Composable
private fun ExFolderIcon(f: File, tint: Color, size: Dp) {
    val sign = EX_FOLDER_SIGN[f.name.lowercase()]
    if (sign == null) { ExIcon("folder", tint, size); return }
    Box(Modifier.size(size)) {
        ExIcon("folder", tint, size)
        Box(Modifier.align(Alignment.BottomEnd).size(size * .52f).clip(androidx.compose.foundation.shape.CircleShape).background(T.panel), contentAlignment = Alignment.Center) {
            ExIcon(sign, tint, size * .36f)
        }
    }
}

@Composable
private fun ExIcon(k: String, tint: Color, size: Dp = 22.dp, rot: Float = 0f) = androidx.compose.runtime.key(T.id) {
    val m = Modifier.rotate(rot)
    val v = EX_MATERIAL[k]
    val ctx = LocalContext.current
    // a pack that has the exact key (share, link, zip...) shows its own icon before the nearest-Fluent stand-in
    val own = !T.material && T.id != "win10" && k != "delete" && (ThemeIcons.bitmap(ctx, T.id, k) != null || ((T.id == "win11" || T.id == "win10") && FluentPaths.map[k] != null))
    // Material / AMOLED: always a Material picture; a key with none of its own used to fall through to the Windows 11 (Fluent) glyph
    if (T.material && (v ?: FILES_MAT[k]) != null) Icon(v ?: FILES_MAT.getValue(k), null, m.size(size), tint)
    else if (T.material) FilesIc(k, tint, size, m)
    else if (k == "delete" && T.id != "win11") BinIcon(tint, size, m)
    else if (T.id == "win11") FilesIc(k, tint, size, m)
    else FilesIc(if (own) k else EX_FLUENT[k] ?: k, tint, size, m)
}

private val EX_MATERIAL: Map<String, ImageVector> = mapOf(
    "grid" to Icons.Outlined.GridView, "list" to Icons.Outlined.ViewList,
    "ext" to Icons.Filled.TextFields, "star" to Icons.Filled.StarBorder, "bookmark" to Icons.Filled.BookmarkBorder, "starOn" to Icons.Filled.Star, "check" to Icons.Filled.CheckCircle,
    "sortName" to Icons.Filled.SortByAlpha, "sortSize" to Icons.Filled.DataUsage, "sortDate" to Icons.Filled.Schedule,
    "eyeOn" to Icons.Filled.Visibility, "eyeOff" to Icons.Filled.VisibilityOff, "sizes" to Icons.Filled.Straighten,
    "zoomIn" to Icons.Filled.ZoomIn, "zoomOut" to Icons.Filled.ZoomOut, "selectAll" to Icons.Outlined.SelectAll,
    "recent" to Icons.Filled.History, "emptyFolder" to Icons.Filled.FolderOff, "bigFile" to Icons.Filled.SdStorage,
    "dupes" to Icons.Filled.FileCopy, "undo" to Icons.Filled.Undo, "home" to Icons.Filled.Home,
    "share" to Icons.Filled.Share, "openWith" to Icons.Filled.OpenWith, "zip" to Icons.Filled.FolderZip,
    "link" to Icons.Filled.Link, "lock" to Icons.Filled.Lock, "save" to Icons.Filled.Save, "edit" to Icons.Filled.Edit,
    "newFolder" to Icons.Filled.CreateNewFolder, "useAs" to Icons.Filled.Wallpaper, "move" to Icons.Outlined.ContentCut, "rename" to Icons.Outlined.DriveFileRenameOutline, "info" to Icons.Outlined.Info,
    "delete" to Icons.Filled.Delete, "document" to Icons.Filled.Description, "cut" to Icons.Outlined.ContentCut,
    "search" to Icons.Filled.Search, "code" to Icons.Outlined.Code, "filter" to Icons.Filled.FilterList, "back" to Icons.Filled.ArrowBack, "close" to Icons.Filled.Close, "openFolder" to Icons.Filled.FolderOpen,
)

/**
 * Files' Material / AMOLED pictures for the keys that have none in Pulse's Material set: without them PIcon drew the Windows 11 (Fluent)
 * glyph, so a Windows look showed through in the menus, the search bar and the settings of Files.
 */
internal val FILES_MAT: Map<String, ImageVector> = mapOf(
    "bigFile" to Icons.Outlined.SdStorage, "clock" to Icons.Outlined.Schedule, "code" to Icons.Outlined.Code, "cut" to Icons.Outlined.ContentCut,
    "down" to Icons.Outlined.KeyboardArrowDown, "up" to Icons.Outlined.KeyboardArrowUp, "dupes" to Icons.Outlined.FileCopy, "emptyFolder" to Icons.Outlined.FolderOff,
    "filter" to Icons.Outlined.FilterList, "folderLink" to Icons.Outlined.AddLink, "foldersCopy" to Icons.Outlined.FolderCopy,
    "forward" to Icons.Outlined.ArrowForward, "chevronRight" to Icons.Outlined.KeyboardArrowRight, "gridView" to Icons.Outlined.GridView,
    "key" to Icons.Outlined.Key, "link" to Icons.Outlined.Link, "music" to Icons.Outlined.MusicNote, "open" to Icons.Outlined.OpenInNew,
    "openFolder" to Icons.Outlined.FolderOpen, "openWith" to Icons.Outlined.OpenWith, "properties" to Icons.Outlined.Info, "recent" to Icons.Outlined.History,
    "refresh" to Icons.Outlined.Refresh, "selectAll" to Icons.Outlined.SelectAll, "shield" to Icons.Outlined.Shield, "sizes" to Icons.Outlined.Straighten,
    "sortDate" to Icons.Outlined.Schedule, "sortName" to Icons.Outlined.SortByAlpha, "sortSize" to Icons.Outlined.DataUsage, "starOn" to Icons.Outlined.Star,
    "tool_mediatools" to Icons.Outlined.PermMedia, "zip" to Icons.Outlined.FolderZip, "zoomIn" to Icons.Outlined.ZoomIn, "sparkle" to Icons.Outlined.AutoAwesome,
    "contacts" to Icons.Outlined.Contacts, "columns" to Icons.Outlined.ViewColumn, "installer" to Icons.Outlined.InstallMobile, "ext" to Icons.Outlined.TextFields,
    "useAs" to Icons.Outlined.Wallpaper, "newFolder" to Icons.Outlined.CreateNewFolder,
    // Connect (files/remote): the kinds of connection and the folder view's buttons
    "cloud" to Icons.Outlined.Cloud, "chat" to Icons.Outlined.Send, "upload" to Icons.Outlined.Upload, "document" to Icons.Outlined.Description,
)

/** An icon of the Files app: in Material / AMOLED a Material picture (never a Fluent glyph), in the other looks the look's own (PIcon). */
@Composable
internal fun FilesIc(k: String, tint: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    val v = if (T.material) FILES_MAT[k] else null
    if (v != null) Icon(v, null, modifier.size(size), tint) else PIcon(k, tint, size, modifier)
}

/** Win11 file menu: one distinct Fluent glyph per action. */
private val W11_KEY = mapOf("info" to "properties", "cut" to "cut", "shortcut" to "folderLink", "copyPath" to "link")
private val W11_ACTION = mapOf("Open" to "open", "Cut" to "cut", "Properties" to "properties", "View archive" to "openFolder", "Copy path" to "link", "Create shortcut" to "folderLink")

private val EX_FLUENT = mapOf(
    "grid" to "gridView", "list" to "details",
    "ext" to "document", "star" to "heart", "starOn" to "heart", "bookmark" to "bookmark", "check" to "info", "sortName" to "details", "sortSize" to "disk", "sortDate" to "history",
    "eyeOn" to "view", "eyeOff" to "view", "sizes" to "disk", "recent" to "history", "emptyFolder" to "folder", "bigFile" to "disk",
    "dupes" to "copy", "undo" to "paste", "home" to "folder", "share" to "download", "openWith" to "run", "zip" to "extract",
    "filter" to "details", "link" to "copy", "save" to "rename", "edit" to "rename", "code" to "code", "newFolder" to "folder", "useAs" to "image",
)

/** Recent files and bookmarks: one path per line under [key]. */
private fun exRead(ctx: Context, key: String): List<String> =
    com.umutk.pulse.filesPrefs(ctx).getString(key, "").orEmpty().lines().filter { it.isNotBlank() }

private fun exWrite(ctx: Context, key: String, list: List<String>) {
    com.umutk.pulse.filesPrefs(ctx).edit().putString(key, list.joinToString("\n")).apply()
}

/** Puts [f] at the top of the recent list (50 at most) and returns the new list. */
private fun exAddRecent(ctx: Context, f: File): List<String> {
    val list = RecentStore.add(ctx, f.path)
    return list
}

private fun exReadInt(ctx: Context, key: String, def: Int): Int = com.umutk.pulse.filesPrefs(ctx).getInt(key, def)

private fun exWriteInt(ctx: Context, key: String, v: Int) {
    com.umutk.pulse.filesPrefs(ctx).edit().putInt(key, v).apply()
}

/** Folder path -> sort mode, one "path|mode" line each (the path may hold '|', the mode is after the last one). */
private fun exReadSortMap(ctx: Context): Map<String, Int> = exRead(ctx, EX_SORT_DIRS).mapNotNull { line ->
    val path = line.substringBeforeLast('|', "")
    val mode = line.substringAfterLast('|').toIntOrNull()
    if (path.isEmpty() || mode == null) null else path to mode
}.toMap()

private fun exWriteSortMap(ctx: Context, map: Map<String, Int>) = exWrite(ctx, EX_SORT_DIRS, map.map { "${it.key}|${it.value}" })

/** The view each folder has of its own (0 list, 1 grid, 2 detailed list); a folder not here follows the global view. */
private fun exReadViewMap(ctx: Context): Map<String, Int> = exRead(ctx, EX_VIEW_DIRS).mapNotNull { line ->
    val i = line.lastIndexOf('|'); if (i < 0) null else line.substring(i + 1).toIntOrNull()?.let { line.substring(0, i) to it }
}.toMap()

private fun exWriteViewMap(ctx: Context, map: Map<String, Int>) = exWrite(ctx, EX_VIEW_DIRS, map.map { "${it.key}|${it.value}" })

private val EX_FILTER_ICONS = mapOf("all" to Icons.Outlined.FilterList, "images" to Icons.Outlined.Image, "videos" to Icons.Outlined.Movie, "audio" to Icons.Outlined.MusicNote,
    "docs" to Icons.Outlined.Description, "archives" to Icons.Outlined.FolderZip, "apks" to Icons.Outlined.Apps, "folders" to Icons.Outlined.Folder)
private val EX_FILTERS = listOf("all" to "All", "images" to "Images", "videos" to "Videos", "audio" to "Audio", "docs" to "Documents", "archives" to "Archives", "apks" to "APKs", "folders" to "Folders only")

internal fun exFilterOk(f: File, type: String, isDir: Boolean = f.isDirectory): Boolean {
    // every part of a split file (name.001, .002, .003 …) is listed: hiding all but the first made a split look like one file
    if (type == "all") return true
    if (type == "folders") return isDir
    if (isDir) return true // folders stay so the list can still be walked
    val e = f.extension.lowercase()
    return when {
        type.startsWith("ext:") -> e in type.removePrefix("ext:").split(',').map { it.trim().trimStart('.').lowercase() }.filter { it.isNotEmpty() }
        type == "images" -> e in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "avif", "svg")
        type == "videos" -> e in setOf("mp4", "mkv", "webm", "avi", "mov", "3gp", "m4v")
        type == "audio" -> e in setOf("mp3", "m4a", "aac", "wav", "flac", "ogg", "opus", "wma", "lrc")
        type == "docs" -> e in setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "odt", "csv", "md", "json")
        type == "archives" -> e in setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "jar")
        type == "apks" -> e in setOf("apk", "apks", "xapk", "apkm")
        else -> true
    }
}

/** The filter dialog in the Files look (WinAlert follows LocalWindowLook): big type rows, custom extensions, "Only this folder" and Clear. */
/** The sort popup: six orders, the filter types, then one switch that gives this folder its own sort and filter. */
@Composable
private fun ExSortMenu(expanded: Boolean, current: Int, perFolder: Boolean, filt: String, extOn: Boolean, onExt: () -> Unit, hiddenOn: Boolean, onHidden: () -> Unit, onDismiss: () -> Unit, onPick: (Int) -> Unit, onFilter: (String) -> Unit, onPerFolder: (Boolean) -> Unit) {
    // one row per key; the arrow shows the direction, tapping the same key again flips it
    val keys = listOf(tr("Name", "Ad"), tr("Size", "Boyut"), tr("Date", "Tarih"))
    ThemedMenu(expanded, onDismiss) {
        keys.forEachIndexed { key, label ->
            val on = current / 2 == key
            val arrow = if (!on) "" else if (current % 2 == 0) "  ↑" else "  ↓"
            ThemedMenuItem(label + arrow, { onPick(if (on) key * 2 + (1 - current % 2) else key * 2) }, checked = on)
        }
        Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(com.umutk.pulse.LocalMenuStyle.current.sub.copy(alpha = .3f)))
        // type filters as small icons, four to a row; the label is only read out by screen readers
        EX_FILTERS.chunked(4).forEach { rw -> Row(Modifier.padding(horizontal = 8.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { rw.forEach { (id, label) ->
            val on = filt == id
            Box(Modifier.size(36.dp).clip(CircleShape).background(if (on) Look.accent.copy(alpha = .2f) else Color.Transparent).clickable { onFilter(id) }, contentAlignment = Alignment.Center) {
                // one colour for every kind: the menu's own text colour (white on a dark menu, black on a light one), the picked one in the accent
                Icon(EX_FILTER_ICONS[id] ?: Icons.Outlined.FilterList, label, Modifier.size(20.dp), if (on) Look.accent else com.umutk.pulse.LocalMenuStyle.current.ink)
            }
        } } }
        // the file extensions and the hidden files switches: icon buttons beside the type filters
        Row(Modifier.padding(horizontal = 8.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(Triple(extOn, onExt, Icons.Outlined.Title to tr("File extensions", "Dosya uzantıları")), Triple(hiddenOn, onHidden, Icons.Outlined.Visibility to tr("Hidden files", "Gizli dosyalar"))).forEach { (on, act, pair) ->
                Box(Modifier.size(36.dp).clip(CircleShape).background(if (on) Look.accent.copy(alpha = .2f) else Color.Transparent).clickable { act() }, contentAlignment = Alignment.Center) {
                    Icon(pair.first, pair.second, Modifier.size(20.dp), if (on) Look.accent else com.umutk.pulse.LocalMenuStyle.current.ink)
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(com.umutk.pulse.LocalMenuStyle.current.sub.copy(alpha = .3f)))
        ThemedMenuItem(tr("Only for this folder", "Yalnızca bu klasör"), { onPerFolder(!perFolder) }, checked = perFolder)
    }
}

/** Three dots in a row: the file menu's button. */
@Composable
private fun ExDots(tint: Color) {
    Canvas(Modifier.size(18.dp)) {
        val r = size.minDimension * .08f
        // three dots stacked vertically, the usual "more" button
        for (i in 0..2) drawCircle(tint, r, Offset(size.width / 2, size.height * (.2f + .3f * i)))
    }
}

/** A folder's files in order, with whether each is a folder (read once). */
internal class ExListing(val files: List<File>, val dir: BooleanArray)

/** The same order as [exSort], but each file's kind, name, size and time are read once before the sort (a sort that asks the file system at every comparison takes seconds on thousands of files). */
private fun exSortList(list: List<File>, mode: Int, dirSizes: Map<String, Long> = emptyMap()): ExListing {
    class K(val f: File, val dir: Boolean, val name: String, val num: Long)
    val kind = mode / 2
    val ks = list.map { f ->
        val d = f.isDirectory
        K(f, d, if (kind == 0) f.name.lowercase() else "", when (kind) { 1 -> if (d) dirSizes[f.path] ?: -1L else f.length(); 2 -> f.lastModified(); else -> 0L })
    }
    val key: Comparator<K> = if (kind == 0) compareBy { it.name } else compareBy { it.num }
    val by = if (mode % 2 == 1) key.reversed() else key
    val sorted = ks.sortedWith(if (FilesPrefs.foldersFirst) compareBy<K> { !it.dir }.then(by) else by)
    return ExListing(sorted.map { it.f }, BooleanArray(sorted.size) { sorted[it].dir })
}

/** The same order as [exSortList] from entries whose kind, size and time are already known (read by the native listing). */
internal fun exSortEntries(list: List<FileSearch.Entry>, mode: Int, dirSizes: Map<String, Long> = emptyMap()): ExListing {
    val kind = mode / 2
    class K(val e: FileSearch.Entry, val name: String, val num: Long)
    val ks = list.map { e -> K(e, if (kind == 0) e.file.name.lowercase() else "", when (kind) { 1 -> if (e.dir) dirSizes[e.file.path] ?: -1L else e.size; 2 -> e.modified; else -> 0L }) }
    val key: Comparator<K> = if (kind == 0) compareBy { it.name } else compareBy { it.num }
    val by = if (mode % 2 == 1) key.reversed() else key
    val sorted = ks.sortedWith(if (FilesPrefs.foldersFirst) compareBy<K> { !it.e.dir }.then(by) else by)
    return ExListing(sorted.map { it.e.file }, BooleanArray(sorted.size) { sorted[it].e.dir })
}

/** Folders first, then the order picked by the sort icon: name, size or date, each ascending then descending. */
/** An archive folder's rows in the order of the sort icon (folders first when that is on). */
internal fun arcSorted(rows: List<ARow>, mode: Int): List<ARow> {
    val key: Comparator<ARow> = when (mode / 2) { 0 -> compareBy { it.name.lowercase() }; 1 -> compareBy { it.size }; else -> compareBy { it.time } }
    val by = if (mode % 2 == 1) key.reversed() else key
    return rows.sortedWith(if (FilesPrefs.foldersFirst) compareBy<ARow> { !it.dir }.then(by) else by)
}

internal fun exSort(list: List<File>, mode: Int, dirSizes: Map<String, Long> = emptyMap()): List<File> {
    val key: Comparator<File> = when (mode / 2) {
        0 -> compareBy<File> { it.name.lowercase() }
        // by size: a folder counts with everything inside it (its size is measured in the background; unmeasured ones come as the smallest for now)
        1 -> compareBy<File> { if (it.isDirectory) dirSizes[it.path] ?: -1L else it.length() }
        else -> compareBy<File> { it.lastModified() }
    }
    val by = if (mode % 2 == 1) key.reversed() else key
    return list.sortedWith(if (FilesPrefs.foldersFirst) compareBy<File> { !it.isDirectory }.then(by) else by)
}

/** Entries of a zip file as (name, size); empty when the file cannot be read as a zip. */
private fun exArchiveList(f: File): List<Pair<String, Long>> = runCatching {
    java.util.zip.ZipFile(f).use { z -> z.entries().toList().map { it.name to it.size } }
}.getOrDefault(emptyList())

/** Names containing [q] under [root]; stops after 20 000 entries or 200 hits. Hidden names only when [hidden] is on. */
/**
 * The names under [root] that hold every word of [q], whatever the case, the Turkish letters (ı/i, ş/s, ğ/g …) or the separators ("mito" finds "Mitokondri_sunumu.pptx",
 * "mito sunu" too). A breadth-first walk over the folder lists only (no stat per file), hidden folders and Android/data left out: the folder itself and the ones near it
 * answer first. Best matches first: a name that starts with the words, then a word that starts with them, then anywhere.
 */
internal fun exFind(root: File, q: String, hidden: Boolean, limit: Int = 60_000): List<File> {
    fun fold(t: String): String = buildString(t.length) {
        for (ch in t.lowercase(java.util.Locale.ROOT)) append(when (ch) { 'ı', 'İ', 'î' -> 'i'; 'ş' -> 's'; 'ğ' -> 'g'; 'ü', 'û' -> 'u'; 'ö' -> 'o'; 'ç' -> 'c'; 'â' -> 'a'; '_', '-', '.', '(', ')', '[', ']' -> ' '; else -> ch })
    }
    val words = fold(q).split(' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) return emptyList()
    val hits = ArrayList<Pair<File, Int>>()
    val queue = ArrayDeque<File>(); queue.add(root)
    var seen = 0
    val until = System.currentTimeMillis() + 6_000
    while (queue.isNotEmpty() && seen < limit && hits.size < 400 && System.currentTimeMillis() < until) {
        val d = queue.removeFirst()
        val names = d.list() ?: continue
        for (n in names) {
            seen++
            if (!hidden && n.startsWith(".")) continue
            val f = File(d, n)
            val name = fold(n)
            if (words.all { name.contains(it) }) {
                val rank = when { name.startsWith(words[0]) -> 0; name.contains(" " + words[0]) -> 1; else -> 2 }
                hits += f to rank
            }
            if (!(d.name == "Android" && (n == "data" || n == "obb")) && f.isDirectory) queue.add(f)
        }
    }
    return hits.sortedWith(compareBy<Pair<File, Int>> { it.second }.thenBy { it.first.name.length }).map { it.first }.take(300)
}

/** The Material delete question: a rounded card with a thin edge, a quiet info mark, a bold title, grey text, a soft Cancel and a clear red Delete. */
@Composable
private fun MaterialDeleteDialog(title: String, msg: String, onCancel: () -> Unit, onDelete: () -> Unit) {
    val w = com.umutk.pulse.LocalWindowLook.current
    val edge = if (w.dark) Color(0xFF252525) else Color(0xFFD6D6D6)
    val grey = if (w.dark) Color(0xFF939393) else Color(0xFF6E6E6E)
    androidx.compose.ui.window.Dialog(onCancel) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(w.panel).border(1.dp, edge, RoundedCornerShape(28.dp)).padding(start = 28.dp, end = 20.dp, top = 28.dp, bottom = 20.dp)) {
            Icon(Icons.Outlined.Info, null, Modifier.size(24.dp).align(Alignment.CenterHorizontally), tint = grey)
            Text(title, Modifier.padding(top = 16.dp).align(Alignment.CenterHorizontally), color = w.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(msg, Modifier.padding(top = 12.dp), color = grey, fontSize = 14.sp, lineHeight = 20.sp)
            Row(Modifier.fillMaxWidth().padding(top = 28.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Cancel", "İptal"), Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onCancel).padding(horizontal = 18.dp, vertical = 10.dp), color = w.text.copy(alpha = .75f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(8.dp))
                Text(tr("Delete", "Sil"), Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onDelete).padding(horizontal = 18.dp, vertical = 10.dp), color = Color(0xFFFF453A), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** The results of the empty-folder, largest-file and same-name finders under [dir]. */
private fun exFinder(kind: String, dir: File): List<File> = when (kind) {
    "empty" -> dir.walkTopDown().take(50_000).filter { it != dir && it.isDirectory && it.listFiles()?.isEmpty() == true }.take(200).toList()
    "large" -> dir.walkTopDown().take(50_000).filter { it.isFile }.sortedByDescending { it.length() }.take(50).toList()
    else -> dir.walkTopDown().take(50_000).filter { it.isFile }.groupBy { it.name }.values.filter { it.size > 1 }.flatten().sortedBy { it.name }.take(200)
}

/** The folder of [f] as shown from the storage root, e.g. "/Download". */
private fun exRel(f: File, top: File): String = (f.parentFile?.path ?: top.path).removePrefix(top.path).ifEmpty { "/" }

/** KB under 1 MB, MB under 1 GB, GB above. */
internal fun exSize(b: Long): String {
    val bin = FilesPrefs.binary; val k = if (bin) 1024.0 else 1000.0; val u = if (bin) listOf("KiB", "MiB", "GiB") else listOf("KB", "MB", "GB")
    return when {
        b < k * k -> "%.0f %s".format(b / k, u[0])
        b < k * k * k -> "%.0f %s".format(b / (k * k), u[1])
        else -> "%.1f %s".format(b / (k * k * k), u[2])
    }
}

/** A modification time in the chosen format: 0 smart (drops the year, month or day when they are the current ones), 1 long, 2 ISO. */
internal fun exDate(ms: Long, fmt: Int): String = when (fmt) {
    1 -> DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(ms))
    2 -> java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).format(Date(ms))
    // always the day and the time, even for a file changed today
    3 -> java.text.SimpleDateFormat("d MMMM yyyy HH:mm", java.util.Locale.getDefault()).format(Date(ms))
    else -> exSmartDate(ms)
}

/** Today: only the time. Otherwise: day, the month spelled out, year and time. */
/** The folders whose rows show only the name. */
private fun exReadNamesSet(ctx: Context): Set<String> = exRead(ctx, "ex_names_dirs").toSet()
private fun exWriteNamesSet(ctx: Context, s: Set<String>) = exWrite(ctx, "ex_names_dirs", s.toList())

private fun exSmartDate(ms: Long): String {
    val now = java.util.Calendar.getInstance(); val t = java.util.Calendar.getInstance().apply { timeInMillis = ms }
    val sameYear = now.get(java.util.Calendar.YEAR) == t.get(java.util.Calendar.YEAR)
    val sameMonth = sameYear && now.get(java.util.Calendar.MONTH) == t.get(java.util.Calendar.MONTH)
    val sameDay = sameMonth && now.get(java.util.Calendar.DAY_OF_MONTH) == t.get(java.util.Calendar.DAY_OF_MONTH)
    val loc = java.util.Locale.getDefault()
    // a short date: the short month, the year only when it is not this one
    val months = java.text.DateFormatSymbols.getInstance(loc).shortMonths
    val d = t.get(java.util.Calendar.DAY_OF_MONTH); val y = t.get(java.util.Calendar.YEAR) % 100
    val hm = java.text.SimpleDateFormat("HH:mm", loc).format(Date(ms))
    return when {
        sameDay -> hm
        sameYear -> "$d ${months[t.get(java.util.Calendar.MONTH)]} $hm"
        else -> "$d ${months[t.get(java.util.Calendar.MONTH)]} ${"%02d".format(y)} $hm"
    }
}

/** Documents whose preview is a white page: PDF and the Office / Open Document files. */
internal val EX_PAPER_EXT = setOf("pdf", "docx", "xlsx", "pptx", "odt", "ods", "odp", "doc", "xls", "ppt", "rtf")

private val EX_IMAGE_EXT = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif")

/** A small decoded picture for an image file, or null for anything else or when the device cannot decode it. */
@Composable
internal fun exThumb(f: File): ImageBitmap? {
    if (!FilesPrefs.thumbs || !canPreview(f)) return null
    val ctx = LocalContext.current
    // a row reused for another file must not keep the old file's picture: every new path starts from its own cache entry (or a fresh load)
    // in a dark look a document's page (PDF, Word, Excel, PowerPoint, Open Document) is shown dark, as Office shows it: black paper, white text, its photos as they are
    val dark = com.umutk.pulse.LocalWindowLook.current.dark && f.extension.lowercase() in EX_PAPER_EXT
    // a row scrolled back into view shows its picture in the same frame when it is in memory (the dark copy too): it no longer flashed empty,
    // then as the type icon, then as the picture, which made the list look broken while scrolling in AMOLED
    val first = remember(f.path, dark) { if (dark) Thumbs.cachedDark(f) else Thumbs.cached(f) }
    return produceState(first, f.path, dark) {
        // produceState keeps its last value when its keys change: a reused row would show the previous file's picture (and stop there)
        value = first
        if (value != null) return@produceState
        value = if (dark) Thumbs.loadDark(ctx, f) else Thumbs.load(ctx, f)
    }.value
}

/** Total and free bytes of the shared storage; zeros when the system will not say. */
private fun exStorage(top: File): Pair<Long, Long> = runCatching {
    val s = StatFs(top.path)
    s.totalBytes to s.availableBytes
}.getOrDefault(0L to 0L)

/** Moves [files] into a trash folder at the storage root, replacing the previous trash, so Undo can bring them back. Null when nothing moved. */
private fun exTrash(top: File, files: List<File>): ExUndo? {
    val trash = com.umutk.pulse.PulseDirs.trash().apply { mkdirs() }
    val stamp = System.currentTimeMillis()
    // the moves are recorded in one write; files that cannot be moved are deleted side by side afterwards
    val failed = java.util.Collections.synchronizedList(ArrayList<File>())
    val moves = files.mapIndexedNotNull { i, f ->
        val t = File(trash, "$stamp-$i-${f.name}")
        if (com.umutk.pulse.files.root.RootDo.move(f, t)) (t to f) else { failed += f; null }
    }
    RecycleBin.rememberAll(moves)
    if (failed.isNotEmpty()) {
        val pool = java.util.concurrent.Executors.newFixedThreadPool(12)
        try {
            failed.map { f -> pool.submit { FileJobs.deleteHard(f) } }.forEach { runCatching { it.get() } }
        } finally { pool.shutdown() }
    }
    return if (moves.isEmpty()) null else ExUndo(moves)
}

/** Moves each file back to where it came from; a spot taken since then is skipped. Returns a note when some stayed put. */
private fun exUndo(u: ExUndo): String {
    var failed = 0
    for ((now, was) in u.moves) if (was.exists() || !com.umutk.pulse.files.root.RootDo.move(now, was)) failed++
    return if (failed == 0) "" else "$failed could not be put back"
}

/** Sends [f] to a chooser: Share sends it, Open with opens it. Returns false when the file cannot be handed over. */
internal fun exHandOver(ctx: Context, f: File, share: Boolean): Boolean = runCatching {
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
    val mime = fileMime(f)
    val i = if (share) Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri) else Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
    i.clipData = ClipData.newRawUri("", uri)
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    // both go through the chooser: a bare view intent opens at once in the app that was once picked "Always" (Pulse itself, after one tap), and Open with must ask again
    ctx.startActivity(Intent.createChooser(i, f.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}.isSuccess

/** Shares several files at once (folders are left out: they have no single file to send). False when none could be handed over. */
internal fun exShareMany(ctx: Context, files: List<File>): Boolean = runCatching {
    val list = files.filter { it.isFile }
    val uris = ArrayList<android.net.Uri>(list.map { FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", it) })
    val mimes = list.map { fileMime(it) }.distinct()
    val mime = if (mimes.size == 1) mimes[0] else if (mimes.all { it.substringBefore('/') == mimes[0].substringBefore('/') }) mimes[0].substringBefore('/') + "/*" else "*/*"
    val i = Intent(Intent.ACTION_SEND_MULTIPLE).setType(mime).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
    i.clipData = ClipData.newRawUri("", uris[0]).also { cd -> uris.drop(1).forEach { cd.addItem(ClipData.Item(it)) } }
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    ctx.startActivity(Intent.createChooser(i, "${list.size}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}.isSuccess

/** Pictures (HEIC included) go straight to Samsung Gallery when it is there, else to whatever the phone opens them with; false when nothing took it. */
private fun exOpenInGallery(ctx: Context, f: File): Boolean = runCatching {
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
    val i = Intent(Intent.ACTION_VIEW).setDataAndType(uri, fileMime(f).takeIf { it != "*/*" } ?: "image/*")
    i.clipData = ClipData.newRawUri("", uri)
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    val samsung = "com.sec.android.gallery3d"
    val has = runCatching { ctx.packageManager.getPackageInfo(samsung, 0); true }.getOrDefault(false)
    ctx.startActivity(if (has) i.setPackage(samsung) else i)
}.isSuccess

private fun exCopy(ctx: Context, text: String) {
    ctx.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("path", text))
}

/** Size, modified date and item count, and the MD5 and SHA-256 of a file. A folder's size counts everything inside it. */
private fun exProps(f: File): ExProps {
    val kids = if (f.isDirectory) f.walkTopDown().drop(1).toList() else emptyList()
    val size = if (f.isDirectory) kids.filter { it.isFile }.sumOf { it.length() } else f.length()
    val (md5, sha) = if (f.isFile) runCatching { exHash(f) }.getOrDefault("-" to "-") else ("-" to "-")
    val modified = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(f.lastModified()))
    return ExProps(size, modified, kids.size, md5, sha)
}

/** MD5 and SHA-256 in one pass over the file. */
private fun exHash(f: File): Pair<String, String> {
    val md5 = MessageDigest.getInstance("MD5")
    val sha = MessageDigest.getInstance("SHA-256")
    com.umutk.pulse.files.root.RootDo.read(f).buffered().use { ins ->
        val buf = ByteArray(64 * 1024)
        while (true) {
            val n = ins.read(buf)
            if (n < 0) break
            md5.update(buf, 0, n)
            sha.update(buf, 0, n)
        }
    }
    return md5.digest().hex() to sha.digest().hex()
}

private fun ByteArray.hex(): String = joinToString("") { "%02x".format(it) }

/** Copies or moves the clipped files into [dir]; a name already there gets a number. Each rename goes into [moved] for Undo. Returns a note when something failed. */
/** Copies on their way ("source>folder"), so the same paste is not started twice. */
private val exPasting: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

private fun paste(ctx: Context, c: Clip, dir: File, moved: MutableList<Pair<File, File>>): String {
    var failed = 0
    var same = 0
    // a real copy of 2 MB or more (also a move across storage) shows its progress in a notification that stays when Pulse goes to the background
    val total by lazy { c.files.sumOf { FileJobs.treeSize(it) } }
    var job: FileJob? = null
    var inside = 0
    for (src in c.files) {
        // a folder into itself or one of its own folders would copy without end (the walk met its own copy): skipped and said
        if (src.isDirectory && (dir.path == src.path || dir.path.startsWith(src.path + "/"))) { inside++; continue }
        var target = File(dir, src.name)
        // a copy of the very same file is already there (same name, same size): it is not copied again as "1-name"
        if (!c.move && target.isFile && src.isFile && target.length() == src.length() && target.canonicalPath != src.canonicalPath) { same++; continue }
        var n = 1
        while (target.exists()) target = File(dir, "$n-${src.name}").also { n++ }
        val ok = runCatching {
            if (c.move && com.umutk.pulse.files.root.RootDo.move(src, target)) { moved += (target to src); FilesKeep.moved(src, target); true }
            else {
                // every real copy shows its bar in Files at once (and in a notification), not only the big ones
                if (job == null) job = FileJobs.begin(ctx, if (c.move) tr("Moving", "Taşınıyor") else tr("Copying", "Kopyalanıyor"), total)
                // refused by Android, or a folder it does not list: root copies it
                val shut = Shell.root == true && (!File(src.path).canRead() || src.isDirectory && com.umutk.pulse.files.root.RootDo.walk(src).any { !File(it.path).canRead() })
                if (!shut || !com.umutk.pulse.files.root.RootDo.copy(src, target)) FileJobs.copyTree(src, target, job)
                // the source of a move across storage goes through the native rm (far faster than walking it here)
                if (c.move && job?.cancelled != true) { FilesKeep.moved(src, target); if (src.isDirectory) runCatching { ProcessBuilder("rm", "-rf", src.absolutePath).redirectErrorStream(true).start().apply { inputStream.readBytes() }.waitFor() }; if (src.exists()) src.deleteRecursively() }
                true
            }
        }.getOrDefault(false)
        if (!ok) failed++
    }
    job?.let { FileJobs.end(ctx, it, if (it.cancelled) tr("Cancelled", "İptal edildi") else if (failed == 0) tr("Done: ${c.files.size} items", "Bitti: ${c.files.size} öğe") else tr("$failed could not be copied", "$failed öğe kopyalanamadı")) }
    if (inside > 0) return tr("A folder cannot go into itself", "Klasör kendi içine yapıştırılamaz")
    if (failed == 0 && same > 0) return tr("$same already here", "$same öğe zaten burada")
    return if (failed == 0) "" else "$failed could not be pasted"
}


/** Root: whether the phone grants it, the one root action (trim app caches), and what each app holds on disk. */
@Composable
fun RootPage() {
    val has = Shell.root == true
    val scope = rememberCoroutineScope()
    var apps by remember { mutableStateOf<List<Pair<String, Long>>?>(null) }
    var done by remember { mutableStateOf(false) }
    LaunchedEffect(has) { if (has) apps = withContext(Dispatchers.IO) { Guard.appData() } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilesIc("info", if (has) Look.accent else T.sub, 22.dp)
                Spacer(Modifier.width(10.dp))
                Text(if (has) "Root is granted" else "No root on this phone", color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                if (has) Box(Modifier.clickable {
                    scope.launch {
                        withContext(Dispatchers.IO) { Shell.run("pm trim-caches 999G") }
                        done = true
                    }
                }) { FilesIc("clean", Look.accent, 22.dp) }
            }
        }
        if (has) PCard {
            Text("Data per app", color = Look.accent, fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            val a = apps
            if (a == null) Text("Measuring…", color = T.sub, fontSize = 13.sp)
            else a.take(25).forEach { (pkg, sz) ->
                Row { Text(pkg, color = T.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)); Text(Guard.gb(sz), color = T.sub, fontSize = 12.sp) }
            }
        }
        if (done) Text("Caches trimmed", color = Look.accent, fontSize = 12.sp)
    }
}

private val TEXT_EXT = setOf("txt", "md", "json", "csv", "log", "xml", "html", "htm", "kt", "java", "py", "sh", "gradle", "properties", "yml", "yaml", "ini", "cfg")
private val IMAGE_EXT = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp")
private const val TEXT_PREVIEW_MAX_BYTES = 2 * 1024 * 1024
private const val TEXT_PREVIEW_CHUNK_CHARS = 2048

private fun textPreviewRows(text: String): List<String> {
    val rows = ArrayList<String>()
    var lineStart = 0
    while (lineStart < text.length) {
        val lineEnd = text.indexOf('\n', lineStart).let { if (it < 0) text.length else it }
        if (lineStart == lineEnd) {
            rows += " "
        } else {
            var chunkStart = lineStart
            while (chunkStart < lineEnd) {
                var chunkEnd = minOf(chunkStart + TEXT_PREVIEW_CHUNK_CHARS, lineEnd)
                if (chunkEnd < lineEnd && Character.isHighSurrogate(text[chunkEnd - 1]) && Character.isLowSurrogate(text[chunkEnd])) chunkEnd--
                rows += text.substring(chunkStart, chunkEnd).removeSuffix("\r")
                chunkStart = chunkEnd
            }
        }
        lineStart = if (lineEnd < text.length) lineEnd + 1 else lineEnd
    }
    return rows
}

/** A picture that zooms with pinch (1x to 5x) and pans while zoomed. */
@Composable
private fun ZoomPic(img: ImageBitmap) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxWidth().height(380.dp).clipToBounds().pointerInput(Unit) {
        detectTransformGestures { _, pan, zoom, _ ->
            scale = (scale * zoom).coerceIn(1f, 5f)
            offset = if (scale > 1f) offset + pan else Offset.Zero
        }
    }) {
        Image(img, null, Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y }, contentScale = ContentScale.Fit)
    }
}

/** Shows a picture or a text preview (up to 2 MB, rendered as visible chunks); text files up to 200 KB can also be edited. */
@Composable
private fun FileViewer(f: File, onOpen: (File) -> Unit, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val ext = f.extension.lowercase()
    val image = remember(f) {
        if (ext in IMAGE_EXT) runCatching {
            imgDecode(ctx, ImgSrc(android.net.Uri.fromFile(f), f, f.name), 2048)?.asImageBitmap()
        }.getOrNull() else null
    }
    val text = remember(f) {
        if (image == null && ext in TEXT_EXT) runCatching { f.inputStream().use { FileDecode.decode(it.readUpTo(TEXT_PREVIEW_MAX_BYTES)).text } }.getOrNull() else null
    }
    val editable = text != null && f.length() <= 200_000L
    val textRows = remember(text) { text?.let(::textPreviewRows).orEmpty() }
    var editing by remember(f) { mutableStateOf(false) }
    var body by remember(f) { mutableStateOf(text.orEmpty()) }
    var note by remember(f) { mutableStateOf("") }
    WinAlert(
        onDismissRequest = onDismiss,
        containerColor = if (T.dark) Color.Black else null,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(f.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (editable && !editing) { ExAct("edit", T.sub) { editing = true } }
                if (editing) {
                    ExAct("save", Look.accent) {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { runCatching { f.writeText(body) }.isSuccess }
                            note = if (ok) "Saved" else "Could not save"
                            if (ok) editing = false
                        }
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when {
                    image != null -> ZoomPic(image)
                    editing -> Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                        BasicTextField(body, { body = it }, Modifier.fillMaxWidth(),
                            textStyle = TextStyle(color = T.text, fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                            cursorBrush = SolidColor(Look.accent))
                    }
                    text != null -> {
                        val tl = rememberLazyListState()
                        Box(Modifier.heightIn(max = 420.dp)) {
                            LazyColumn(Modifier.fillMaxWidth(), state = tl) {
                                items(textRows.size) { index ->
                                    Text(textRows[index], color = T.text, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                            FastScroller(tl, Look.accent, Modifier.align(Alignment.CenterEnd))
                        }
                    }
                    else -> Text("No preview for this file", color = T.sub, fontSize = 13.sp)
                }
                if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton({ onOpen(f) }) { Text("Open") } },
        dismissButton = { TextButton({ onDismiss() }) { Text("Close") } },
    )
}


/** Unpacks a zip into a folder beside it (named after the zip); entries that would leave the folder are refused. Returns a note on failure. */
private fun unzip(z: File, dir: File): String {
    val base = z.nameWithoutExtension
    var target = File(dir, base)
    var n = 1
    while (target.exists()) target = File(dir, "$base ($n)").also { n++ }
    return runCatching {
        target.mkdirs()
        val root = target.canonicalPath + File.separator
        java.util.zip.ZipInputStream(z.inputStream().buffered()).use { zin ->
            var e = zin.nextEntry
            while (e != null) {
                val out = File(target, e.name)
                if (!out.canonicalPath.startsWith(root)) throw SecurityException("unsafe entry")
                if (e.isDirectory) out.mkdirs() else { out.parentFile?.mkdirs(); out.outputStream().use { zin.copyTo(it) } }
                zin.closeEntry()
                e = zin.nextEntry
            }
        }
        ""
    }.getOrElse { "Could not extract ${z.name}" }
}

/** A Fluent outline from FluentPaths in every look (the header tool icons stay the same whatever the design). */
@Composable
private fun FluentGlyph(k: String, tint: Color, size: androidx.compose.ui.unit.Dp) {
    val paths = remember(k) { (com.umutk.pulse.FluentPaths.map[k] ?: com.umutk.pulse.FluentPaths.map["info"]!!).map { androidx.compose.ui.graphics.vector.PathParser().parsePathString(it).toPath() } }
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) { paths.forEach { drawPath(it, tint) } }
    }
}

/** The file tools in the header: Windows 95 gets a flat grey bar of raised buttons, Windows 7 a light glossy command bar; the other looks keep plain icons. */
@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun ExToolbar(onTab: (String) -> Unit, onLong: (String) -> Unit) {
    val tools = listOf("tree" to "sizes", "types" to "filetypes", "cache" to "clean")
    val t = T
    val barMod = when (t.id) {
        "win95" -> Modifier.background(Color(0xFFC0C0C0)).bevel(true).padding(2.dp)
        "win7" -> Modifier.clip(RoundedCornerShape(3.dp)).background(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF0F4FA), Color(0xFFDCE5F2), Color(0xFFE9EFF8)))).border(1.dp, Color(0xFFB5C4D9), RoundedCornerShape(3.dp)).padding(horizontal = 2.dp, vertical = 1.dp)
        else -> Modifier
    }
    Row(barMod, verticalAlignment = Alignment.CenterVertically) {
        tools.forEachIndexed { i, (k, icon) ->
            when (t.id) {
                "win95" -> {
                    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    val down by src.collectIsPressedAsState()
                    Box(Modifier.padding(horizontal = 1.dp).size(26.dp).background(Color(0xFFC0C0C0)).bevel(!down).combinedClickable(src, null, onClick = { onTab(k) }, onLongClick = { onLong(k) }), contentAlignment = Alignment.Center) { FluentGlyph(icon, Color.Black, 16.dp) }
                }
                "win7" -> {
                    if (i > 0) Box(Modifier.width(1.dp).height(18.dp).background(Color(0xFFC9D5E6)))
                    Box(Modifier.size(width = 30.dp, height = 26.dp).combinedClickable(onClick = { onTab(k) }, onLongClick = { onLong(k) }), contentAlignment = Alignment.Center) { FluentGlyph(icon, Color(0xFF2B4F86), 16.dp) }
                }
                else -> Box(Modifier.size(36.dp).combinedClickable(onClick = { onTab(k) }, onLongClick = { onLong(k) }), contentAlignment = Alignment.Center) { FluentGlyph(icon, t.text, 22.dp) }
            }
        }
    }
}

/** A file of no known extension that starts like a web page. */
/** Program and binary files the Files app opens in its own viewer (not in another app). */
internal val EX_BIN = setOf("dex", "odex", "vdex", "oat", "so", "class", "bin", "elf")

/** The first bytes are valid UTF-8 text with no NUL and no stray control characters. */
private fun exLooksText(f: File): Boolean = runCatching {
    f.inputStream().use { i ->
        val b = ByteArray(4096); val n = i.read(b)
        if (n <= 0) return@use false
        if ((0 until n).any { k -> val v = b[k].toInt() and 0xFF; v == 0 || (v < 9) || (v in 14..31 && v != 27) }) return@use false
        // a cut multi-byte character at the end of the block is not an error
        val dec = Charsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT).onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
        val cut = (0..3).firstOrNull { c -> n - c > 0 && runCatching { dec.reset(); dec.decode(java.nio.ByteBuffer.wrap(b, 0, n - c)); true }.getOrDefault(false) }
        cut != null
    }
}.getOrDefault(false)

private fun exLooksHtml(f: File): Boolean = runCatching {
    f.inputStream().use { i -> val b = ByteArray(600); val n = i.read(b); n > 0 && String(b, 0, n, Charsets.UTF_8).trimStart().lowercase().let { it.startsWith("<!doctype html") || it.startsWith("<html") || it.contains("<head") || it.contains("<body") } }
}.getOrDefault(false)

/** A web page of the phone drawn inside the app, scripts and WebGL included. */
@Composable
private fun ExHtmlViewer(f: File, onClose: () -> Unit, @Suppress("UNUSED_PARAMETER") onSource: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        // full screen: bars hidden (a swipe shows them for a moment), the page under everything, only a round back button floating top left
        val view = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.DisposableEffect(Unit) {
            val w = (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
            val ctl = w?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
            ctl?.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            ctl?.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            onDispose { ctl?.show(androidx.core.view.WindowInsetsCompat.Type.systemBars()) }
        }
        Box(Modifier.fillMaxSize().background(Color.White)) {
            androidx.compose.ui.viewinterop.AndroidView(modifier = Modifier.fillMaxSize(), factory = { c ->
                android.webkit.WebView(c).apply {
                    setBackgroundColor(android.graphics.Color.WHITE)
                    // the page is served from its folder on a made-up https address: ES modules, import maps, fetch() and WebGL textures
                    // beside it work (three.js and the like), which a file:// page is refused; MHTML still opens as the file itself
                    val dir = f.absoluteFile.parentFile
                    if (f.extension.lowercase() in setOf("mht", "mhtml") || dir == null) {
                        settings.javaScriptEnabled = true; settings.allowFileAccess = true; settings.domStorageEnabled = true
                        settings.useWideViewPort = true; settings.loadWithOverviewMode = true
                        settings.setSupportZoom(true); settings.builtInZoomControls = true; settings.displayZoomControls = false
                        webChromeClient = android.webkit.WebChromeClient(); webViewClient = android.webkit.WebViewClient()
                        loadUrl("file://" + f.absolutePath)
                    } else { HtmlServe.setup(this, dir); loadUrl(HtmlServe.url(dir, f)) }
                }
            })
            Box(Modifier.padding(12.dp).size(40.dp).clip(CircleShape).background(Color.Black.copy(alpha = .45f)).clickable { onClose() }, contentAlignment = Alignment.Center) {
                FilesIc("back", Color.White, 22.dp)
            }
        }
    }
}

internal val EX_VIDEO = setOf("mp4", "mkv", "webm", "mov", "avi", "3gp", "m4v", "ts", "flv", "wmv", "mpg", "mpeg", "m2ts", "ogv") + ExMore.VIDEO_MORE

/** Starts Pulse's video player on [f]. False when it cannot be started (the caller then falls back to the other ways). */
internal fun exOpenInPulseVideo(ctx: Context, f: File): Boolean = runCatching {
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
    val i = Intent(ctx, com.umutk.pulse.ExtraToolActivity::class.java).setAction(Intent.ACTION_VIEW).setDataAndType(uri, "video/*").putExtra("route", "video")
    i.clipData = ClipData.newRawUri("", uri)
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    ctx.startActivity(i)
}.isSuccess

internal val EX_AUDIO = setOf("mp3", "ogg", "oga", "opus", "wav", "flac", "m4a", "aac", "amr") + ExMore.AUDIO_MORE

/** The player of the music files tapped in Files: one file at a time, played in place, with speed. */
internal object ExAudio {
    private var mp: android.media.MediaPlayer? = null
    var file by mutableStateOf<File?>(null)
    var playing by mutableStateOf(false)
    var pos by mutableStateOf(0)
    var dur by mutableStateOf(0)
    var speed by mutableStateOf(1f)

    fun play(f: File) {
        stop()
        val p = android.media.MediaPlayer()
        runCatching {
            p.setDataSource(f.path); p.prepare(); p.setOnCompletionListener { playing = false; pos = 0 }
            mp = p; file = f; dur = p.duration; pos = 0
            p.start(); applySpeed(); playing = true
        }.onFailure { runCatching { p.release() }; mp = null; file = null }
    }
    private fun applySpeed() {
        val p = mp ?: return
        // speed needs Android 6; it is set while playing (a paused player would start on setting it)
        if (android.os.Build.VERSION.SDK_INT >= 23 && p.isPlaying) runCatching { p.playbackParams = p.playbackParams.setSpeed(speed) }
    }
    fun toggle() { val p = mp ?: return; if (p.isPlaying) { p.pause(); playing = false } else { p.start(); applySpeed(); playing = true } }
    fun seek(ms: Int) { mp?.seekTo(ms); pos = ms }
    fun nextSpeed() { speed = when { speed < .9f -> 1f; speed < 1.1f -> 1.25f; speed < 1.4f -> 1.5f; speed < 1.9f -> 2f; else -> .75f }; applySpeed() }
    fun tick() { val p = mp ?: return; if (p.isPlaying) pos = p.currentPosition }
    fun stop() { runCatching { mp?.stop() }; runCatching { mp?.release() }; mp = null; file = null; playing = false; pos = 0; dur = 0 }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.ExMiniPlayer() {
    val f = ExAudio.file ?: return
    LaunchedEffect(f) { while (true) { ExAudio.tick(); kotlinx.coroutines.delay(250) } }
    fun mmss(ms: Int) = "%d:%02d".format(ms / 60000, ms / 1000 % 60)
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp).clip(RoundedCornerShape(16.dp)).background(T.panel).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clickable { ExAudio.toggle() }, contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(if (ExAudio.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Look.accent, modifier = Modifier.size(26.dp))
            }
            Text(f.nameWithoutExtension, Modifier.weight(1f).padding(horizontal = 6.dp), color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(mmss(ExAudio.pos) + " / " + mmss(ExAudio.dur), color = T.sub, fontSize = 11.sp)
            Text(("%.2f".format(ExAudio.speed).trimEnd('0').trimEnd('.')) + "x", Modifier.clip(RoundedCornerShape(10.dp)).clickable { ExAudio.nextSpeed() }.padding(horizontal = 8.dp, vertical = 6.dp), color = Look.accent, fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
            Box(Modifier.size(32.dp).clickable { ExAudio.stop() }, contentAlignment = Alignment.Center) { androidx.compose.material3.Icon(Icons.Rounded.Close, null, tint = T.sub, modifier = Modifier.size(18.dp)) }
        }
        com.umutk.pulse.PSlider(if (ExAudio.dur > 0) ExAudio.pos.toFloat() / ExAudio.dur else 0f, { ExAudio.seek((it * ExAudio.dur).toInt()) }, 0f..1f, onDone = {})
    }
}

/** Paste button above the "+" while the clipboard holds something: tap pastes here, long press clears the clipboard; the badge counts the items. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun androidx.compose.foundation.layout.BoxScope.ExPasteFab(count: Int, move: Boolean, onPaste: () -> Unit, onClear: () -> Unit) {
    val win = Opt.authentic && LocalWindowLook.current.id in com.umutk.pulse.winButtonLooks
    val shape = RoundedCornerShape(if (win) (if (LocalWindowLook.current.id == "win95") 0.dp else 4.dp) else 14.dp)
    Box(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 24.dp, bottom = 16.dp + 56.dp + 12.dp + (if (com.umutk.pulse.files.home.FilesNavPrefs.floatingNow) 60.dp else 0.dp))) {
        // the paste button and, to its left, an ✕ that drops what was cut or copied (a long press on paste does the same)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).shadow(3.dp, shape).clip(shape).background(T.panel).border(1.dp, T.line, shape).clickable(onClick = onClear), contentAlignment = Alignment.Center) {
                FilesIc("close", T.text, 18.dp)
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(44.dp).shadow(4.dp, shape).clip(shape).background(T.panel).border(1.dp, Look.accent, shape).combinedClickable(onClick = onPaste, onLongClick = onClear), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.ContentPaste, null, Modifier.size(22.dp), Look.accent)
            }
        }
        Box(Modifier.align(Alignment.TopEnd).offset(6.dp, (-6).dp).size(18.dp).clip(CircleShape).background(Look.accent), contentAlignment = Alignment.Center) {
            // the number sits in the middle of the dot: no font padding, one line as tall as the text, and the same size whatever the phone's font size
            val fs = with(androidx.compose.ui.platform.LocalDensity.current) { 10.dp.toSp() }
            Text(if (count > 99) "99" else "$count", color = com.umutk.pulse.onAccent(Look.accent), maxLines = 1, softWrap = false,
                style = androidx.compose.ui.text.TextStyle(fontSize = fs, lineHeight = fs, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.Both)))
        }
    }
}

/** Floating search at the bottom-left: a round button that expands into a field (clear + close); Enter calls [onSearch]. Material = pill, the other looks = square. */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun androidx.compose.foundation.layout.BoxScope.ExSearchBar(top: Boolean, open: Boolean, onOpen: () -> Unit, query: String, onQuery: (String) -> Unit, onSearch: () -> Unit, onClose: () -> Unit, all: Boolean,
    deep: Boolean = false, onDeep: () -> Unit = {}, onLongOpen: () -> Unit = onOpen, onAll: () -> Unit) {
    val shape = if (T.material) RoundedCornerShape(28.dp) else RoundedCornerShape(0.dp)
    val amoled = T.id == "amoled" || (T.material && T.dark && T.bg.luminance() < .01f)
    val fr = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(open) { if (open) runCatching { fr.requestFocus() } }
    // the standalone Files app: the search button is the one at the top right; the field grows out of it to the left, over the header
    if (top) {
        androidx.compose.animation.AnimatedVisibility(open, Modifier.align(Alignment.TopEnd).fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            enter = androidx.compose.animation.expandHorizontally(expandFrom = Alignment.End) + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.shrinkHorizontally(shrinkTowards = Alignment.End) + androidx.compose.animation.fadeOut()) {
            Row(Modifier.fillMaxWidth().height(48.dp).clip(shape).background(T.panel), verticalAlignment = Alignment.CenterVertically) {
                PField(query, onQuery, tr("Search", "Ara"), Modifier.weight(1f).focusRequester(fr), onDone = onSearch)
                // search the whole storage instead of this folder
                Box(Modifier.size(44.dp).clickable(onClick = onAll), contentAlignment = Alignment.Center) { ExGlyph(Icons.Outlined.Public, "globe", if (all) Look.accent else T.sub, 22.dp) }
                // the cross at the right end clears the text first, then closes the field
                Box(Modifier.size(44.dp).clickable { if (query.isNotEmpty()) onQuery("") else onClose() }, contentAlignment = Alignment.Center) { ExIcon("close", T.text, 20.dp) }
            }
        }
        return
    }
    Row(Modifier.align(Alignment.BottomStart).navigationBarsPadding().imePadding().padding(start = 16.dp, bottom = 16.dp, end = if (open) 88.dp else 0.dp)
        .then(if (open) Modifier.fillMaxWidth() else Modifier)
        // AMOLED: the bar is pure black like the page, only a thin light edge marks it (it was a grey slab with a second grey pill inside)
        .then(if (amoled) Modifier else Modifier.shadow(6.dp, shape)).clip(shape).background(if (amoled) Color.Black else if (T.panel.luminance() < .03f) Color(0xFF1E1E1E) else T.panel)
        .then(if (T.dark) Modifier.border(1.dp, Color.White.copy(alpha = if (amoled) .22f else .16f), shape) else Modifier).then(if (!open) Modifier.combinedClickable(onLongClick = onLongOpen, onClick = onOpen) else Modifier),
        verticalAlignment = Alignment.CenterVertically) {
        if (!open) Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) { ExIcon("search", T.text, 24.dp) }
        else {
            Box(Modifier.size(44.dp).clickable(onClick = onClose), contentAlignment = Alignment.Center) { ExIcon("back", T.text, 20.dp) }
            // this folder only (the whole phone is the search at the top)
            val hint = if (deep) tr("Search here and below", "Burada ve altında ara") else tr("Search this folder", "Bu klasörde ara")
            // Material / AMOLED: the text sits straight on the bar (one line, no second pill and no second magnifier inside it)
            if (T.material) ExBarField(query, onQuery, hint, Modifier.weight(1f).focusRequester(fr), onSearch)
            else PField(query, onQuery, hint, Modifier.weight(1f).focusRequester(fr), onDone = onSearch)
            if (query.isNotEmpty()) Box(Modifier.size(44.dp).clickable { onQuery("") }, contentAlignment = Alignment.Center) { ExIcon("close", T.sub, 20.dp) }
            // the folders under this one too: lit while on
            Box(Modifier.size(44.dp).clickable(onClick = onDeep), contentAlignment = Alignment.Center) { FilesIc("foldersCopy", if (deep) Look.accent else T.sub, 22.dp) }
            // the whole storage
            Box(Modifier.size(44.dp).clickable(onClick = onAll), contentAlignment = Alignment.Center) { ExGlyph(Icons.Outlined.Public, "globe", if (all) Look.accent else T.sub, 22.dp) }
        }
    }
}

/** The text of the floating search bar in Material / AMOLED: no box of its own, the hint on one line (it broke onto two lines in a narrow bar). */
@Composable
private fun ExBarField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier, onDone: () -> Unit) {
    androidx.compose.foundation.text.BasicTextField(value, onChange, modifier.padding(vertical = 14.dp), singleLine = true,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { onDone() }),
        textStyle = androidx.compose.ui.text.TextStyle(color = T.text, fontSize = 16.sp), cursorBrush = androidx.compose.ui.graphics.SolidColor(Look.accent),
        decorationBox = { inner -> Box(contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text(hint, color = T.sub, fontSize = 16.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            inner()
        } })
}

/** Floating "+" at the bottom-right: Material = speed-dial, Windows looks (Opt.authentic) = a copy of Explorer's "New" menu. [pick] gets "folder" or the file extension. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.ExNewFab(pick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val win = Opt.authentic && LocalWindowLook.current.id in com.umutk.pulse.winButtonLooks
    val go: (String) -> Unit = { open = false; pick(it) }
    if (open && !win) Box(Modifier.fillMaxSize().clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { open = false })
    // both children sit at the bottom-right of this box, so the speed dial grows upward from the button
    Box(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(16.dp).padding(bottom = if (com.umutk.pulse.files.home.FilesNavPrefs.floatingNow) 60.dp else 0.dp)) {
        if (open && !win) Column(Modifier.align(Alignment.BottomEnd).padding(bottom = 68.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("txt" to Icons.Outlined.NoteAdd, "folder" to Icons.Outlined.CreateNewFolder).forEach { (k, ic) ->
                Row(Modifier.clip(RoundedCornerShape(28.dp)).background(T.panel).clickable { go(k) }.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (k == "folder") tr("New folder", "Yeni klasör") else tr("New file", "Yeni dosya"), color = T.text, fontSize = 14.sp)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).background(fabFill()), contentAlignment = Alignment.Center) { Icon(ic, null, Modifier.size(22.dp), fabMark()) }
                }
            }
        }
        val fabShape = RoundedCornerShape(if (win && LocalWindowLook.current.id == "win95") 0.dp else 16.dp)
        Box(Modifier.align(Alignment.BottomEnd).size(56.dp).shadow(6.dp, fabShape).clip(fabShape).background(fabFill()).clickable { open = !open }, contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Add, null, Modifier.size(28.dp).rotate(if (open) 45f else 0f), fabMark())
        if (win) ThemedMenu(open, { open = false }) {
            val sub = com.umutk.pulse.LocalMenuStyle.current.sub
            ThemedMenuItem(tr("Folder", "Klasör"), { go("folder") }, leading = { ExIcon("folder", Color(0xFFE8B84A), 18.dp) })
            ThemedMenuItem(tr("Text Document", "Metin Belgesi"), { go("txt") }, leading = { ExIcon("filetypes", sub, 18.dp) })
            listOf(
                Triple(com.umutk.pulse.OfKind.WORD, "docx", tr("Microsoft Word Document", "Microsoft Word Belgesi")),
                Triple(com.umutk.pulse.OfKind.EXCEL, "xlsx", tr("Microsoft Excel Worksheet", "Microsoft Excel Çalışma Sayfası")),
                Triple(com.umutk.pulse.OfKind.PPT, "pptx", tr("Microsoft PowerPoint Presentation", "Microsoft PowerPoint Sunusu")),
                Triple(com.umutk.pulse.OfKind.PDF, "pdf", tr("PDF Document", "PDF Belgesi")),
            ).forEach { (k, e, l) -> ThemedMenuItem(l, { go(e) }, leading = { com.umutk.pulse.OfLogo(k, 18.dp) }) }
        }
        }
    }
}


/** Where each folder was scrolled to when it was left, so going back (or opening it again) continues from there. */
object ExScroll {
    /** The top of the scrolling list on the screen (px), to tell where the rows start inside the scrolled content. */
    @Volatile var viewTop = 0f
    val memo = HashMap<String, Int>()
    /** The page each folder of thousands was left on (see EX_PAGE). */
    val pages = HashMap<String, Int>()
    var live: androidx.compose.foundation.ScrollState? = null
}


/** Where the Files browser was last (kept in memory, so a trip to another tab of the Files app and back lands in the same folder). */
object ExNav { var lastHere: String? = null }

/** Folder sizes: everything under a folder, measured once (up to 300 000 files) and kept until the folder changes. */
object ExDirSizes {
    private val cache = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, Long>>()   // path -> (bytes, last modified when measured)
    @Volatile private var store: File? = null
    fun cached(d: File): Long? = cache[d.path]?.takeIf { it.second == d.lastModified() }?.first
    fun measure(d: File): Long {
        cached(d)?.let { return it }
        var total = 0L; var n = 0
        runCatching { d.walkTopDown().onEnter { true }.forEach { f -> if (f.isFile) total += f.length(); if (++n > 300_000) return@runCatching } }
        cache[d.path] = total to d.lastModified()
        return total
    }

    /**
     * While Files is closed (Pulse's process starting, Files going to the background) the folders of the storage root and of its
     * first level are measured in the background and kept on disk, so Files opens with the sizes (and the storage use) already known.
     */
    fun warm(c: Context) {
        val app = c.applicationContext
        // Files is opened again and again: one measuring thread at a time
        if (!warming.compareAndSet(false, true)) return
        Thread({ try { warmNow(app) } finally { warming.set(false) } }, "pulse-dirsizes").apply { priority = Thread.MIN_PRIORITY; isDaemon = true }.start()
    }
    private val warming = java.util.concurrent.atomic.AtomicBoolean(false)

    /** At a process start (StartupQueue): measured again only when the last measure is over six hours old, since Files measures again each time it opens. */
    fun warmIfOld(c: Context) {
        val f = File(c.applicationContext.filesDir, "ex_dirsizes.tsv")
        val age = if (f.isFile) System.currentTimeMillis() - f.lastModified() else Long.MAX_VALUE
        if (age < 6 * 3_600_000L) return
        // on battery the old measure serves for up to three days
        if (age < 72 * 3_600_000L && !Lean.mayRunHeavy(c)) return
        HeavyGate.tryRun(c.applicationContext) { warmNow(c.applicationContext) }
    }

    /**
     * One pass: each folder of the second level is walked (or taken from the cache), a first-level folder is its own files plus its folders, and the root is its files
     * plus its folders. The older code walked the whole storage three times over (each level again, then the root from the top), seconds of disk and CPU each start.
     */
    @Synchronized fun warmNow(app: Context) {
        runCatching {
            val f = File(app.filesDir, "ex_dirsizes.tsv"); store = f
            if (cache.isEmpty() && f.isFile) f.readLines().forEach { l -> l.split('\t').takeIf { it.size == 3 }?.let { cache[it[0]] = (it[1].toLongOrNull() ?: 0L) to (it[2].toLongOrNull() ?: 0L) } }
            val top = android.os.Environment.getExternalStorageDirectory()
            var rootTotal = 0L
            top.listFiles()?.forEach { d ->
                if (!d.isDirectory) { rootTotal += d.length(); return@forEach }
                if (d.name == "Android") { rootTotal += measure(d); return@forEach }
                var t = 0L
                d.listFiles()?.forEach { k -> t += if (k.isDirectory) measure(k) else k.length() }
                cache[d.path] = t to d.lastModified()
                rootTotal += t
            }
            cache[top.path] = rootTotal to top.lastModified()
            f.writeText(cache.entries.joinToString("") { "${it.key}\t${it.value.first}\t${it.value.second}\n" })
        }
    }
}

/** One app that takes a share: its name, its icon and the activity to start. */
private class ShareTarget(val label: String, val icon: androidx.compose.ui.graphics.ImageBitmap?, val comp: android.content.ComponentName, val key: String = "share")

/** Puts [picks] (folders with everything inside) into one zip under the app's cache and returns it; the zip is named after the one item or after how many there are. */
private fun exZipForShare(ctx: Context, picks: List<File>): File {
    val dir = File(ctx.cacheDir, "share").apply { deleteRecursively(); mkdirs() }
    val out = File(dir, (if (picks.size == 1) picks[0].name else "Pulse-${picks.size}-items") + ".zip")
    java.util.zip.ZipOutputStream(out.outputStream().buffered()).use { z ->
        picks.forEach { root ->
            val base = root.parentFile ?: root
            com.umutk.pulse.files.root.RootDo.walk(root).filter { it.isFile }.forEach { f ->
                z.putNextEntry(java.util.zip.ZipEntry(f.relativeTo(base).path.replace('\\', '/'))); com.umutk.pulse.files.root.RootDo.read(f).use { it.copyTo(z) }; z.closeEntry()
            }
        }
    }
    return out
}

/** The Share button: the apps that take the files in a row at the top, then the other ways to send them (a zip with the folders, Bluetooth, the names, the paths). */
/** Whether Share opens the phone's own Share menu instead of Pulse's sheet (off by default: Pulse's sheet). */
object ShareMenuPref {
    fun system(c: android.content.Context): Boolean = c.getSharedPreferences("pulse_share", android.content.Context.MODE_PRIVATE).getBoolean("system", false)
    fun set(c: android.content.Context, on: Boolean) = c.getSharedPreferences("pulse_share", android.content.Context.MODE_PRIVATE).edit().putBoolean("system", on).apply()
    private fun sp(c: android.content.Context) = c.getSharedPreferences("pulse_share", android.content.Context.MODE_PRIVATE)
    /** People of the messaging apps in a row over the apps, one tap sends straight to that chat (off by default). */
    fun people(c: android.content.Context): Boolean = sp(c).getBoolean("people", false)
    fun setPeople(c: android.content.Context, on: Boolean) = sp(c).edit().putBoolean("people", on).apply()
    /** The apps shared to, the last one first ("package/activity"). */
    fun recent(c: android.content.Context): List<String> = sp(c).getString("recent", "").orEmpty().split('|').filter { it.isNotBlank() }
    fun used(c: android.content.Context, comp: android.content.ComponentName) {
        val k = comp.packageName + "/" + comp.className
        sp(c).edit().putString("recent", (listOf(k) + recent(c).filter { it != k }).take(12).joinToString("|")).apply()
    }
    /** The messaging apps, in the order they come after the recent ones: Beeper first, then the others. */
    val MESSAGING = listOf(
        "com.beeper.android", "com.beeper.chat", "com.beeper.ios",
        "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "org.telegram.messenger.web", "org.thunderdog.challegram", "org.thoughtcrime.securesms",
        "com.facebook.orca", "com.instagram.android", "com.discord", "com.google.android.apps.messaging", "com.samsung.android.messaging",
        "jp.naver.line.android", "com.viber.voip", "com.Slack", "com.microsoft.teams", "com.snapchat.android", "com.twitter.android",
    )
}

/** The folder whose Copy was held: a choice between its path and its tree. */
internal object ExCopyTree { var dir by mutableStateOf<File?>(null) }

/** Every file and folder under [root] as its full path, one per line (folders end with /); stops after [max] lines. */
internal fun exTreePaths(root: File, max: Int = 20000): String {
    val sb = StringBuilder(); var n = 0
    root.walkTopDown().forEach { f -> if (n++ >= max) return sb.append("…").toString(); sb.append(f.absolutePath).append(if (f.isDirectory) "/" else "").append('\n') }
    return sb.toString()
}

/**
 * The names under [root] drawn as a tree (as the `tree` command prints it): folders first, then files, each sorted by name.
 * Stops after [max] lines so a huge folder does not fill the clipboard.
 */
internal fun exTree(root: File, max: Int = 20000): String {
    val sb = StringBuilder(root.name).append('\n')
    var lines = 1
    fun walk(d: File, pre: String) {
        val kids = (d.listFiles() ?: return).sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase() }))
        kids.forEachIndexed { i, c ->
            if (lines >= max) return
            val last = i == kids.lastIndex
            sb.append(pre).append(if (last) "└── " else "├── ").append(c.name).append(if (c.isDirectory) "/" else "").append('\n'); lines++
            if (c.isDirectory && !java.nio.file.Files.isSymbolicLink(c.toPath())) walk(c, pre + if (last) "    " else "│   ")
        }
    }
    walk(root, "")
    if (lines >= max) sb.append("…\n")
    return sb.toString().trimEnd()
}

/** Whether the file menu's editor is open (from "Edit menu" at the end of the menu). */
internal object ExMenuEdit { var open by mutableStateOf(false) }

/** A person to send to directly: a chat of a messaging app (its sharing shortcut, or a WhatsApp contact). */
private class SharePerson(val name: String, val pkg: String, val icon: androidx.compose.ui.graphics.ImageBitmap?, val appIcon: androidx.compose.ui.graphics.ImageBitmap?, val shortcutId: String? = null, val jid: String? = null)

/**
 * The people of the messaging apps: the chats they offer for sharing (read as the launcher, when Pulse is the home app), and WhatsApp's contacts from
 * the phone's contacts (needs the contacts permission). The apps are taken in [ShareMenuPref.MESSAGING] order, a few chats each.
 */
private fun exSharePeople(ctx: Context, installed: Set<String>): List<SharePerson> {
    val out = ArrayList<SharePerson>()
    val pm = ctx.packageManager
    fun appIcon(p: String) = runCatching { pm.getApplicationIcon(p).toBitmap(48, 48).asImageBitmap() }.getOrNull()
    val la = ctx.getSystemService(Context.LAUNCHER_APPS_SERVICE) as android.content.pm.LauncherApps
    val host = android.os.Build.VERSION.SDK_INT >= 30 && runCatching { la.hasShortcutHostPermission() }.getOrDefault(false)
    if (host && android.os.Build.VERSION.SDK_INT >= 30) for (p in ShareMenuPref.MESSAGING.filter { it in installed }) runCatching {
        val q = android.content.pm.LauncherApps.ShortcutQuery().setPackage(p)
            .setQueryFlags(android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_CACHED or android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
        val list = la.getShortcuts(q, android.os.Process.myUserHandle()).orEmpty()
            // the chats: shortcuts that are conversations or share targets, the app's own ranking
            .filter { s -> s.isEnabled && (runCatching { s.javaClass.getMethod("isLongLived").invoke(s) == true }.getOrDefault(false) || s.categories?.any { it.contains("share", true) || it.contains("conversation", true) } == true) }
            .sortedBy { it.rank }.take(4)
        val ai = appIcon(p)
        list.forEach { s ->
            val ic = runCatching { la.getShortcutIconDrawable(s, 0)?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull()
            out += SharePerson((s.shortLabel ?: s.longLabel ?: "").toString(), p, ic, ai, shortcutId = s.id)
        }
    }
    // WhatsApp's people from the phone's contacts (a chat opens straight away with the "jid" the contact carries)
    if ("com.whatsapp" in installed && out.none { it.pkg == "com.whatsapp" } &&
        ctx.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) == android.content.pm.PackageManager.PERMISSION_GRANTED) runCatching {
        val ai = appIcon("com.whatsapp")
        ctx.contentResolver.query(android.provider.ContactsContract.Data.CONTENT_URI,
            arrayOf(android.provider.ContactsContract.Data.DISPLAY_NAME, android.provider.ContactsContract.Data.DATA1, android.provider.ContactsContract.Data.TIMES_CONTACTED),
            android.provider.ContactsContract.Data.MIMETYPE + "=?", arrayOf("vnd.android.cursor.item/vnd.com.whatsapp.profile"),
            android.provider.ContactsContract.Data.STARRED + " DESC, " + android.provider.ContactsContract.Data.LAST_TIME_CONTACTED + " DESC")?.use { c ->
            val seen = HashSet<String>()
            while (c.moveToNext() && seen.size < 8) {
                val jid = c.getString(1) ?: continue
                if (!jid.contains("@") || !seen.add(jid)) continue
                out += SharePerson(c.getString(0) ?: jid.substringBefore('@'), "com.whatsapp", null, ai, jid = jid)
            }
        }
    }
    return out.take(16)
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ExShareSheet(picks: List<File>, onDismiss: () -> Unit, note: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val files = picks.filter { it.isFile }
    val folders = picks.any { it.isDirectory }
    fun done(msg: String) { note(msg); onDismiss() }
    fun sendIntent(list: List<File>): Intent {
        val uris = ArrayList<android.net.Uri>(list.map { FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", it) })
        val mimes = list.map { fileMime(it) }.distinct()
        val mime = if (mimes.size == 1) mimes[0] else if (mimes.all { it.substringBefore('/') == mimes[0].substringBefore('/') }) mimes[0].substringBefore('/') + "/*" else "*/*"
        val i = if (uris.size == 1) Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uris[0])
            else Intent(Intent.ACTION_SEND_MULTIPLE).setType(mime).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        i.clipData = ClipData.newRawUri("", uris[0]).also { cd -> uris.drop(1).forEach { cd.addItem(ClipData.Item(it)) } }
        return i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    // the person chose the phone's own Share menu in the settings: it opens instead of Pulse's sheet
    if (ShareMenuPref.system(ctx) && files.isNotEmpty() && !folders) {
        LaunchedEffect(Unit) { runCatching { ctx.startActivity(Intent.createChooser(sendIntent(files), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }; onDismiss() }
        return
    }
    // the apps that take this share, read off the main thread
    var targets by remember { mutableStateOf<List<ShareTarget>>(emptyList()) }
    LaunchedEffect(files) {
        if (files.isEmpty()) return@LaunchedEffect
        targets = withContext(Dispatchers.IO) {
            val pm = ctx.packageManager
            // Share, Pulse's own nearby-device sender (LocalSend and Relay in one list, Quick Share beside them), is the first tile
            val nearby = listOf(
                ShareTarget(tr("Share", "Paylaş"), null, android.content.ComponentName(ctx, "com.umutk.pulse.extras.share.ShareTargetActivity"), "send"),
            )
            val recent = ShareMenuPref.recent(ctx)
            val apps = runCatching {
                pm.queryIntentActivities(sendIntent(files), 0).filter { !it.activityInfo.name.endsWith("ShareTargetActivity") }.distinctBy { it.activityInfo.packageName }
                    .map { ri ->
                        ShareTarget(ri.loadLabel(pm).toString(), runCatching { ri.loadIcon(pm).toBitmap(96, 96).asImageBitmap() }.getOrNull(),
                            android.content.ComponentName(ri.activityInfo.packageName, ri.activityInfo.name))
                    }
            }.getOrDefault(emptyList())
            // the order: the apps shared to lately (the last one first), then the messaging apps (Beeper first), then Pulse's Share and the
            // nearby-device senders (the LocalSend app, Quick Share), then the rest
            fun rank(t: ShareTarget): Int {
                val pk = t.comp.packageName; val n = t.comp.className
                val r = recent.indexOf(pk + "/" + n)
                if (r >= 0) return r
                val m = ShareMenuPref.MESSAGING.indexOf(pk)
                if (m >= 0) return 100 + m
                return when { n.endsWith("ShareTargetActivity") -> 200; pk == "org.localsend.localsend_app" -> 201; n.contains("nearby.sharing") -> 202; pk == "com.samsung.android.app.sharelive" -> 203; else -> 300 }
            }
            (nearby + apps).sortedBy { rank(it) }.take(16)
        }
    }
    // the people of the messaging apps (Settings > Quick share to people, off by default)
    var people by remember { mutableStateOf<List<SharePerson>>(emptyList()) }
    LaunchedEffect(files) {
        if (files.isEmpty() || !ShareMenuPref.people(ctx)) return@LaunchedEffect
        people = withContext(Dispatchers.IO) {
            val installed = ShareMenuPref.MESSAGING.filter { runCatching { ctx.packageManager.getPackageInfo(it, 0); true }.getOrDefault(false) }.toSet()
            runCatching { exSharePeople(ctx, installed) }.getOrDefault(emptyList())
        }
    }
    fun sendTo(p: SharePerson) {
        val i = sendIntent(files).setPackage(p.pkg)
        if (p.jid != null) i.putExtra("jid", p.jid)
        if (p.shortcutId != null) {
            i.putExtra(Intent.EXTRA_SHORTCUT_ID, p.shortcutId)
            // the app's own share screen takes the chat's id (as the phone's Share menu sends it)
            ctx.packageManager.queryIntentActivities(i, 0).firstOrNull()?.activityInfo?.let { a -> i.setClassName(a.packageName, a.name) }
        }
        val ok = runCatching { ctx.startActivity(i) }.isSuccess
        i.component?.let { ShareMenuPref.used(ctx, it) }
        done(if (ok) "" else tr("Could not share", "Paylaşılamadı"))
    }
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss, containerColor = T.panel) {
        Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Text(if (picks.size == 1) picks[0].name else tr("${picks.size} items", "${picks.size} öğe"), Modifier.padding(horizontal = 20.dp, vertical = 4.dp), color = T.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (people.isNotEmpty()) androidx.compose.foundation.lazy.LazyRow(Modifier.fillMaxWidth().padding(top = 8.dp), contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(people.size) { n ->
                    val p = people[n]
                    Column(Modifier.width(72.dp).clip(RoundedCornerShape(12.dp)).clickable { sendTo(p) }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(48.dp)) {
                            val face = p.icon
                            if (face != null) Image(face, null, Modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape))
                            else Box(Modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape).background(T.accent.copy(alpha = .25f)), contentAlignment = Alignment.Center) {
                                Text(p.name.take(1).uppercase(), color = T.text, fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                            }
                            p.appIcon?.let { Image(it, null, Modifier.size(18.dp).align(Alignment.BottomEnd).clip(androidx.compose.foundation.shape.CircleShape)) }
                        }
                        Text(p.name, color = T.text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
            if (targets.isNotEmpty()) androidx.compose.foundation.lazy.LazyRow(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(targets.size) { n ->
                    val t = targets[n]
                    Column(Modifier.width(72.dp).clip(RoundedCornerShape(12.dp)).clickable {
                        val ok = runCatching { ctx.startActivity(sendIntent(files).setComponent(t.comp)) }.isSuccess
                        if (ok) ShareMenuPref.used(ctx, t.comp)
                        done(if (ok) (if (folders) tr("Folders were left out", "Klasörler paylaşıma alınmadı") else "") else tr("Could not share", "Paylaşılamadı"))
                    }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        val ic = t.icon
                        if (ic != null) Image(ic, null, Modifier.size(44.dp)) else FilesIc(t.key, T.text, 36.dp)
                        Text(t.label, color = T.text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
            val rows = buildList<Triple<String, String, () -> Unit>> {
                if (files.isNotEmpty()) add(Triple("share", tr("Share the files", "Dosyaları paylaş")) {
                    val ok = if (files.size == 1) exHandOver(ctx, files[0], true) else exShareMany(ctx, files)
                    done(if (ok) (if (folders) tr("Folders were left out", "Klasörler paylaşıma alınmadı") else "") else tr("Could not share", "Paylaşılamadı"))
                })
                add(Triple("archive", tr("Share as one zip (folders too)", "Tek zip olarak paylaş (klasörler dahil)")) {
                    note(tr("Zipping…", "Zipleniyor…"))
                    scope.launch {
                        val z = withContext(Dispatchers.IO) { runCatching { exZipForShare(ctx, picks) }.getOrNull() }
                        if (z == null) done(tr("Could not zip", "Zip yapılamadı")) else { onDismiss(); if (!exHandOver(ctx, z, true)) note(tr("Could not share", "Paylaşılamadı")) else note("") }
                    }
                })
                if (files.isNotEmpty() && runCatching { ctx.packageManager.getPackageInfo("com.android.bluetooth", 0); true }.getOrDefault(false))
                    add(Triple("send", tr("Bluetooth", "Bluetooth")) {
                        val ok = runCatching { ctx.startActivity(sendIntent(files).setPackage("com.android.bluetooth")) }.isSuccess
                        done(if (ok) "" else tr("Bluetooth could not take it", "Bluetooth alamadı"))
                    })
                add(Triple("copy", tr("Copy the paths", "Yolları kopyala")) {
                    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("paths", picks.joinToString("\n") { it.path }))
                    done(tr("Paths copied", "Yollar kopyalandı"))
                })
                add(Triple("rename", tr("Copy the names", "Adları kopyala")) {
                    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("names", picks.joinToString("\n") { it.name }))
                    done(tr("Names copied", "Adlar kopyalandı"))
                })
                add(Triple("document", tr("Share the names as text", "Adları metin olarak paylaş")) {
                    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, picks.joinToString("\n") { it.name }), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    done("")
                })
            }
            rows.forEach { (ic, label, act) ->
                Row(Modifier.fillMaxWidth().clickable { act() }.padding(horizontal = 20.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilesIc(ic, T.text, 22.dp)
                    Spacer(Modifier.width(16.dp))
                    Text(label, color = T.text, fontSize = 16.sp)
                }
            }
        }
    }
}

/** Rows drawn at once; a longer folder is split in pages. */
private const val EX_PAGE = 300

/** The rows now on screen, by path (a finger dragged over them picks them). */
private class ExHits { val map = HashMap<String, androidx.compose.ui.layout.LayoutCoordinates>() }

@Composable
private fun ExHit(path: String, hits: ExHits, content: @Composable () -> Unit) {
    androidx.compose.runtime.DisposableEffect(path) { onDispose { hits.map.remove(path) } }
    Box(Modifier.onGloballyPositioned { hits.map[path] = it }) { content() }
}

/**
 * Composes only the rows near the screen of a long list that lives inside a scrolled column: the rows before and after are one empty space each, of the height they
 * would take. A folder of thousands of pictures then costs as much as one screen. A row is as tall as the first one measured (rows of a list are even);
 * [sig] says when that has to be measured again (icon size, columns). [hide]: the rows are not drawn while the list is being put back at its old place (the path bar above them stays).
 */
@Composable
private fun ExWindowed(count: Int, scroll: androidx.compose.foundation.ScrollState, gap: androidx.compose.ui.unit.Dp, sig: String, hide: () -> Boolean = { false }, row: @Composable (Int) -> Unit) {
    if (count == 0) return
    val density = androidx.compose.ui.platform.LocalDensity.current
    val gapPx = with(density) { gap.roundToPx() }
    var top by remember { mutableIntStateOf(0) }
    var rowH by remember(sig, density.fontScale) { mutableIntStateOf(with(density) { 58.dp.roundToPx() }) }
    var measured by remember(sig, density.fontScale) { mutableStateOf(false) }
    val viewport = with(density) { androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp.roundToPx() }
    val pitch = (rowH + gapPx).coerceAtLeast(1)
    val first by remember(pitch, count) { androidx.compose.runtime.derivedStateOf { (((scroll.value - top) / pitch - 8).coerceAtLeast(0) / 4) * 4 } }
    val f0 = first.coerceIn(0, count - 1)
    val last = (f0 + viewport / pitch + 20).coerceAtMost(count - 1)
    Column(Modifier.fillMaxWidth().graphicsLayer { alpha = if (hide()) 0f else 1f }.onGloballyPositioned { c -> top = (c.positionInRoot().y + scroll.value - ExScroll.viewTop).toInt() }) {
        Spacer(Modifier.height(with(density) { (f0 * pitch).toDp() }))
        for (i in f0..last) {
            Column(Modifier.fillMaxWidth().onSizeChanged { sz -> if (!measured && i == f0 && sz.height > 0) { rowH = sz.height; measured = true } }) { row(i) }
            if (gapPx > 0 && i < last) Spacer(Modifier.height(gap))
        }
        Spacer(Modifier.height(with(density) { ((count - 1 - last) * pitch).toDp() }))
    }
}


/** A long press on a folder: its names are indexed in the background (see [FileIndex.indexFolder]); a short note says when it is done. */
private fun exIndexFolder(ctx: android.content.Context, dir: File) {
    val main = android.os.Handler(android.os.Looper.getMainLooper())
    FileIndex.indexFolder(dir) { n -> main.post { android.widget.Toast.makeText(ctx, tr("${dir.name}: $n items indexed", "${dir.name}: $n öğe dizinlendi"), android.widget.Toast.LENGTH_SHORT).show() } }
}

/** Set while a thumbnail is held for its preview: the list's hold-and-slide picker leaves the row alone. */
private object ExPeekHold {
    @Volatile var on = false
    /** The one file whose preview is open. */
    var path by mutableStateOf<String?>(null)
    /** Shorter than the system's long press, so the preview wins over the picker. */
    const val DELAY = 300L
}

/** The big preview of a held thumbnail: it grows out of the row (a picture or a PDF's first page in a larger size; a folder: its place and the first things in it). */
@Composable
internal fun ExPeek(f: File, top: File) {
    // the colours of the Files look (T: panel, text, sub)
    val grow = remember { androidx.compose.animation.core.Animatable(0.4f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.72f, stiffness = 520f)) }
    // other files: the small preview Files already makes (a composable, so it is read here, not inside the loader)
    val small = exPreview(f); val row = exThumb(f)
    // a document's page is dark in a dark look, like the small picture of the row
    val dark = com.umutk.pulse.LocalWindowLook.current.dark && f.extension.lowercase() in EX_PAPER_EXT
    val ctxP = LocalContext.current
    val big0 by produceState<ImageBitmap?>(null, f.path) {
        value = if (f.isDirectory) null else withContext(Dispatchers.IO) {
            runCatching {
                when {
                    dark -> darkPage(f, if (f.extension.equals("pdf", true)) null else FilePreviews.load(ctxP, f), 1000)?.asImageBitmap()
                    f.extension.equals("pdf", true) -> pdfFirstPage(f, 900)?.asImageBitmap()
                    else -> {
                        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }; android.graphics.BitmapFactory.decodeFile(f.path, o)
                        var ss = 1; while (maxOf(o.outWidth, o.outHeight) / ss > 1400) ss *= 2
                        android.graphics.BitmapFactory.decodeFile(f.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = ss })?.asImageBitmap()
                    }
                }
            }.getOrNull()
        }
    }
    val big = big0 ?: (if (dark) row else null) ?: small
    val kids = remember(f.path) { if (f.isDirectory) (f.listFiles()?.sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase() })) ?: emptyList()) else emptyList() }
    // placed in the middle of the window, whatever row it grows out of (it was centred on the small picture at the left edge, half off the screen), and never larger than the screen
    val maxH = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * .8f).dp
    val centre = remember {
        object : androidx.compose.ui.window.PopupPositionProvider {
            override fun calculatePosition(anchorBounds: androidx.compose.ui.unit.IntRect, windowSize: androidx.compose.ui.unit.IntSize, layoutDirection: androidx.compose.ui.unit.LayoutDirection, popupContentSize: androidx.compose.ui.unit.IntSize) =
                androidx.compose.ui.unit.IntOffset(((windowSize.width - popupContentSize.width) / 2).coerceAtLeast(0), ((windowSize.height - popupContentSize.height) / 2).coerceAtLeast(0))
        }
    }
    androidx.compose.ui.window.Popup(popupPositionProvider = centre, properties = androidx.compose.ui.window.PopupProperties(focusable = false, clippingEnabled = true)) {
        // sideways the preview is no wider than it is tall room allows (it ran the whole width of the screen and the picture was cut)
        val cfgP = androidx.compose.ui.platform.LocalConfiguration.current
        val maxW = if (cfgP.screenWidthDp > cfgP.screenHeightDp) (cfgP.screenHeightDp * 1.1f).dp else 2000.dp
        Box(Modifier.fillMaxWidth(.92f).widthIn(max = maxW).heightIn(max = maxH).graphicsLayer { scaleX = grow.value; scaleY = grow.value; alpha = ((grow.value - .4f) / .6f).coerceIn(0f, 1f) }
            .clip(RoundedCornerShape(18.dp)).background(T.panel).padding(10.dp)) {
            if (f.isDirectory) Column {
                Text((f.path.removePrefix(top.path).ifEmpty { "/" }), color = Look.accent, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${kids.size} " + tr("items", "öğe"), color = T.sub, fontSize = 11.sp, modifier = Modifier.padding(bottom = 6.dp))
                kids.take(14).forEach { k ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                        ExIcon(if (k.isDirectory) "folder" else "filetypes", Look.accent, 16.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(k.name, color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (kids.size > 14) Text("+${kids.size - 14}", color = T.sub, fontSize = 12.sp)
            } else {
                val b = big
                if (b != null) Image(b, f.name, Modifier.fillMaxWidth().heightIn(max = minOf(520.dp, maxH - 40.dp)).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit)
                else Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { ExIcon("filetypes", Look.accent, 48.dp) }
                Text(f.name, color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.BottomStart).background(T.panel.copy(alpha = .8f)).padding(4.dp))
            }
        }
    }
}


/** The column view fits: a tablet, or any phone turned sideways (it is the default there). */
@Composable
internal fun exColumnsFit(): Boolean {
    val c = androidx.compose.ui.platform.LocalConfiguration.current
    // a phone held sideways too (any phone is wide enough on its side); upright only a big screen
    // a phone on its side keeps the list (columns there were cramped and left no room for previews) unless columns are asked for everywhere
    // a phone on its side gets the columns too (with the preview at the right); the places list folds away there to leave the room
    return FilesPrefs.columnsAll || c.screenWidthDp >= 840 || c.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
}

/** A picture opened from Files: Pulse's viewer lies over the page (the pictures of its folder can be swiped); Back or the close button returns to the same place. */
@Composable
private fun ExImgOverlay(f: File, order: List<File> = emptyList(), onClose: () -> Unit) {
    val items = remember(f.path) {
        androidx.compose.runtime.mutableStateListOf<com.umutk.pulse.ImgSrc>().also { l ->
            // the pictures of this folder in the order Files shows them (its sort), so a swipe goes to the one beside it in the list
            val img = com.umutk.pulse.IMG_EXTS + setOf("heic", "heif", "avif")
            val listed = order.filter { it.isFile && it.extension.lowercase() in img && it.parentFile?.path == f.parentFile?.path }
            val sib = listed.ifEmpty { f.parentFile?.let { com.umutk.pulse.imgSiblingsOf(it) }.orEmpty() }
            val list = if (sib.any { it.absolutePath == f.absolutePath }) sib else listOf(f)
            list.forEach { l.add(com.umutk.pulse.ImgSrc(android.net.Uri.fromFile(it), it, it.name)) }
        }
    }
    val start = items.indexOfFirst { it.file?.absolutePath == f.absolutePath }.coerceAtLeast(0)
    androidx.activity.compose.BackHandler { onClose() }
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) { detectTapGestures { } }) { com.umutk.pulse.ImgViewerScreen(items, start, onClose) }
}

/** "apk" or "xapk" when [f] is a whole app package whatever its name ends in (a complete zip with AndroidManifest.xml, or with manifest.json and APKs), else null. */
internal fun exAppInside(f: File): String? = runCatching {
    java.util.zip.ZipFile(f).use { z ->
        val names = z.entries().asSequence().map { it.name }.toList()
        when {
            "AndroidManifest.xml" in names -> "apk"
            names.any { it.endsWith(".apk", true) } && ("manifest.json" in names || "info.json" in names) -> "xapk"
            names.count { it.endsWith(".apk", true) } >= 1 -> "apks"
            else -> null
        }
    }
}.getOrNull()


/** The path bar's card: in Windows 11 a soft blue (the accent) as File Explorer's address bar, not a grey box; elsewhere the look's card. */
@Composable
private fun ExPathCard(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    if (T.id == "win11") Column(modifier.clip(RoundedCornerShape(8.dp)).background(Look.accent.copy(alpha = .16f)).border(1.dp, Look.accent.copy(alpha = .28f), RoundedCornerShape(8.dp)), content = content)
    else PCard(modifier, content)
}
