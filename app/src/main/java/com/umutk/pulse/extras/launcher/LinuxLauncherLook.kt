package com.umutk.pulse.extras.launcher

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The four Linux desktops of the launcher. */
val LINUX_LOOKS = setOf("kali", "debian", "ubuntu", "linuxmint")

/** How each Linux desktop is drawn: where its panel sits, its colours, and which menu it opens. */
internal enum class Distro(val id: String, val en: String, val bg: Color, val panel: Color, val accent: Color, val text: Color, val sub: Color, val top: Boolean, val gnome: Boolean, val fallback: Brush) {
    // Kali (Xfce): the panel at the top, near black and navy, Kali's electric blue; the Whisker menu with a shell prompt for its search
    KALI("kali", "Kali Linux", Color(0xFF0E1117), Color(0xF20B0D12), Color(0xFF367BF0), Color(0xFFE6E8EE), Color(0xFF8A93A6), true, false,
        Brush.radialGradient(listOf(Color(0xFF1B2433), Color(0xFF0B0D12)))),
    // Debian (GNOME): the black top bar with Activities, the clock in the middle, the overview with its dash; charcoal with Debian's red
    DEBIAN("debian", "Debian", Color(0xFF1E1E1E), Color(0xFF000000), Color(0xFFD70A53), Color(0xFFF2F2F2), Color(0xFF9A9A9A), true, true,
        Brush.radialGradient(listOf(Color(0xFF5A1028), Color(0xFF2A2A2A), Color(0xFF161616)))),
    // Ubuntu (GNOME with the Ubuntu dock): the top bar, the dock down the left edge with Show Apps at its foot; aubergine and orange, Yaru-like
    UBUNTU("ubuntu", "Ubuntu", Color(0xFF2C001E), Color(0xFF000000), Color(0xFFE95420), Color(0xFFF7F7F7), Color(0xFFB7A6B2), true, true,
        Brush.linearGradient(listOf(Color(0xFF2C001E), Color(0xFF77216F), Color(0xFFE95420)))),
    // Linux Mint (Cinnamon): the panel at the foot with the menu, the pinned apps, the tray and the clock; graphite and mint green, Mint-Y-like
    MINT("linuxmint", "Linux Mint", Color(0xFF2B2B2B), Color(0xF2303030), Color(0xFF35A854), Color(0xFFEDEDED), Color(0xFFA8A8A8), false, false,
        Brush.verticalGradient(listOf(Color(0xFF3B4A3F), Color(0xFF1F2621)))),
}

internal fun distro(id: String) = Distro.values().first { it.id == id }

/**
 * The real wallpapers of the distributions (see extras/linux/CREDITS.md): not inside the APK, they are fetched once from Pulse's repository
 * the first time the look shows, a tall one for the upright phone and a wide one for the turned phone. A look without a bundled picture
 * (its licence could not be checked) draws its own gradient in the distribution's colours.
 */
object LinuxWalls {
    private const val BASE = "https://raw.githubusercontent.com/xUmutKx/Pulse/main/extras/linux/"
    /** The looks that have pictures in extras/linux. */
    private val HAS = setOf("kali", "linuxmint", "debian", "ubuntu")
    var rev by mutableIntStateOf(0)
    private fun name(id: String) = if (id == "linuxmint") "mint" else id
    fun file(c: Context, id: String, land: Boolean) = java.io.File(c.filesDir, "linuxwalls2/" + name(id) + (if (land) "_land" else "") + ".webp")
    fun has(id: String) = id in HAS

