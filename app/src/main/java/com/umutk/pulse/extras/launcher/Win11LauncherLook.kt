package com.umutk.pulse.extras.launcher

import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.FluentPaths
import com.umutk.pulse.Look
import com.umutk.pulse.T
import com.umutk.pulse.backdrop
import com.umutk.pulse.layer
import com.umutk.pulse.tr

/** Windows 11 look: centred translucent taskbar with Fluent glyphs, a rounded Start flyout with pinned, recommended and all-apps pages on a blue wallpaper. Translucency is allowed for this look only. */
class Win11LauncherLook : LauncherLook {
    override val id = "win11"
    override val nameEn = "Windows 11"
    override val nameTr = "Windows 11"
    override val taskbarHeight: Dp = 48.dp
    override val taskbarTop: Boolean = false
    override val ownSearch: Boolean = true

    // Follows the Pulse theme (T.bg is light or dark); the wallpaper is fixed.
    private fun dark(): Boolean = true
    private fun taskbarFill(): Color = if (dark()) Color(0xFF0E0E0E) else Color(0xFFF3F3F3)
    private fun flyoutFill(): Color = if (dark()) Color(0xFF151515) else Color(0xFFF3F3F3)
    private fun fg(): Color = if (dark()) Color.White else Color(0xFF1B1B1B)
    // the desktop icon backing: 86 percent more see-through than before, with a blue tint
    private fun tile(): Color = if (dark()) Color(0x2440648F) else Color(0x2440648F)
    private fun field(): Color = if (dark()) Color(0x26FFFFFF) else Color(0x14000000)

    // the window material from Settings > Appearance (Mica, Mica Alt, Acrylic, Glass); "none" keeps the flat fills above
    @Composable
    private fun glass(modifier: Modifier, flat: Color, shape: androidx.compose.ui.graphics.Shape? = null): Modifier =
        // the launcher's taskbar and menus are plain near-black, not a see-through grey
        modifier.background(flat.copy(alpha = 1f - LauncherPrefs.glass / 100f), shape ?: RectangleShape)

    @Composable
    override fun Background(modifier: Modifier, content: @Composable () -> Unit) {
        val wallpaper = Brush.verticalGradient(listOf(Color(0xFF0B3D91), Color(0xFF1E7BD0)))
        LauncherWallpaper(id, wallpaper, modifier) { content() }
    }

