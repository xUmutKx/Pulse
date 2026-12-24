package com.umutk.pulse.extras.launcher

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr

/**
 * The settings of Kali's Xfce as Xfconf keeps them: channel and property names, values and defaults are Kali's own (kali-themes' and Xfce's xml files).
 * Every property here is read somewhere on the desktop: changing one, in its dialog or in the Settings Editor, shows at once.
 */
internal object KaliConf {
    /** A property: [path] is "channel/property", [def] Kali's default; its type is told by the default. */
    class Prop(val path: String, val def: String) { val bool get() = def == "true" || def == "false"; val int get() = def.toIntOrNull() != null }
    val ALL = """
        xsettings/Net/ThemeName=Kali-Dark
        xsettings/Net/IconThemeName=Flat-Remix-Blue-Dark
        xsettings/Gdk/WindowScalingPercent=100
        xfwm4/general/button_layout=O|HMC
        xfwm4/general/title_alignment=center
        xfwm4/general/double_click_action=maximize
        xfwm4/general/inactive_opacity=100
        xfwm4/general/workspace_names=
        xfce4-panel/panels/panel-1/position=top
        xfce4-panel/panels/panel-1/size=34
        xfce4-panel/panels/panel-1/background-alpha=100
        xfce4-panel/plugins/showdesktop=true
        xfce4-panel/plugins/directorymenu=true
        xfce4-panel/plugins/editor=true
        xfce4-panel/plugins/browser=true
        xfce4-panel/plugins/terminal=true
        xfce4-panel/plugins/pager=true
        xfce4-panel/plugins/tasklist=true
        xfce4-panel/plugins/tasklist/show-labels=false
        xfce4-panel/plugins/tasklist/grouping=true
        xfce4-panel/plugins/cpugraph=true
        xfce4-panel/plugins/systray=true
        xfce4-panel/plugins/genmon=true
        xfce4-panel/plugins/pulseaudio=true
        xfce4-panel/plugins/notification-plugin=true
        xfce4-panel/plugins/power-manager-plugin=true
        xfce4-panel/plugins/clock=true
        xfce4-panel/plugins/clock/digital-time-format=%H:%M
        xfce4-panel/plugins/actions=true
        xfce4-panel/plugins/whiskermenu/menu-width=570
        xfce4-panel/plugins/whiskermenu/menu-height=700
        xfce4-panel/plugins/whiskermenu/item-icon-size=28
        xfce4-panel/plugins/whiskermenu/position-categories-alternate=true
        xfce4-panel/plugins/whiskermenu/launcher-show-description=false
        xfce4-panel/plugins/whiskermenu/menu-opacity=100
        xfce4-power-manager/show-panel-label=0
        xfce4-desktop/desktop-icons/file-icons/show-home=true
        xfce4-desktop/desktop-icons/file-icons/show-trash=true
    """.trim().lines().map { l -> l.trim().let { Prop(it.substringBefore('='), it.substringAfter('=')) } }
    private val byPath = ALL.associateBy { it.path }

    fun str(p: String): String = LauncherPrefs.lxStr("xf:$p", byPath[p]?.def ?: "")
    fun on(p: String): Boolean = str(p) == "true"
    fun int(p: String): Int = str(p).toIntOrNull() ?: byPath[p]?.def?.toIntOrNull() ?: 0
    fun set(c: Context, p: String, v: Any) {
        LauncherPrefs.setLx(c, "xf:$p", v)
        // the two icons of the desktop are the launcher's own
        if (p.endsWith("show-home")) DeskPins.put(c, "pulse:files", v.toString() == "true", "kali")
        if (p.endsWith("show-trash")) DeskPins.put(c, "pulse:recycle", v.toString() == "true", "kali")
    }
    fun changed(p: String) = LauncherPrefs.lx.containsKey("xf:$p") && str(p) != byPath[p]?.def
    fun reset(c: Context, p: String) { set(c, p, byPath[p]?.def ?: "") }

    /** The nine colours of kali-themes, with the selection colour of each one's gtk.css. */
    val COLOURS = listOf("" to 0xFF2777FF, "Green" to 0xFF06A284, "Orange" to 0xFFFD7D00, "Pink" to 0xFFCD0245, "Purple" to 0xFFA400A4, "Red" to 0xFFEC0101, "Slate" to 0xFF5B739D, "Teal" to 0xFF0BBBC4, "Yellow" to 0xFFFFC730)
    fun theme() = str("xsettings/Net/ThemeName")
    /** The folders' colour of the Flat Remix icons, "" for Kali's blue. */
    fun iconColour() = str("xsettings/Net/IconThemeName").removePrefix("Flat-Remix-").substringBefore('-').let { if (it == "Blue" || it !in ICONS) "" else it }
    val ICONS = listOf("Blue", "Green", "Orange", "Pink", "Purple", "Red", "Slate", "Teal", "Yellow")
    fun light() = theme().endsWith("-Light")
    fun colour() = theme().removePrefix("Kali-").substringBefore('-').let { n -> if (COLOURS.any { it.first == n }) n else "" }
    fun themeName(colour: String, light: Boolean) = "Kali-" + (if (colour.isEmpty()) "" else "$colour-") + if (light) "Light" else "Dark"
    val accent get() = Color(COLOURS.first { it.first == colour() }.second)
    /** The title bar and body of a window: themerc and gtk.css of the light and the dark set. */
    val title get() = if (light()) Color(0xFFFFFFFF) else Color(0xFF23252E)
    val titleInk get() = if (light()) Color.Black else Color.White
    val idleInk get() = if (light()) Color(0xFF8D8D8D) else Color(0xFF8C8F94)