    /** Fetches the look's two pictures when they are not there yet (quietly; the gradient shows meanwhile). */
    suspend fun ensure(c: Context, id: String) {
        if (id !in HAS) return
        withContext(Dispatchers.IO) {
            var got = false
            for (land in listOf(false, true)) {
                val f = file(c, id, land)
                if (f.isFile && f.length() > 0) continue
                runCatching {
                    f.parentFile?.mkdirs()
                    val tmp = java.io.File(f.path + ".part")
                    val conn = java.net.URL(BASE + f.name).openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 15000; conn.readTimeout = 30000
                    conn.inputStream.use { inp -> tmp.outputStream().use { inp.copyTo(it) } }
                    if (conn.responseCode == 200 && tmp.length() > 1000) { tmp.renameTo(f); got = true } else tmp.delete()
                }
            }
            if (got) withContext(Dispatchers.Main) { rev++ }
        }
    }

    fun bitmap(c: Context, id: String, land: Boolean, maxSide: Int): ImageBitmap? = runCatching {
        val f = file(c, id, land).takeIf { it.isFile } ?: file(c, id, !land).takeIf { it.isFile } ?: return null
        val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, b)
        var step = 1
        while (b.outWidth / (step * 2) >= maxSide && b.outHeight / (step * 2) >= maxSide) step *= 2
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = step })?.asImageBitmap()
    }.getOrNull()
}

/** The background of a Linux look: the person's own picture when they chose one, else the distribution's wallpaper, else its gradient. */
@Composable
private fun LinuxBackground(d: Distro, modifier: Modifier, content: @Composable () -> Unit) {
    if (LauncherPrefs.wallFile.isNotEmpty() || LauncherPrefs.wallFileLand.isNotEmpty()) { LauncherWallpaper(d.id, d.fallback, modifier, content); return }
    val ctx = LocalContext.current
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    LaunchedEffect(d.id) { LinuxWalls.ensure(ctx, d.id) }
    val bmp = remember(d.id, land, LinuxWalls.rev) {
        val dm = ctx.resources.displayMetrics
        LinuxWalls.bitmap(ctx, d.id, land, maxOf(dm.widthPixels, dm.heightPixels))
    }
    Box(modifier.fillMaxSize().background(d.bg)) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Box(Modifier.fillMaxSize().background(d.fallback))
        if (LauncherPrefs.wallDim > 0) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = LauncherPrefs.wallDim / 100f)))
        content()
    }
}

/** The clock of a panel, in the distribution's format (GNOME: "Dec 16  22:31" in the middle; Xfce and Cinnamon: the time). */
@Composable
private fun PanelClock(color: Color, gnome: Boolean, modifier: Modifier = Modifier) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedVisible(Unit) { while (true) { delay(15_000L); now = System.currentTimeMillis() } }
    val t = SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm" else "h:mm a", Locale.getDefault()).format(Date(now))
    val s = if (gnome) SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(now)) + "  " + t else t
    Text(s, color = color, fontSize = 13.sp, fontWeight = if (gnome) FontWeight.SemiBold else null, maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(50)).clickable { LauncherSession.clockOpen = !LauncherSession.clockOpen }.padding(horizontal = 8.dp, vertical = 3.dp))
}

/** The tray: network, sound and battery, and the power button (a tap shows the ways out). */
@Composable
private fun Tray(d: Distro) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { LauncherSession.quickOpen = !LauncherSession.quickOpen }.padding(horizontal = 6.dp, vertical = 2.dp)) {
        PIcon("wifi", d.text, 15.dp); PIcon("volume", d.text, 15.dp); PIcon("battery", d.text, 16.dp)
    }
    PowerClick(onDone = {}, modifier = Modifier.padding(start = 2.dp).size(26.dp)) { PIcon("power", d.text, 15.dp) }
    Spacer(Modifier.width(2.dp))
}

/** An app as a small icon of a panel or a dock, with the distribution's dot under the running one. */
@Composable
private fun PanelApp(state: LauncherState, app: LaunchApp, d: Distro, size: Dp) {
    Box(Modifier.size(size + 10.dp).clip(RoundedCornerShape(6.dp)).appTap(state, app) { state.open(app) }, contentAlignment = Alignment.Center) {
        LaunchAppPicture(app, size, d.accent.copy(alpha = .85f), Color.White)
    }
}