    @Composable
    override fun Taskbar(state: LauncherState, modifier: Modifier) {
        val fg = fg()
        val tileC = tile()
        val accent = launcherAccent()
        val open = LauncherSession.startOpen
        val edge = LocalLauncherEdge.current
        val shape = RoundedCornerShape(8.dp)
        // the edge padding keeps the clock out of the rounded screen corners
        // Windows 11: the taskbar is acrylic, the desktop's picture blurred behind a light tint, and its buttons start at the left
        AcrylicBox("win11", Color(0x8A141B2A), modifier.fillMaxWidth().height(taskbarHeight).padding(0.dp), androidx.compose.ui.graphics.RectangleShape, 30.dp) {
          Row(Modifier.fillMaxSize().padding(horizontal = edge), verticalAlignment = Alignment.CenterVertically) {
            // the buttons take all the room the tray (the connection icons and the clock) leaves, and scroll when there are more of them
            // (a fixed 190 dp kept for the tray left room for only one app on a phone)
            Row(Modifier.weight(1f).padding(start = 10.dp, end = 4.dp).horizontalScroll(androidx.compose.foundation.rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Start) {
                Box(Modifier.size(40.dp).clip(shape).pointerInput(Unit) { detectTapGestures(onTap = { LauncherSession.startOpen = true }, onLongPress = { LauncherSession.winXOpen = true }) }, contentAlignment = Alignment.Center) {
                    StartGlyph(fg)
                    if (open) Indicator(accent, Modifier.align(Alignment.BottomCenter))
                }
                Box(Modifier.size(40.dp).clip(shape).clickable { LauncherSession.w11SearchOpen = !LauncherSession.w11SearchOpen; LauncherSession.quickOpen = false; LauncherSession.clockOpen = false }, contentAlignment = Alignment.Center) {
                    Glyph("search", fg, 20.dp)
                }
                state.dock.forEach { app ->
                    Box(Modifier.size(40.dp).clip(shape).appTap(state, app) { state.open(app) }, contentAlignment = Alignment.Center) {
                        LaunchAppPicture(app, 24.dp, tileC, fg)
                    }
                }
                TaskbarWindows("11", fg, 36.dp)
            }
            // the tray: the connection, the sound and the battery in one button that opens the quick settings (tiles, volume), then the clock, as in Windows 11
            Row(Modifier.padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.clip(shape).clickable { LauncherSession.quickOpen = !LauncherSession.quickOpen; LauncherSession.clockOpen = false; LauncherSession.w11SearchOpen = false }.padding(horizontal = 6.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    // on Wi-Fi the connection shows the Wi-Fi arcs; the globe is for no connection or another kind (as Windows 11 does)
                    val trayCtx = androidx.compose.ui.platform.LocalContext.current
                    var onWifi by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                    androidx.compose.runtime.LaunchedEffect(Unit) {
                        while (true) {
                            onWifi = runCatching { val cm = trayCtx.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager; cm.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true }.getOrDefault(false)
                            kotlinx.coroutines.delay(5000)
                        }
                    }
                    if (onWifi) androidx.compose.material3.Icon(Icons.Outlined.Wifi, null, tint = fg, modifier = Modifier.size(16.dp)) else Glyph("wifi", fg, 16.dp)
                    Glyph("volume", fg, 16.dp); Glyph("battery", fg, 16.dp)
                }
                TaskbarClock(fg, Modifier)
            }
        }
          }
    }

    @Composable
    override fun StartMenu(state: LauncherState, onClose: () -> Unit, modifier: Modifier) {
        val fg = fg()
        val tileC = tile()
        val accent = launcherAccent()
        val edge = LocalLauncherEdge.current
        val shape = RoundedCornerShape(8.dp)
        var query by remember { mutableStateOf("") }
        var allPage by remember { mutableStateOf(false) }
        // a category folder opened from the Start page (Games, Media ...): its apps fill the menu until the back arrow
        var groupOpen by remember { mutableStateOf<StartGroup?>(null) }
        // two layouts: the upright phone gets a tall panel of four columns, a turned phone a wide, low one of six (as the desktop's Start menu)
        val land = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val cols = if (land) 6 else 4
        val (pinned, all) = startLists(state, query)
        // Recommended: the newest installs (the launcher keeps no usage data)
        val recent = if (query.isBlank()) state.apps.filter { it.installed > 0L }.sortedByDescending { it.installed }.take(4) else emptyList<LaunchApp>()
        val launch: (LaunchApp) -> Unit = { state.open(it); onClose() }
        Box(modifier.fillMaxSize().clickable(onClick = onClose)) {
            // the Start menu is acrylic: the desktop picture, blurred, shows through a tint
            AcrylicBox(
                "win11", if (dark()) Color(0x8C141B2A) else Color(0x9AF3F3F3),
                Modifier.align(Alignment.BottomCenter)
                    .padding(start = maxOf(8.dp, edge), end = maxOf(8.dp, edge), bottom = taskbarHeight + 8.dp)
                    // the width limit comes first: after fillMaxWidth it is ignored and the menu fills the whole turned screen
                    .widthIn(max = if (land) (if (LauncherPrefs.phonePanel) 660.dp else 560.dp) else if (LauncherPrefs.phonePanel) 820.dp else 640.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(if (land) .84f else .78f)
                    .shadow(24.dp, shape, clip = false)
                    .border(1.dp, Color(0x33FFFFFF), shape)
                    .clickable(enabled = false) {},
                shape, 30.dp,
            ) { Row(Modifier.fillMaxSize()) { Column(Modifier.weight(1f).fillMaxHeight().padding(16.dp)) {
                Box(
                    Modifier.fillMaxWidth().height(40.dp).clip(shape).background(field())
                        .drawBehind { drawRect(accent, Offset(0f, size.height - 2.dp.toPx()), Size(size.width, 2.dp.toPx())) }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glyph("search", fg.copy(alpha = .7f), 16.dp)
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.weight(1f)) {
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(color = fg, fontSize = 14.sp),
                                cursorBrush = SolidColor(fg),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { inner ->
                                    if (query.isEmpty()) Text(tr("Search", "Ara"), color = fg.copy(alpha = .6f), fontSize = 14.sp)
                                    inner()
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (query.isNotBlank() || allPage || groupOpen != null) {
                        // searching gives one flat grid; the all-apps page has its group headings
                        Column(Modifier.fillMaxSize()) {
                            if (query.isNotBlank()) ContactResults(query, fg, fg.copy(alpha = .65f))
                            if (query.isBlank()) Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(32.dp).clip(shape).clickable { if (groupOpen != null) groupOpen = null else allPage = false }, contentAlignment = Alignment.Center) { Glyph("back", fg, 16.dp) }
                                Text(groupOpen?.let { tr(it.en, it.tr) } ?: tr("All apps", "Tüm uygulamalar"), color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
                            }
                            LazyVerticalGrid(GridCells.Fixed(cols), Modifier.fillMaxWidth().weight(1f)) {
                                if (query.isBlank()) groupedApps(all).filter { groupOpen == null || it.first == groupOpen }.forEach { (g, apps) ->
                                    item(span = { GridItemSpan(cols) }) { Win11Heading(tr(g.en, g.tr), fg) }
                                    items(apps, key = { it.pkg }) { app -> StartCell(app, state.iconDp, fg, tileC, Modifier.fillMaxWidth().clip(shape).appTap(state, app) { launch(app) }) }
                                } else items(all, key = { it.pkg }) { app ->
                                    StartCell(app, state.iconDp, fg, tileC, Modifier.fillMaxWidth().clip(shape).appTap(state, app) { launch(app) })
                                }
                            }
                        }
                    } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        LiveTiles(8.dp, Modifier.padding(bottom = 8.dp), see = .55f, compact = land)
                        Win11Heading(tr("Apps", "Uygulamalar"), fg) {
                            Row(Modifier.clip(shape).clickable { allPage = true }.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(tr("All apps", "Tüm uygulamalar"), color = fg, fontSize = 12.sp)
                                Spacer(Modifier.width(4.dp))
                                Glyph("chevron", fg, 12.dp, Modifier.rotate(-90f))
                            }
                        }
                        pinned.chunked(cols).forEach { row ->
                            Row(Modifier.fillMaxWidth()) {
                                row.forEach { app -> StartCell(app, state.iconDp, fg, tileC, Modifier.weight(1f).clip(shape).appTap(state, app) { launch(app) }) }
                                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                        // the apps sorted into folders by their category (Games, Media, Communication ...): a tap opens the folder
                        val folders = groupedApps(all).filter { it.first != StartGroup.OTHER || it.second.size > 1 }
                        if (folders.isNotEmpty()) {
                            Win11Heading(tr("Folders", "Klasörler"), fg)
                            folders.chunked(cols).forEach { row ->
                                Row(Modifier.fillMaxWidth()) {
                                    row.forEach { (g, apps) -> GroupFolder(g, apps, state.iconDp, fg, tileC, Modifier.weight(1f).clip(shape).clickable { groupOpen = g }) }
                                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                        if (recent.isEmpty()) {
                            Win11Heading(tr("Recommended", "Önerilen"), fg)
                            Text(tr("The more you use your device, we will show you new apps here.", "Cihazını kullandıkça yeni uygulamaları burada göstereceğiz."), color = fg.copy(alpha = .6f), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                        }
                        if (recent.isNotEmpty()) {
                            Win11Heading(tr("Recommended", "Önerilen"), fg)
                            recent.forEach { app ->
                                Row(Modifier.fillMaxWidth().clip(shape).appTap(state, app) { launch(app) }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    LaunchAppPicture(app, 32.dp, tileC, fg)
                                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                        Text(app.label, color = fg, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(tr("Recently installed", "Yakın zamanda yüklendi"), color = fg.copy(alpha = .6f), fontSize = 12.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
                // the foot of the menu stays in view: the way out of the desktop into the rest of Pulse
                val logCtx = androidx.compose.ui.platform.LocalContext.current
                // the user at the left (this PC), the power button at the right, as in Windows 11
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).clip(shape).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(28.dp).clip(androidx.compose.foundation.shape.CircleShape).background(fg.copy(alpha = .18f)), contentAlignment = Alignment.Center) { Glyph("person", fg, 16.dp) }
                        var renameDev by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                        Text(deviceName(), color = fg, fontSize = 13.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false).clickable { renameDev = true }.padding(start = 8.dp))
                        if (renameDev) RenameDeviceDialog { renameDev = false }
                    }
                    // the quick folders beside the power button: Settings, File Explorer, Documents, Downloads
                    val ctxF = androidx.compose.ui.platform.LocalContext.current
                    listOf("settings" to "pulse:winsettings", "folder" to "pulse:files", "run" to "run:", "details" to "view:Documents", "download" to "view:Download").forEach { (ic, id) ->
                        Box(Modifier.size(36.dp).clip(shape).clickable {
                            onClose()
                            if (id == "run:") { LauncherSession.runOpen = true; return@clickable }
                            if (id.startsWith("view:")) {
                                val dir = android.os.Environment.getExternalStoragePublicDirectory(if (id.endsWith("Documents")) android.os.Environment.DIRECTORY_DOCUMENTS else android.os.Environment.DIRECTORY_DOWNLOADS).path
                                if (LauncherPrefs.windowedApps) DesktopWindows.open("view:$dir", id.removePrefix("view:")) else openDesktopItem(ctxF, "pulse:files", "win11")
                            } else openDesktopItem(ctxF, id, "win11")
                        }, contentAlignment = Alignment.Center) { Glyph(ic, fg, 18.dp) }
                    }
                    PowerClick(onClose, Modifier.size(36.dp).clip(shape)) { com.umutk.pulse.PIcon("power", fg, 18.dp) }
                }
            }
            // the phone companion docked on the right of the menu (a wide or turned screen): the phone's state, messages, calls and files, as in Windows 11's Start with Phone Link
            if (land || LauncherPrefs.phonePanel) PhoneCompanionPanel(fg, onClose)
            }
            }
        }
    }

    // the desktop sits on the blue wallpaper, so its labels stay white with a soft shadow
    @Composable
    override fun IconCell(app: LaunchApp, iconDp: Int, modifier: Modifier) {
        // the icons sit two fifths of their own width further to the left, closer to the screen edge
        Column(modifier.offset(x = -(iconDp * .4f).dp).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            LaunchAppPicture(app, iconDp.dp, tile(), Color.White)
            Text(
                app.label, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                style = TextStyle(shadow = Shadow(Color(0x99000000), Offset(0f, 1f), 4f)), modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** A category folder of the Start menu: a rounded square with the first four apps of the group as small icons, the group's name under it. */
@Composable
private fun GroupFolder(g: StartGroup, apps: List<LaunchApp>, iconDp: Int, fg: Color, tile: Color, modifier: Modifier) {
    Column(modifier.padding(horizontal = 4.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(iconDp.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).background(fg.copy(alpha = .14f)).padding(4.dp)) {
            val mini = (iconDp - 8) / 2
            Column(verticalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxSize()) {
                apps.take(4).chunked(2).forEach { r -> Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) { r.forEach { LaunchAppPicture(it, (mini - 2).dp, tile, fg) } } }
            }
        }
        val gname = tr(g.en, g.tr)
        // long names (Communication, Productivity) get a smaller size so the whole word shows
        Text(gname, color = fg, fontSize = (if (gname.length <= 8) 12f else (100f / gname.length).coerceIn(8.5f, 12f)).sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
    }
}

/** A start-menu tile: icon over a one-line label. */
@Composable
private fun StartCell(app: LaunchApp, iconDp: Int, fg: Color, tile: Color, modifier: Modifier) {
    Column(modifier.padding(horizontal = 4.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        LaunchAppPicture(app, iconDp.dp, tile, fg)
        Text(app.label, color = fg, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
    }
}

/** Section title of the start menu, with an optional control on the right (default none). */
@Composable
private fun Win11Heading(text: String?, color: Color, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
        if (text != null) Text(text, color = color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        trailing()
    }
}

/** Small accent bar under a taskbar button that is open. */
@Composable
private fun Indicator(color: Color, modifier: Modifier) {
    Box(modifier.padding(bottom = 2.dp).size(16.dp, 3.dp).clip(RoundedCornerShape(2.dp)).background(color))
}

/** Start button: four plain squares in a 2x2 Path (no Microsoft mark). */
@Composable
private fun StartGlyph(@Suppress("UNUSED_PARAMETER") color: Color) {
    // the Windows 11 mark in its own blue; the four panes in the launcher's accent colour when that is chosen (Look > Start button in the accent colour)
    if (!LauncherPrefs.startLogoAccent) { androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.umutk.pulse.R.drawable.win11_start_logo), null, Modifier.size(22.dp)); return }
    Canvas(Modifier.size(22.dp)) {
        val gap = size.minDimension * .09f
        val q = (size.minDimension - gap) / 2f
        val acc = launcherAccent()
        val brush = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(acc, Color.White, .45f), acc, androidx.compose.ui.graphics.lerp(acc, Color.Black, .3f)), startY = 0f, endY = size.height)
        for (x in listOf(0f, q + gap)) for (y in listOf(0f, q + gap)) drawRoundRect(brush, androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Size(q, q), androidx.compose.ui.geometry.CornerRadius(q * .12f))
    }
}

/** A Fluent UI System outline from FluentPaths, drawn in [tint] (24 px grid scaled to [size]). */
@Composable
internal fun Glyph(key: String, tint: Color, size: Dp, modifier: Modifier = Modifier) {
    val paths = remember(key) { (FluentPaths.map[key] ?: FluentPaths.map["info"].orEmpty()).map { PathParser().parsePathString(it).toPath() } }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) { paths.forEach { drawPath(it, tint) } }
    }
}