    fun item(plugin: String) = on("xfce4-panel/plugins/$plugin")
    fun panelTop() = str("xfce4-panel/panels/panel-1/position") != "bottom"
    fun panelSize(): Dp = int("xfce4-panel/panels/panel-1/size").coerceIn(24, 64).dp
    /** The panel's pictures grow with it (34 is Kali's size). */
    fun panelScale(): Float = panelSize().value / 34f
    fun panelAlpha() = int("xfce4-panel/panels/panel-1/background-alpha").coerceIn(0, 100) / 100f
    fun whisker(k: String) = "xfce4-panel/plugins/whiskermenu/$k"
    fun workspace(i: Int) = str("xfwm4/general/workspace_names").split('|').getOrNull(i)?.trim().orEmpty().ifEmpty { tr("Workspace ${i + 1}", "Çalışma alanı ${i + 1}") }
    /** The clock's format, in the letters of strftime as Xfce writes it. */
    fun clock(now: Long): String {
        val shape = str("xfce4-panel/plugins/clock/digital-time-format").replace("%H", "HH").replace("%M", "mm").replace("%S", "ss").replace("%I", "hh").replace("%p", "a").replace("%R", "HH:mm").replace("%T", "HH:mm:ss")
            .replace("%a", "EEE").replace("%d", "dd").replace("%b", "MMM").replace("%m", "MM").replace("%Y", "yyyy")
        return runCatching { java.text.SimpleDateFormat(shape, java.util.Locale.getDefault()).format(java.util.Date(now)) }.getOrElse { java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(now)) }
    }
}

private class XfPage(val id: String, val pic: String, val en: String, val trName: String, val group: Int)
/** Kali's Settings Manager: the same dialogs under the same headings. */
private val PAGES = listOf(
    XfPage("appearance", "appearance", "Appearance", "Görünüm", 0), XfPage("desktop", "desktop", "Desktop", "Masaüstü", 0), XfPage("notify", "notify", "Notifications", "Bildirimler", 0),
    XfPage("panel", "panel", "Panel", "Panel", 0), XfPage("mousepad", "mousepad", "Text Editor Settings", "Metin Düzenleyici Ayarları", 0), XfPage("thunar", "thunar", "Thunar Preferences", "Thunar Tercihleri", 0),
    XfPage("wm", "wm", "Window Manager", "Pencere Yöneticisi", 0), XfPage("tweaks", "tweaks", "Window Manager Tweaks", "Pencere Yöneticisi İnce Ayarları", 0), XfPage("workspaces", "workspaces", "Workspaces", "Çalışma Alanları", 0),
    XfPage("color", "color", "Color Profiles", "Renk Profilleri", 1), XfPage("display", "display", "Display", "Ekran", 1), XfPage("keyboard", "keyboard", "Keyboard", "Klavye", 1),
    XfPage("mouse", "mouse", "Mouse and Touchpad", "Fare ve Dokunmatik Yüzey", 1), XfPage("power", "power", "Power Manager", "Güç Yöneticisi", 1),
    XfPage("accessibility", "accessibility", "Accessibility", "Erişilebilirlik", 2), XfPage("mime", "mime", "Default Applications", "Öntanımlı Uygulamalar", 2), XfPage("session", "session", "Session and Startup", "Oturum ve Başlangıç", 2),
    XfPage("editor", "editor", "Settings Editor", "Ayar Düzenleyicisi", 3))
internal fun kaliPageTitle(id: String) = PAGES.firstOrNull { "xf:" + it.id == id }?.let { tr(it.en, it.trName) }

/** Another tile of the manager: Pulse's own pages among "Other". */
internal class KaliExtra(val label: String, val picture: @Composable () -> Unit, val go: () -> Unit)

