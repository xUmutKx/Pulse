package com.umutk.pulse.extras.launcher

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr

/** One row of Kali's Whisker favourites: a Pulse page, or one of the Kali & OffSec links (opened in the browser). */
private class WhiskerFav(val key: String, val en: String, val trName: String, val go: (android.content.Context) -> Unit)

/** A web page of the menu: in the desktop's own browser window (Firefox ESR on Kali), as on the real desktop. */
private fun web(url: String): (android.content.Context) -> Unit = { ctx -> openWebWindow(ctx, url) }

/** Kali's favourites, in the order of its whiskermenu defaults.rc. */
private val KALI_FAVS = listOf(
    WhiskerFav("terminal", "Terminal Emulator", "Uçbirim Öykünücüsü") { openDesktopItem(it, "pulse:x:page:terminal", "kali") },
    WhiskerFav("terminal", "Root Terminal Emulator", "Root Uçbirim Öykünücüsü") { com.umutk.pulse.features.TermSession.asRoot = true; openDesktopItem(it, "pulse:x:page:terminal", "kali") },
    WhiskerFav("filemanager", "File Manager", "Dosya Yöneticisi") { openDesktopItem(it, "pulse:x:page:filestabs", "kali") },
    WhiskerFav("editor", "Text Editor", "Metin Düzenleyici") { openDesktopItem(it, "pulse:x:linux:edit", "kali") },
    WhiskerFav("packages", "Linux Programs", "Linux Programları") { openDesktopItem(it, "pulse:x:linux:apps", "kali") },
    WhiskerFav("browser", "Web Browser", "Web Tarayıcısı", web("https://www.kali.org/")),
    WhiskerFav("@menu/kali-offsec-links", "Kali Linux", "Kali Linux", web("https://www.kali.org/")),
    WhiskerFav("@menu/kali-offsec-links", "Kali Tools", "Kali Araçları", web("https://www.kali.org/tools/")),
    WhiskerFav("@menu/kali-offsec-links", "Kali Docs", "Kali Belgeleri", web("https://www.kali.org/docs/")),
    WhiskerFav("@menu/kali-offsec-links", "Kali Bugs", "Kali Hataları", web("https://bugs.kali.org/")),
    WhiskerFav("@menu/kali-offsec-links", "OffSec Training", "OffSec Eğitimi", web("https://www.offsec.com/")),
    WhiskerFav("@menu/kali-offsec-links", "Exploit Database", "Exploit Veritabanı", web("https://www.exploit-db.com/")),
    WhiskerFav("@menu/kali-offsec-links", "VulnHub", "VulnHub", web("https://www.vulnhub.com/")),
)

/** The usual favourites of an Xfce Whisker menu, opening in [d]'s desktop, with the distribution's own web site in the browser. */
private fun xfceFavs(d: Distro): List<WhiskerFav> {
    val site = when (d) { Distro.DEBIAN -> "https://www.debian.org/"; Distro.UBUNTU -> "https://ubuntu.com/"; Distro.MINT -> "https://linuxmint.com/"; else -> "https://www.kali.org/" }
    return listOf(
        WhiskerFav("terminal", "Terminal Emulator", "Uçbirim Öykünücüsü") { openDesktopItem(it, "pulse:x:page:terminal", d.id) },
        WhiskerFav("terminal", "Root Terminal Emulator", "Root Uçbirim Öykünücüsü") { com.umutk.pulse.features.TermSession.asRoot = true; openDesktopItem(it, "pulse:x:page:terminal", d.id) },
        WhiskerFav("filemanager", "File Manager", "Dosya Yöneticisi") { openDesktopItem(it, "pulse:x:page:filestabs", d.id) },
        WhiskerFav("editor", "Text Editor", "Metin Düzenleyici") { openDesktopItem(it, "pulse:x:linux:edit", d.id) },
        WhiskerFav("packages", "Linux Programs", "Linux Programları") { openDesktopItem(it, "pulse:x:linux:apps", d.id) },
        WhiskerFav("browser", "Web Browser", "Web Tarayıcısı", web(site)),
    )
}

@Composable
internal fun WhiskerPicture(key: String, size: Dp, d: Distro) {
    if (key.startsWith("@")) KaliPicture(key.removePrefix("@") + ".png", size) { PIcon("apps", d.text, size * .8f) }
    else if (FlatRemix.bitmap(LocalContext.current, key) != null) FlatRemixIcon(key, size) else PIcon("apps", d.text, size * .8f)
}