class LinuxLauncherLook(override val id: String) : LauncherLook {
    private val d = distro(id)
    override val nameEn = d.en
    override val nameTr = d.en
    override val taskbarHeight: Dp = if (d.top) 32.dp else 44.dp
    override val taskbarTop = d.top
    override val ownSearch = true

    @Composable
    override fun Background(modifier: Modifier, content: @Composable () -> Unit) = LinuxBackground(d, modifier, content)

    @Composable
    override fun Taskbar(state: LauncherState, modifier: Modifier) {
        val edge = LocalLauncherEdge.current
        Row(modifier.background(d.panel).padding(horizontal = maxOf(6.dp, edge)), verticalAlignment = Alignment.CenterVertically) {
            when (d) {
                Distro.KALI -> {
                    // the Whisker menu button, the quick launchers, the four workspaces, then the tray and the clock
                    Box(Modifier.size(26.dp).clip(RoundedCornerShape(4.dp)).background(if (LauncherSession.startOpen) d.accent else d.accent.copy(alpha = .22f)).clickable { LauncherSession.startOpen = !LauncherSession.startOpen }, contentAlignment = Alignment.Center) {
                        PIcon("apps", Color.White, 16.dp)
                    }
                    Spacer(Modifier.width(6.dp))
                    state.dock.take(4).forEach { PanelApp(state, it, d, 18.dp) }
                    Spacer(Modifier.width(6.dp))
                    var ws by remember { mutableIntStateOf(0) }
                    (0 until 4).forEach { i ->
                        Box(Modifier.padding(horizontal = 1.dp).size(width = 18.dp, height = 16.dp).clip(RoundedCornerShape(2.dp))
                            .background(if (i == ws) d.accent else Color(0xFF232833)).clickable { ws = i }, contentAlignment = Alignment.Center) {
                            Text("${i + 1}", color = if (i == ws) Color.White else d.sub, fontSize = 9.sp)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Tray(d)
                    PanelClock(d.text, false)
                }
                Distro.DEBIAN, Distro.UBUNTU -> {
                    // GNOME's top bar: Activities (the workspace pill on Ubuntu), the date and time in the middle, the system menu at the right
                    Box(Modifier.weight(1f)) {
                        Row(Modifier.clip(RoundedCornerShape(50)).background(if (LauncherSession.startOpen) Color(0x33FFFFFF) else Color.Transparent)
                            .clickable { LauncherSession.startOpen = !LauncherSession.startOpen }.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (d == Distro.UBUNTU) {
                                Box(Modifier.size(width = 22.dp, height = 7.dp).clip(RoundedCornerShape(50)).background(d.text))
                                repeat(2) { Spacer(Modifier.width(5.dp)); Box(Modifier.size(7.dp).clip(CircleShape).background(d.sub)) }
                            } else Text(tr("Activities", "Etkinlikler"), color = d.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    PanelClock(d.text, true)
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) { Tray(d) }
                }
                Distro.MINT -> {
                    // Cinnamon: the menu, the pinned apps, the window list space, the tray and the clock
                    Row(Modifier.fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(if (LauncherSession.startOpen) d.accent.copy(alpha = .35f) else Color.Transparent)
                        .clickable { LauncherSession.startOpen = !LauncherSession.startOpen }.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("apps", d.accent, 22.dp)
                        Text(" " + tr("Menu", "Menü"), color = d.text, fontSize = 13.sp)
                    }
                    Spacer(Modifier.width(4.dp))
                    state.dock.take(5).forEach { PanelApp(state, it, d, 24.dp) }
                    Spacer(Modifier.weight(1f))
                    Tray(d)
                    PanelClock(d.text, false)
                }
            }
        }
    }

    /** Ubuntu's dock down the left edge: the favourite apps with the orange dot, Show Apps at its foot. The other looks draw none. */
    @Composable
    override fun SideDock(state: LauncherState, modifier: Modifier) {
        if (d != Distro.UBUNTU || !LauncherPrefs.dockShown) return
        Column(modifier.width(58.dp).background(Color(0xD91D1D1D)).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            state.dock.forEach { app ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(width = 3.dp, height = 6.dp).clip(CircleShape).background(d.accent))
                    Box(Modifier.padding(start = 3.dp, top = 3.dp, bottom = 3.dp).size(44.dp).clip(RoundedCornerShape(10.dp)).appTap(state, app) { state.open(app) }, contentAlignment = Alignment.Center) {
                        LaunchAppPicture(app, 36.dp, d.accent, Color.White)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(if (LauncherSession.startOpen) Color(0x33FFFFFF) else Color.Transparent)
                .clickable { LauncherSession.startOpen = !LauncherSession.startOpen }, contentAlignment = Alignment.Center) {
                // Show Apps: the grid of nine dots
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { repeat(3) { Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { repeat(3) { Box(Modifier.size(5.dp).clip(CircleShape).background(d.text)) } } } }
            }
        }
    }

    @Composable
    override fun StartMenu(state: LauncherState, onClose: () -> Unit, modifier: Modifier) {
        if (d.gnome) GnomeOverview(state, onClose, modifier) else PanelMenu(state, onClose, modifier)
    }

    /** GNOME's app grid (Debian and Ubuntu): the search at the top, the apps in pages of a grid, the dash of favourites at the foot (Debian). */
    @Composable
    private fun GnomeOverview(state: LauncherState, onClose: () -> Unit, modifier: Modifier) {
        var q by remember { mutableStateOf("") }
        val list = remember(q, state.apps) { state.apps.filter { !it.pkg.startsWith("pulse:x:win:fun:") && it.label.contains(q.trim(), true) } }
        Column(modifier.fillMaxSize().background(Color(0xF01A1A1A)).statusBarsPadding().navigationBarsPadding().padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            SearchPill(q, { q = it }, tr("Type to search", "Aramak için yazın"), Modifier.widthIn(max = 420.dp).fillMaxWidth(.82f), Color(0xFF3A3A3A), d)
            LazyVerticalGrid(GridCells.Adaptive(86.dp), Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp)) {
                items(list, key = { it.pkg }) { app ->
                    Column(Modifier.padding(4.dp).clip(RoundedCornerShape(12.dp)).appTap(state, app) { state.open(app); onClose() }.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        LaunchAppPicture(app, 52.dp, d.accent, Color.White)
                        Text(app.label, color = d.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
            if (d == Distro.DEBIAN && state.dock.isNotEmpty()) Row(Modifier.padding(bottom = 10.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xCC2E2E2E)).padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                state.dock.forEach { app ->
                    Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).appTap(state, app) { state.open(app); onClose() }, contentAlignment = Alignment.Center) { LaunchAppPicture(app, 42.dp, d.accent, Color.White) }
                }
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClose), contentAlignment = Alignment.Center) { PIcon("close", d.text, 20.dp) }
            }
        }
    }

    /**
     * The panel menu (Kali's Whisker menu, Mint's Cinnamon menu): favourites and the app groups on one side, the apps on the other, the search,
     * and Settings, Lock and the power button. Kali's search is a shell prompt, like its terminal.
     */
    @Composable
    private fun PanelMenu(state: LauncherState, onClose: () -> Unit, modifier: Modifier) {
        val ctx = LocalContext.current
        var q by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf(if (state.dock.isNotEmpty()) "fav" else "all") }
        val groups = remember(state.apps) { groupedApps(state.apps) }
        val shown = remember(q, cat, state.apps, groups) {
            when {
                q.isNotBlank() -> state.apps.filter { !it.pkg.startsWith("pulse:x:win:fun:") && it.label.contains(q.trim(), true) }
                cat == "fav" -> state.dock
                cat == "all" -> state.apps.filter { !it.pkg.startsWith("pulse:x:win:fun:") }
                else -> groups.firstOrNull { it.first.name == cat }?.second.orEmpty()
            }
        }
        val kali = d == Distro.KALI
        val mono = if (kali) com.umutk.pulse.features.TermMono else FontFamily.Default
        val menuBg = if (kali) Color(0xF5141820) else Color(0xF5353535)
        Box(modifier.fillMaxSize().background(Color(0x55000000)).clickable(onClick = onClose).statusBarsPadding().navigationBarsPadding()
            .padding(top = if (d.top) taskbarHeight else 0.dp, bottom = if (d.top) 0.dp else taskbarHeight), contentAlignment = if (d.top) Alignment.TopStart else Alignment.BottomStart) {
            Column(Modifier.padding(4.dp).widthIn(max = 460.dp).fillMaxWidth(.96f).fillMaxHeight(.82f).clip(RoundedCornerShape(if (kali) 4.dp else 6.dp))
                .background(menuBg).border(1.dp, if (kali) d.accent.copy(alpha = .5f) else Color(0xFF4A4A4A), RoundedCornerShape(if (kali) 4.dp else 6.dp)).clickable(enabled = false) {}.padding(8.dp)) {
                // the head: the user, and Settings / Lock / power
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(d.accent.copy(alpha = .3f)), contentAlignment = Alignment.Center) { PIcon("person", d.text, 18.dp) }
                    Text(if (kali) "kali" else tr("User", "Kullanıcı"), color = d.text, fontSize = 14.sp, fontFamily = mono, modifier = Modifier.padding(start = 8.dp).weight(1f))
                    Box(Modifier.size(32.dp).clip(CircleShape).clickable { onClose(); openLauncherSettings(ctx) }, contentAlignment = Alignment.Center) { PIcon("settings", d.text, 18.dp) }
                    Box(Modifier.size(32.dp).clip(CircleShape).clickable { onClose(); LauncherSession.lockOpen = true }, contentAlignment = Alignment.Center) { PIcon("lock", d.text, 18.dp) }
                    PowerClick(onDone = onClose, modifier = Modifier.size(32.dp)) { PIcon("power", d.text, 18.dp) }
                }
                Spacer(Modifier.height(6.dp))
                if (kali) {
                    // the search as Kali's two-line zsh prompt
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).background(Color(0xFF0B0D12)).border(1.dp, d.accent.copy(alpha = .4f), RoundedCornerShape(3.dp)).padding(horizontal = 8.dp, vertical = 5.dp)) {
                        Row {
                            Text("┌──(", color = d.accent, fontFamily = mono, fontSize = 12.sp)
                            Text("kali㉿pulse", color = Color(0xFF5FB3FF), fontFamily = mono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(")-[", color = d.accent, fontFamily = mono, fontSize = 12.sp); Text("~", color = d.text, fontFamily = mono, fontSize = 12.sp, fontWeight = FontWeight.Bold); Text("]", color = d.accent, fontFamily = mono, fontSize = 12.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("└─", color = d.accent, fontFamily = mono, fontSize = 12.sp); Text("$ ", color = Color(0xFF5FB3FF), fontFamily = mono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = d.text, fontFamily = mono, fontSize = 13.sp), cursorBrush = SolidColor(d.accent), modifier = Modifier.weight(1f),
                                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { shown.firstOrNull()?.let { state.open(it); onClose() } }),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done, autoCorrect = false))
                        }
                    }
                } else SearchPill(q, { q = it }, tr("Search", "Ara"), Modifier.fillMaxWidth(), Color(0xFF262626), d)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.weight(1f)) {
                    // Mint keeps the groups on the left of the apps, Kali's Whisker menu on the right
                    @Composable fun Cats() {
                        LazyColumn(Modifier.width(128.dp).fillMaxHeight()) {
                            val rows = listOf("fav" to tr("Favorites", "Sık kullanılanlar"), "all" to tr("All applications", "Tüm uygulamalar")) + groups.map { it.first.name to tr(it.first.en, it.first.tr) }
                            items(rows) { (k, label) ->
                                val sel = k == cat && q.isBlank()
                                Text(label, color = if (sel) Color.White else d.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(if (sel) d.accent.copy(alpha = if (kali) .85f else .6f) else Color.Transparent)
                                        .clickable { cat = k; q = "" }.padding(horizontal = 8.dp, vertical = 9.dp))
                            }
                        }
                    }
                    if (!kali) { Cats(); Spacer(Modifier.width(6.dp)) }
                    LazyColumn(Modifier.weight(1f).fillMaxHeight()) {
                        items(shown, key = { it.pkg }) { app ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).appTap(state, app) { state.open(app); onClose() }.padding(horizontal = 6.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                LaunchAppPicture(app, 26.dp, d.accent, Color.White)
                                Text(app.label, color = d.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp))
                            }
                        }
                    }
                    if (kali) { Spacer(Modifier.width(6.dp)); Cats() }
                }
            }
        }
    }

    /** An app on the desktop: its icon and its name in white with a soft shadow, as the Linux desktops draw them. */
    @Composable
    override fun IconCell(app: LaunchApp, iconDp: Int, modifier: Modifier) {
        Column(modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            LaunchAppPicture(app, iconDp.dp, d.accent, Color.White)
            if (LauncherPrefs.labels) Text(app.label, color = Color.White, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                style = TextStyle(shadow = Shadow(Color.Black, blurRadius = 4f)), modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** A rounded search field of the menus. */
@Composable
private fun SearchPill(q: String, onQ: (String) -> Unit, hint: String, modifier: Modifier, fill: Color, d: Distro) {
    Row(modifier.clip(RoundedCornerShape(50)).background(fill).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon("search", d.sub, 16.dp)
        Box(Modifier.padding(start = 8.dp).weight(1f)) {
            if (q.isEmpty()) Text(hint, color = d.sub, fontSize = 14.sp)
            BasicTextField(q, onQ, singleLine = true, textStyle = TextStyle(color = d.text, fontSize = 14.sp), cursorBrush = SolidColor(d.accent), modifier = Modifier.fillMaxWidth())
        }
    }
}

/** The picture of a Linux look in the look pickers: the distribution's wallpaper when it is here, its panel, menu button and a few icons. */
@Composable
internal fun LinuxLookPicture(id: String, modifier: Modifier) {
    val d = distro(id)
    val ctx = LocalContext.current
    LaunchedEffect(id) { LinuxWalls.ensure(ctx, id) }
    val bmp = remember(id, LinuxWalls.rev) { LinuxWalls.bitmap(ctx, id, false, 360) }
    Box(modifier.clip(RoundedCornerShape(4.dp)).background(d.fallback)) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Row(Modifier.fillMaxWidth().height(9.dp).align(if (d.top) Alignment.TopStart else Alignment.BottomStart).background(d.panel).padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(5.dp).clip(RoundedCornerShape(1.dp)).background(d.accent))
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(width = 10.dp, height = 3.dp).background(d.text.copy(alpha = .7f)))
        }
        if (d == Distro.UBUNTU) Column(Modifier.padding(top = 9.dp).width(9.dp).fillMaxHeight().background(Color(0xD91D1D1D)).padding(vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(4) { Box(Modifier.size(5.dp).clip(RoundedCornerShape(1.dp)).background(if (it == 0) d.accent else Color(0xFF9A9A9A))) }
        }
        Column(Modifier.padding(start = if (d == Distro.UBUNTU) 13.dp else 5.dp, top = if (d.top) 13.dp else 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(2) { Box(Modifier.size(9.dp).clip(RoundedCornerShape(2.dp)).background(if (it == 0) d.accent else Color.White.copy(alpha = .85f))) }
        }
    }
}