@Composable
internal fun KaliSettingsHome(extras: List<KaliExtra>, onOpen: (String) -> Unit) {
    var q by remember { mutableStateOf("") }
    val ink = xfInk(); val dim = xfDim()
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(4.dp)).background(xfWell()).border(1.dp, xfLine(), RoundedCornerShape(4.dp)).padding(horizontal = 9.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon("search", dim, 15.dp)
        BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = ink, fontSize = 13.sp), cursorBrush = SolidColor(KaliConf.accent), modifier = Modifier.padding(start = 8.dp).weight(1f))
        if (q.isNotEmpty()) Box(Modifier.clickable { q = "" }) { PIcon("close", dim, 13.dp) }
    }
    fun hit(s: String) = q.isBlank() || s.contains(q.trim(), true)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val n = (maxWidth / 190.dp).toInt().coerceIn(1, 5)
        Column {
            listOf(tr("Personal", "Kişisel"), tr("Hardware", "Donanım"), tr("System", "Sistem"), tr("Other", "Diğer")).forEachIndexed { g, head ->
                val cells: List<Triple<String, @Composable () -> Unit, () -> Unit>> = PAGES.filter { it.group == g && (hit(it.en) || hit(it.trName)) }
                    .map { p -> Triple<String, @Composable () -> Unit, () -> Unit>(tr(p.en, p.trName), { KaliWebp(p.pic, 34.dp) }, { onOpen("xf:" + p.id) }) } +
                    (if (g == 3) extras.filter { hit(it.label) }.map { e -> Triple(e.label, e.picture, e.go) } else emptyList())
                if (cells.isEmpty()) return@forEachIndexed
                Text(head, color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(xfLine()))
                cells.chunked(n).forEach { row -> Row(Modifier.fillMaxWidth()) {
                    row.forEach { (label, pic, go) -> Row(Modifier.weight(1f).clip(RoundedCornerShape(4.dp)).clickable(onClick = go).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) { pic() }
                        Text(label, color = ink, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 9.dp)) } }
                    repeat(n - row.size) { Spacer(Modifier.weight(1f)) } } }
            }
        }
    }
}

@Composable
private fun KaliWebp(n: String, size: Dp) {
    val b = KaliArt.bitmap(LocalContext.current, "settings/$n.webp")
    if (b != null) androidx.compose.foundation.Image(b, null, Modifier.size(size), filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium)
}

internal fun xfInk() = if (KaliConf.light()) Color(0xFF2E3436) else Color(0xFFEEEEEC)
internal fun xfDim() = if (KaliConf.light()) Color(0xFF7A7F87) else Color(0xFF9599A5)
internal fun xfBody() = if (KaliConf.light()) Color(0xFFFFFFFF) else Color(0xFF23252E)
internal fun xfWell() = if (KaliConf.light()) Color(0xFFFAFAFA) else Color(0xFF272A34)
internal fun xfLine() = if (KaliConf.light()) Color(0xFFD5D8DD) else Color(0xFF1A1C23)
internal fun xfButton() = if (KaliConf.light()) Color(0xFFF0F1F3) else Color(0xFF333744)

// the controls of a GTK dialog in Kali's theme
@Composable
private fun XfHead(s: String) = Text(s, color = xfInk(), fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))

@Composable
private fun XfCheck(label: String, on: Boolean, set: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { set(!on) }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(17.dp).clip(RoundedCornerShape(3.dp)).background(if (on) KaliConf.accent else xfWell()).border(1.dp, if (on) KaliConf.accent else xfDim().copy(alpha = .6f), RoundedCornerShape(3.dp)), contentAlignment = Alignment.Center) {
            if (on) PIcon("check", Color.White, 12.dp) }
        Text(label, color = xfInk(), fontSize = 13.sp, modifier = Modifier.padding(start = 9.dp))
    }
}
@Composable
private fun XfConf(label: String, prop: String) { val c = LocalContext.current; XfCheck(label, KaliConf.on(prop)) { KaliConf.set(c, prop, it) } }

@Composable
private fun <T> XfCombo(label: String, sel: T, opts: List<Pair<T, String>>, pick: (T) -> Unit) {
    var at by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = xfInk(), fontSize = 13.sp, modifier = Modifier.weight(1f))
        Box {
            Row(Modifier.widthIn(min = 120.dp).clip(RoundedCornerShape(4.dp)).background(xfButton()).border(1.dp, xfLine(), RoundedCornerShape(4.dp)).onGloballyPositioned { at = it.positionInRoot() }.clickable { LauncherSession.pressAt = at; open = true }.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(opts.firstOrNull { it.first == sel }?.second.orEmpty(), color = xfInk(), fontSize = 13.sp, maxLines = 1); PIcon("chevron", xfDim(), 12.dp, Modifier.padding(start = 6.dp)) }
            if (open) LinuxMenu({ open = false }, 210.dp) { opts.forEach { (v, n) -> LxItem(null, n, checked = v == sel) { open = false; pick(v) } } }
        }
    }
}
@Composable
private fun XfPick(label: String, prop: String, opts: List<Pair<String, String>>) { val c = LocalContext.current; XfCombo(label, KaliConf.str(prop), opts) { KaliConf.set(c, prop, it) } }