/**
 * Kali's Whisker menu, laid out as its defaults.rc sets it: the search at the top, the apps on the left, the categories with their pictures on the
 * right (switched by hovering, as hover-switch-category is on), the user at the foot with Settings Manager and Log Out.
 */
@Composable
internal fun KaliWhiskerMenu(state: LauncherState, onClose: () -> Unit, modifier: Modifier, panelH: Dp, d: Distro = Distro.KALI, panelFoot: Dp = 0.dp) {
    fun conf(k: String, def: Int) = if (d == Distro.KALI) KaliConf.int(KaliConf.whisker(k)) else def
    val ctx = LocalContext.current
    val kali = d == Distro.KALI
    // the other distributions' Xfce: the same menu with the usual favourites, their own web site and no Kali links or tools
    val favs = remember(d) { if (kali) KALI_FAVS else xfceFavs(d) }
    var q by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("fav") }
    val groups = remember(state.apps) { groupedApps(state.apps) }
    // a menu inside one of Kali's numbered menus
    var shelf by remember(cat) { mutableStateOf("") }
    val found = remember(q, kali) { if (kali) KaliBook.find(ctx, q) else emptyList() }
    val bg = if (kali) KaliArt.title else d.panel.copy(alpha = 1f); val sel = d.accent; val line = if (kali) xfLine() else Color(0xFF2F323D)
    val iconDp = conf("item-icon-size", 28).coerceIn(16, 48).dp; val catsRight = !kali || KaliConf.on(KaliConf.whisker("position-categories-alternate")); val notes = kali && KaliConf.on(KaliConf.whisker("launcher-show-description"))
    Box(modifier.fillMaxSize().clickable(onClick = onClose).statusBarsPadding().navigationBarsPadding().padding(top = panelH, bottom = panelFoot), contentAlignment = if (panelFoot > 0.dp) Alignment.BottomStart else Alignment.TopStart) {
        Column(Modifier.padding(start = 2.dp).widthIn(max = conf("menu-width", 570).coerceIn(280, 1200).dp).fillMaxWidth(.97f).then(if (kali) Modifier.heightIn(max = conf("menu-height", 700).coerceIn(240, 1600).dp).fillMaxHeight(.97f) else Modifier.fillMaxHeight(.86f)).background(bg.copy(alpha = conf("menu-opacity", 100).coerceIn(30, 100) / 100f)).border(1.dp, line).clickable(enabled = false) {}) {
            // the search
            Row(Modifier.padding(8.dp).fillMaxWidth().clip(RoundedCornerShape(3.dp)).background(if (kali) xfWell() else Color(0xFF1A1C23)).border(1.dp, if (q.isEmpty()) line else sel, RoundedCornerShape(3.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("search", d.sub, 15.dp)
                Box(Modifier.padding(start = 8.dp).weight(1f)) {
                    if (q.isEmpty()) Text(tr("Search Action", "Ara"), color = d.sub, fontSize = 13.sp)
                    BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = d.text, fontSize = 13.sp), cursorBrush = SolidColor(sel), modifier = Modifier.fillMaxWidth(),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = {
                            state.apps.firstOrNull { it.label.contains(q.trim(), true) }?.let { state.open(it); onClose() }
                        }),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done, autoCorrect = false))
                }
            }
            Row(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                @Composable fun Item(pic: @Composable () -> Unit, label: String, note: String = "", onClick: () -> Unit) {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        pic()
                        Column(Modifier.padding(start = 10.dp)) {
                            Text(label, color = d.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (notes && note.isNotEmpty()) Text(note, color = d.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                val appsPart: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                LazyColumn(Modifier.weight(1f).fillMaxHeight()) {
                    when {
                        q.isNotBlank() -> {
                            items(state.apps.filter { !it.pkg.startsWith("pulse:x:win:fun:") && it.label.contains(q.trim(), true) }, key = { it.pkg }) { app ->
                                Item({ LaunchAppPicture(app, iconDp, d.accent, Color.White) }, app.label) { state.open(app); onClose() }
                            }
                            items(found) { t -> Item({ KaliEntryPicture(t, "usual-applications", iconDp, d) }, t.name, t.note) { onClose(); KaliBook.open(ctx, t) } }
                        }
                        cat == "fav" -> {
                            items(favs) { f -> Item({ WhiskerPicture(f.key, iconDp, d) }, tr(f.en, f.trName)) { onClose(); f.go(ctx) } }
                            items(state.dock, key = { "dock:" + it.pkg }) { app -> Item({ LaunchAppPicture(app, iconDp, d.accent, Color.White) }, app.label) { state.open(app); onClose() } }
                        }
                        cat.startsWith("k:") -> {
                            val top = cat.removePrefix("k:")
                            if (shelf.isEmpty()) items(KaliBook.inside(ctx, top), key = { "s:" + it.id }) { g -> Item({ WhiskerPicture("@menu/$top", iconDp, d) }, g.label + "  ›") { shelf = g.id } }
                            else item(key = "back") { Item({ PIcon("back", d.text, 18.dp) }, KaliBook.shelves(ctx).firstOrNull { it.id == shelf && it.top == top }?.label.orEmpty()) { shelf = "" } }
                            items(KaliBook.of(ctx, shelf.ifEmpty { top }), key = { "t:" + it.name + it.cmd }) { t -> Item({ KaliEntryPicture(t, top, iconDp, d) }, t.name, t.note) { onClose(); KaliBook.open(ctx, t) } }
                        }
                        cat == "links" -> items(KALI_FAVS.drop(5)) { f -> Item({ WhiskerPicture(f.key, iconDp, d) }, tr(f.en, f.trName)) { onClose(); f.go(ctx) } }
                        cat == "all" -> items(state.apps.filter { !it.pkg.startsWith("pulse:x:win:fun:") }, key = { it.pkg }) { app ->
                            Item({ LaunchAppPicture(app, iconDp, d.accent, Color.White) }, app.label) { state.open(app); onClose() }
                        }
                        else -> items(groups.firstOrNull { it.first.name == cat }?.second.orEmpty(), key = { it.pkg }) { app ->
                            Item({ LaunchAppPicture(app, iconDp, d.accent, Color.White) }, app.label) { state.open(app); onClose() }
                        }
                    }
                }
                }
                val catsPart: @Composable () -> Unit = {
                // the categories, on the right (position-categories-alternate)
                LazyColumn(Modifier.width(170.dp).fillMaxHeight()) {
                    val rows = listOf(Triple("fav", "@menu/usual-applications", tr("Favorites", "Sık Kullanılanlar")), Triple("all", "@menu/usual-applications", tr("All Applications", "Tüm Uygulamalar"))) +
                        (if (kali) listOf(Triple("tools", "kali", tr("Kali Tools", "Kali Araçları"))) + KaliBook.tops(ctx).map { Triple("k:" + it.id, "@menu/" + it.id, it.label) } else emptyList()) +
                        groups.map { Triple(it.first.name, FlatRemix.groupKey(it.first), tr(it.first.en, it.first.tr)) } +
                        (if (kali) listOf(Triple("links", "@menu/kali-offsec-links", "Kali & OffSec Links")) else emptyList())
                    items(rows) { (k, pic, label) ->
                        val on = k == cat && q.isBlank()
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).background(if (on) sel else Color.Transparent)
                            .clickable { if (k == "tools") { onClose(); openDesktopItem(ctx, "pulse:x:linux:kali", "kali") } else { cat = k; q = "" } }
                            .padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            WhiskerPicture(pic, 20.dp, d)
                            Text(label, color = if (on) Color.White else d.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
                }
                if (catsRight) appsPart() else catsPart()
                Box(Modifier.padding(horizontal = 6.dp).width(1.dp).fillMaxHeight().background(line))
                if (catsRight) catsPart() else appsPart()
            }
            // the user at the foot (position-profile-alternate), with Settings Manager and Log Out
            Box(Modifier.fillMaxWidth().height(1.dp).background(line))
            Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(32.dp).clip(CircleShape), contentAlignment = Alignment.Center) { LinuxUser.Avatar(32.dp) }
                Text(LinuxUser.name(if (kali) "kali" else ""), color = d.text, fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp).weight(1f))
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(3.dp)).clickable { onClose(); openLinuxSettings(ctx, d.id) }, contentAlignment = Alignment.Center) { DockPictureOrIcon("settings", "settings", d) }
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(3.dp)).clickable { onClose(); LinuxLogout.open = true }, contentAlignment = Alignment.Center) { KaliPicture("panel/system-log-out.png", 20.dp) { PIcon("power", d.text, 18.dp) } }
            }
        }
    }
}

@Composable
private fun DockPictureOrIcon(key: String, fb: String, d: Distro) {
    if (FlatRemix.bitmap(LocalContext.current, key) != null) FlatRemixIcon(key, 20.dp) else PIcon(fb, d.text, 18.dp)
}