@Composable
private fun XfScale(label: String, prop: String, from: Int, to: Int, unit: String = "", step: Int = 1) {
    val c = LocalContext.current
    var v by remember(KaliConf.int(prop)) { mutableIntStateOf(KaliConf.int(prop)) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = xfInk(), fontSize = 13.sp, modifier = Modifier.weight(.8f))
        Slider(v.toFloat(), { v = ((it / step).toInt() * step).coerceIn(from, to) }, Modifier.weight(1f).height(34.dp), valueRange = from.toFloat()..to.toFloat(), onValueChangeFinished = { KaliConf.set(c, prop, v) },
            colors = SliderDefaults.colors(thumbColor = KaliConf.accent, activeTrackColor = KaliConf.accent, inactiveTrackColor = xfWell()))
        Text("$v$unit", color = xfDim(), fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp).width(44.dp))
    }
}
@Composable
private fun XfButton(label: String, on: Boolean = false, click: () -> Unit) {
    Box(Modifier.padding(end = 6.dp, top = 5.dp, bottom = 2.dp).clip(RoundedCornerShape(4.dp)).background(if (on) KaliConf.accent else xfButton()).border(1.dp, xfLine(), RoundedCornerShape(4.dp)).clickable(onClick = click).padding(horizontal = 12.dp, vertical = 7.dp)) {
        Text(label, color = if (on) Color.White else xfInk(), fontSize = 13.sp) }
}
@Composable
private fun XfEntry(value: String, set: (String) -> Unit) {
    BasicTextField(value, set, singleLine = true, textStyle = TextStyle(color = xfInk(), fontSize = 13.sp), cursorBrush = SolidColor(KaliConf.accent),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(4.dp)).background(xfWell()).border(1.dp, xfLine(), RoundedCornerShape(4.dp)).padding(horizontal = 9.dp, vertical = 7.dp))
}
/** The tabs of a GTK notebook: the open one is underlined in the theme's colour. */
@Composable
private fun XfTabs(tabs: List<String>, sel: Int, pick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).horizontalScroll(rememberScrollState())) {
        tabs.forEachIndexed { i, t -> Column(Modifier.clickable { pick(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(t, color = if (i == sel) xfInk() else xfDim(), fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
            Box(Modifier.width(56.dp).height(3.dp).background(if (i == sel) KaliConf.accent else Color.Transparent)) } }
    }
}

private fun go(c: Context, action: String) { runCatching { c.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { runCatching { c.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } } }

/** One dialog of the manager ([id] as in [PAGES], after "xf:"). [old] opens one of the launcher's own pages in the same window. */
@Composable
internal fun KaliSettingsPage(id: String, old: @Composable (String) -> Unit) {
    val c = LocalContext.current
    var tab by remember(id) { mutableIntStateOf(0) }
    when (id.removePrefix("xf:")) {
        "appearance" -> {
            XfTabs(listOf(tr("Style", "Biçem"), tr("Icons", "Simgeler"), tr("Settings", "Ayarlar")), tab) { tab = it }
            if (tab == 1) KaliConf.ICONS.forEach { n ->
                val name = "Flat-Remix-$n-Dark"; val on = KaliConf.str("xsettings/Net/IconThemeName") == name
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).background(if (on) KaliConf.accent else xfWell()).clickable { KaliConf.set(c, "xsettings/Net/IconThemeName", name) }.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    val b = remember(n) { FlatRemix.sample(c, if (n == "Blue") "" else n) }
                    if (b != null) androidx.compose.foundation.Image(b, null, Modifier.size(26.dp))
                    Text(name, color = if (on) Color.White else xfInk(), fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp))
                }
            } else if (tab == 0) KaliConf.COLOURS.forEach { (n, col) -> listOf(false, true).forEach { li ->
                val name = KaliConf.themeName(n, li); val on = KaliConf.theme() == name
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).background(if (on) KaliConf.accent else xfWell()).clickable { KaliConf.set(c, "xsettings/Net/ThemeName", name) }.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp, 20.dp).clip(RoundedCornerShape(3.dp)).background(if (li) Color.White else Color(0xFF23252E)).border(1.dp, Color(0x55808080), RoundedCornerShape(3.dp))) {
                        Box(Modifier.align(Alignment.TopEnd).padding(3.dp).size(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(col))); Box(Modifier.align(Alignment.BottomStart).padding(4.dp).size(14.dp, 3.dp).background(Color(col))) }
                    Text(name, color = if (on) Color.White else xfInk(), fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp))
                }
            } } else {
                XfPick(tr("Window Scaling", "Pencere ölçekleme"), "xsettings/Gdk/WindowScalingPercent", listOf("80", "90", "100", "110", "125", "150").map { it to "$it%" })
                old("look")
            }
        }
        "desktop" -> {
            XfTabs(listOf(tr("Background", "Arka plan"), tr("Icons", "Simgeler")), tab) { tab = it }
            if (tab == 0) old("desk") else {
                XfHead(tr("Default Icons", "Öntanımlı simgeler"))
                XfConf(tr("Home", "Ev"), "xfce4-desktop/desktop-icons/file-icons/show-home"); XfConf(tr("Trash", "Çöp"), "xfce4-desktop/desktop-icons/file-icons/show-trash")
                XfHead(tr("Appearance", "Görünüm"))
                XfCombo(tr("Icon size", "Simge boyutu"), LauncherPrefs.iconDp, listOf(36, 42, 48, 60, 76).map { it to "$it" }) { LauncherPrefs.iconDp = it; LauncherPrefs.save(c) }
            }
        }
        "notify" -> {
            val nm = c.getSystemService(android.app.NotificationManager::class.java); var dnd by remember { mutableStateOf(nm.currentInterruptionFilter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL) }
            XfCheck(tr("Do not disturb", "Rahatsız etme"), dnd) { v ->
                if (!nm.isNotificationPolicyAccessGranted) go(c, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                else { nm.setInterruptionFilter(if (v) android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY else android.app.NotificationManager.INTERRUPTION_FILTER_ALL); dnd = v } }
            XfConf(tr("Show in the panel", "Panelde göster"), "xfce4-panel/plugins/notification-plugin")
            Row { XfButton(tr("Log", "Günlük")) { openDesktopItem(c, "pulse:x:linux:notify", "kali") }; XfButton(tr("Applications", "Uygulamalar")) { go(c, "android.settings.ALL_APPS_NOTIFICATION_SETTINGS") } }
        }
        "panel" -> {
            XfTabs(listOf(tr("Display", "Ekran"), tr("Appearance", "Görünüm"), tr("Items", "Ögeler"), "Whisker Menu"), tab) { tab = it }
            val p = "xfce4-panel/plugins/"
            when (tab) {
                0 -> { XfPick(tr("Position", "Konum"), "xfce4-panel/panels/panel-1/position", listOf("top" to tr("Top", "Üst"), "bottom" to tr("Bottom", "Alt")))
                    XfScale(tr("Row size (pixels)", "Satır boyutu (piksel)"), "xfce4-panel/panels/panel-1/size", 24, 56)
                    XfCheck(tr("Bottom dock", "Alt dok"), LauncherPrefs.lxOn("dock", true)) { LauncherPrefs.setLx(c, "dock", it) } }
                1 -> { XfScale(tr("Opacity", "Matlık"), "xfce4-panel/panels/panel-1/background-alpha", 0, 100, "%", 5)
                    XfConf(tr("Window buttons: labels", "Pencere düğmeleri: etiketler"), p + "tasklist/show-labels"); XfConf(tr("Window buttons: grouping", "Pencere düğmeleri: gruplama"), p + "tasklist/grouping")
                    XfPick(tr("Clock", "Saat"), p + "clock/digital-time-format", listOf("%H:%M", "%H:%M:%S", "%I:%M %p", "%a %d %b, %H:%M", "%d.%m.%Y %H:%M").map { it to it })
                    XfPick(tr("Battery label", "Pil etiketi"), "xfce4-power-manager/show-panel-label", listOf("0" to tr("None", "Yok"), "1" to tr("Percentage", "Yüzde"))) }
                2 -> listOf("showdesktop" to tr("Show Desktop", "Masaüstünü Göster"), "directorymenu" to tr("Directory Menu", "Dizin Menüsü"), "editor" to tr("Launcher: Text Editor", "Başlatıcı: Metin Düzenleyici"), "browser" to tr("Launcher: Web Browser", "Başlatıcı: Web Tarayıcısı"),
                    "terminal" to tr("Launcher: Terminal Emulator", "Başlatıcı: Uçbirim"), "pager" to tr("Workspace Switcher", "Çalışma Alanı Değiştirici"), "tasklist" to tr("Window Buttons", "Pencere Düğmeleri"), "cpugraph" to tr("CPU Graph", "İşlemci Grafiği"),
                    "systray" to tr("Status Tray Plugin", "Durum Tepsisi"), "genmon" to "Generic Monitor (VPN IP)", "pulseaudio" to "PulseAudio Plugin", "notification-plugin" to tr("Notification Plugin", "Bildirim Eklentisi"),
                    "power-manager-plugin" to tr("Power Manager Plugin", "Güç Yöneticisi Eklentisi"), "clock" to tr("Clock", "Saat"), "actions" to tr("Action Buttons", "Eylem Düğmeleri")).forEach { (k, n) -> XfConf(n, p + k) }
                else -> { XfScale(tr("Width", "Genişlik"), KaliConf.whisker("menu-width"), 320, 900, "", 10); XfScale(tr("Height", "Yükseklik"), KaliConf.whisker("menu-height"), 300, 900, "", 10)
                    XfScale(tr("Application icon size", "Uygulama simge boyutu"), KaliConf.whisker("item-icon-size"), 16, 48, "", 2); XfScale(tr("Opacity", "Matlık"), KaliConf.whisker("menu-opacity"), 40, 100, "%", 5)
                    XfConf(tr("Categories on the right", "Kategoriler sağda"), KaliConf.whisker("position-categories-alternate")); XfConf(tr("Show application descriptions", "Uygulama açıklamalarını göster"), KaliConf.whisker("launcher-show-description")) }
            }
        }
        "wm" -> {
            XfTabs(listOf(tr("Style", "Biçem"), tr("Keyboard", "Klavye"), tr("Advanced", "Gelişmiş")), tab) { tab = it }
            when (tab) {
                0 -> { XfPick(tr("Title alignment", "Başlık hizası"), "xfwm4/general/title_alignment", listOf("left" to tr("Left", "Sol"), "center" to tr("Center", "Orta"), "right" to tr("Right", "Sağ"))); ButtonLayout(c) }
                1 -> XfKeys(WM_KEYS)
                else -> { XfPick(tr("Double click on the title", "Başlığa çift tıklama"), "xfwm4/general/double_click_action", listOf("maximize" to tr("Maximize window", "Pencereyi büyüt"), "shade" to tr("Shade window", "Pencereyi topla"), "hide" to tr("Hide window", "Pencereyi gizle"), "none" to tr("Nothing", "Hiçbiri")))
                    XfCheck(tr("Snap windows to the screen edges", "Pencereleri ekran kenarına yasla"), LauncherPrefs.dragSnap) { LauncherPrefs.dragSnap = it; LauncherPrefs.save(c) } }
            }
        }
        "tweaks" -> {
            XfTabs(listOf(tr("Cycling", "Dolaşma"), tr("Compositor", "Birleştirici")), tab) { tab = it }
            if (tab == 0) XfCheck(tr("Alt+Tab cycles the desktop's windows", "Alt+Tab masaüstünün pencerelerini dolaşır"), LauncherPrefs.blockAltTab) { LauncherPrefs.blockAltTab = it; LauncherPrefs.save(c) }
            else { XfCheck(tr("See-through panel and windows", "Saydam panel ve pencereler"), LauncherPrefs.linuxGlass) { LauncherPrefs.linuxGlass = it; LauncherPrefs.save(c) }
                XfScale(tr("Opacity of inactive windows", "Etkin olmayan pencerelerin matlığı"), "xfwm4/general/inactive_opacity", 40, 100, "%", 5) }
        }
        "workspaces" -> {
            XfCombo(tr("Number of workspaces", "Çalışma alanı sayısı"), LinuxDesk.count(), (1..8).map { it to "$it" }) { LinuxDesk.setCount(c, it) }
            XfHead(tr("Names", "Adlar"))
            val names = List(LinuxDesk.count()) { KaliConf.str("xfwm4/general/workspace_names").split('|').getOrElse(it) { "" } }
            names.forEachIndexed { i, _ -> XfEntry(names[i].ifEmpty { KaliConf.workspace(i) }) { v -> KaliConf.set(c, "xfwm4/general/workspace_names", names.toMutableList().also { it[i] = v.replace("|", "") }.joinToString("|")) } }
        }
        "color" -> Row { XfButton(tr("Colours", "Renkler")) { go(c, "android.settings.COLOR_MODE_SETTINGS") }; XfButton(tr("Night Light", "Gece Işığı")) { go(c, "android.settings.NIGHT_DISPLAY_SETTINGS") } }
        "display" -> {
            val m = c.resources.displayMetrics; var free by remember { mutableIntStateOf(0) }
            Text("${m.widthPixels}x${m.heightPixels} · %.0f Hz · ${m.densityDpi} dpi".format(remember { (c.getSystemService(android.hardware.display.DisplayManager::class.java)).getDisplay(0)?.refreshRate ?: 60f }), color = xfInk(), fontSize = 13.sp)
            val can = remember(free) { Settings.System.canWrite(c) }
            if (!can) XfButton(tr("Allow", "İzin ver")) { runCatching { c.startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:" + c.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }; free++ }
            else {
                var b by remember { mutableStateOf(runCatching { Settings.System.getInt(c.contentResolver, Settings.System.SCREEN_BRIGHTNESS) }.getOrDefault(128) / 255f) }
                Row(verticalAlignment = Alignment.CenterVertically) { Text(tr("Brightness", "Parlaklık"), color = xfInk(), fontSize = 13.sp, modifier = Modifier.weight(.6f))
                    Slider(b, { b = it; runCatching { Settings.System.putInt(c.contentResolver, Settings.System.SCREEN_BRIGHTNESS, (it * 255).toInt().coerceIn(1, 255)) } }, Modifier.weight(1f), colors = SliderDefaults.colors(thumbColor = KaliConf.accent, activeTrackColor = KaliConf.accent, inactiveTrackColor = xfWell())) }
                var rot by remember { mutableStateOf(runCatching { Settings.System.getInt(c.contentResolver, Settings.System.ACCELEROMETER_ROTATION) }.getOrDefault(0) == 1) }
                XfCheck(tr("Rotate automatically", "Kendiliğinden döndür"), rot) { rot = it; runCatching { Settings.System.putInt(c.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (it) 1 else 0) } }
            }
            Row { XfButton(tr("Resolution and more", "Çözünürlük ve fazlası")) { go(c, Settings.ACTION_DISPLAY_SETTINGS) } }
        }
        "keyboard" -> {
            XfTabs(listOf(tr("Application Shortcuts", "Uygulama Kısayolları"), tr("Layout", "Düzen")), tab) { tab = it }
            if (tab == 0) XfKeys(APP_KEYS) else Row { XfButton(tr("Physical keyboard", "Fiziksel klavye")) { go(c, "android.settings.HARD_KEYBOARD_SETTINGS") }; XfButton(tr("On-screen keyboards", "Ekran klavyeleri")) { go(c, Settings.ACTION_INPUT_METHOD_SETTINGS) } }
        }
        "mouse" -> com.umutk.pulse.SubScreen("page:pointer") {}
        "power" -> {
            XfPick(tr("Label in the panel", "Paneldeki etiket"), "xfce4-power-manager/show-panel-label", listOf("0" to tr("None", "Yok"), "1" to tr("Percentage", "Yüzde")))
            XfConf(tr("System tray icon", "Sistem tepsisi simgesi"), "xfce4-panel/plugins/power-manager-plugin")
            Row { XfButton(tr("Battery", "Pil")) { go(c, Intent.ACTION_POWER_USAGE_SUMMARY) }; XfButton(tr("Battery Saver", "Pil Tasarrufu")) { go(c, "android.settings.BATTERY_SAVER_SETTINGS") } }
        }
        "accessibility" -> Row { XfButton(tr("Accessibility", "Erişilebilirlik")) { go(c, Settings.ACTION_ACCESSIBILITY_SETTINGS) }; XfButton(tr("Mouse", "Fare")) { DesktopWindows.open("page:pointer", tr("Mouse and Touchpad", "Fare ve dokunmatik yüzey")) } }
        "mime" -> Row { XfButton(tr("Default apps", "Öntanımlı uygulamalar")) { go(c, "android.settings.MANAGE_DEFAULT_APPS_SETTINGS") }; XfButton(tr("Home app", "Ana ekran")) { go(c, Settings.ACTION_HOME_SETTINGS) } }
        "session" -> {
            XfTabs(listOf(tr("General", "Genel"), tr("Application Autostart", "Uygulama Otomatik Başlatma")), tab) { tab = it }
            if (tab == 0) old("session") else AUTOSTART.forEach { (k, n, d) -> XfCheck(tr(n.first, n.second), LauncherPrefs.lxOn(k, d)) { LauncherPrefs.setLx(c, k, it) } }
        }
        "mousepad", "thunar" -> {
            val ed = id.endsWith("mousepad")
            if (!ed) { XfCheck(tr("Show hidden files", "Gizli dosyaları göster"), com.umutk.pulse.features.FilesPrefs.hidden) { com.umutk.pulse.features.FilesPrefs.hidden = it; com.umutk.pulse.features.FilesPrefs.save(c) } }
            Row { XfButton(if (ed) tr("Open Mousepad", "Mousepad'i aç") else tr("Open Thunar", "Thunar'ı aç")) { openDesktopItem(c, if (ed) "pulse:x:linux:edit" else "pulse:x:page:filestabs", "kali") } }
        }
        "editor" -> XfEditor(c)
    }
}

private val AUTOSTART = listOf(Triple("bird.on", "Desktop bird" to "Masaüstü kuşu", false), Triple("buddy.on", "Desktop assistant" to "Masaüstü asistanı", false), Triple("sky.sat", "Satellites" to "Uydular", false), Triple("matrix", "Matrix rain" to "Matrix yağmuru", false))

/** The title bar's buttons and their order, as xfwm4 writes it: what stands left of "|" is left of the title. */
@Composable
private fun ButtonLayout(c: Context) {
    XfHead(tr("Button layout", "Düğme düzeni"))
    val p = "xfwm4/general/button_layout"; val now = KaliConf.str(p)
    fun put(l: String, r: String) = KaliConf.set(c, p, "$l|$r")
    val l = now.substringBefore('|'); val r = now.substringAfter('|', "")
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(KaliConf.title).border(1.dp, xfLine(), RoundedCornerShape(4.dp)).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        KaliTitleButtons(l, null) {}; Text(tr("Title", "Başlık"), color = KaliConf.titleInk, fontSize = 13.sp, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center); KaliTitleButtons(r, null) {} }
    XfCombo(tr("Layout", "Düzen"), now, (listOf("O|HMC", "O|SHMC", "OT|SHMC", "CMH|O", "CHM|", "|HMC", "|C", now)).distinct().map { it to it }) { KaliConf.set(c, p, it) }
    listOf('O' to tr("Menu", "Menü"), 'T' to tr("Stick", "Yapıştır"), 'S' to tr("Shade", "Topla"), 'H' to tr("Hide", "Gizle"), 'M' to tr("Maximize", "Büyüt"), 'C' to tr("Close", "Kapat")).forEach { (k, n) ->
        XfCheck(n, k in now) { v -> if (!v) put(l.replace(k.toString(), ""), r.replace(k.toString(), "")) else if (k == 'O' || k == 'T') put(l + k, r) else put(l, (r + k).toList().sortedBy { "SHMC".indexOf(it) }.joinToString("")) } }
}

private val WM_KEYS = listOf("Alt+F4" to "Close window", "Alt+F9" to "Hide window", "Alt+F10" to "Maximize window", "Alt+Tab" to "Cycle windows", "Ctrl+Alt+D" to "Show desktop", "Alt+Insert" to "Add workspace", "Alt+Delete" to "Delete last workspace",
    "Ctrl+Alt+←" to "Left workspace", "Ctrl+Alt+→" to "Right workspace", "Ctrl+Alt+Shift+←" to "Move window to left workspace", "Ctrl+Alt+Shift+→" to "Move window to right workspace", "Ctrl+Alt+Home" to "Move window to previous workspace",
    "Ctrl+Alt+End" to "Move window to next workspace", "Ctrl+Alt+1 … 8" to "Workspace 1 … 8", "Ctrl+F1 … F8" to "Workspace 1 … 8")
private val APP_KEYS = listOf("Super" to "xfce4-popup-whiskermenu", "Alt+F1" to "xfce4-popup-whiskermenu --pointer", "Alt+F2" to "xfrun4", "Super+R" to "xfrun4", "Ctrl+Alt+T" to "exo-open --launch TerminalEmulator", "Super+T" to "exo-open --launch TerminalEmulator",
    "Ctrl+Alt+F" to "exo-open --launch FileManager", "Super+E" to "exo-open --launch FileManager", "Super+F" to "exo-open --launch FileManager", "Super+W" to "exo-open --launch WebBrowser", "Ctrl+Alt+L" to "xflock4", "Super+L" to "xflock4",
    "Ctrl+Alt+Delete" to "xfce4-session-logout", "Ctrl+Shift+Escape" to "xfce4-taskmanager")
@Composable
private fun XfKeys(keys: List<Pair<String, String>>) = keys.forEachIndexed { i, (k, what) ->
    Row(Modifier.fillMaxWidth().background(if (i % 2 == 0) xfWell() else Color.Transparent).padding(horizontal = 8.dp, vertical = 7.dp)) {
        Text(what, color = xfInk(), fontSize = 13.sp, modifier = Modifier.weight(1f)); Text(k, color = xfDim(), fontSize = 13.sp) } }

/** Xfconf's editor: the channels, and every property with its type and value; a changed one is bold and can be reset. */
@Composable
private fun XfEditor(c: Context) {
    val channels = remember { KaliConf.ALL.map { it.path.substringBefore('/') }.distinct() }
    var ch by remember { mutableStateOf(channels.first()) }; var edit by remember { mutableStateOf("") }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) { channels.forEach { n -> XfButton(n, n == ch) { ch = n; edit = "" } } }
    Spacer(Modifier.height(6.dp))
    KaliConf.ALL.filter { it.path.startsWith("$ch/") }.forEachIndexed { i, p ->
        val v = KaliConf.str(p.path); val ch2 = KaliConf.changed(p.path)
        Column(Modifier.fillMaxWidth().background(if (edit == p.path) xfButton() else if (i % 2 == 0) xfWell() else Color.Transparent).clickable { if (p.bool) KaliConf.set(c, p.path, v != "true") else edit = if (edit == p.path) "" else p.path }.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("/" + p.path.substringAfter('/'), color = xfInk(), fontSize = 12.sp, fontWeight = if (ch2) FontWeight.Bold else FontWeight.Normal)
                    Text((if (p.bool) "Boolean" else if (p.int) "Integer" else "String") + "   " + if (p.bool) v.uppercase() else v, color = xfDim(), fontSize = 12.sp) }
                if (ch2) Box(Modifier.size(30.dp).clickable { KaliConf.reset(c, p.path) }, contentAlignment = Alignment.Center) { PIcon("undo", xfDim(), 15.dp) }
            }
            if (edit == p.path) XfEntry(v) { KaliConf.set(c, p.path, it) }
        }
    }
}

/** The buttons of [side] of the title bar, in their order: O menu, T stick, S shade, H hide, M maximise, C close. */
@Composable
internal fun KaliTitleButtons(side: String, menu: (@Composable () -> Unit)?, on: (Char) -> Unit) {
    side.forEach { k -> if (k == 'O') { if (menu != null) menu() else Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) { KaliPicture("panel-menu.png", 15.dp) {} } }
        else KaliXfwmButton(when (k) { 'T' -> "stick"; 'S' -> "shade"; 'H' -> "hide"; 'M' -> "maximize"; 'C' -> "close"; else -> return@forEach }) { on(k) } }
}
