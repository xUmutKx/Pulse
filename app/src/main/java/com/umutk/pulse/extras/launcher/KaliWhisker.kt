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

private fun web(url: String): (android.content.Context) -> Unit = { ctx -> runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

/** Kali's favourites, in the order of its whiskermenu defaults.rc. */
private val KALI_FAVS = listOf(
    WhiskerFav("terminal", "Terminal Emulator", "Uçbirim Öykünücüsü") { openDesktopItem(it, "pulse:x:page:terminal", "kali") },
    WhiskerFav("terminal", "Root Terminal Emulator", "Root Uçbirim Öykünücüsü") { com.umutk.pulse.features.TermSession.asRoot = true; openDesktopItem(it, "pulse:x:page:terminal", "kali") },
    WhiskerFav("filemanager", "File Manager", "Dosya Yöneticisi") { openDesktopItem(it, "pulse:x:page:filestabs", "kali") },
    WhiskerFav("editor", "Text Editor", "Metin Düzenleyici") { openDesktopItem(it, "pulse:x:win:notepad", "kali") },
    WhiskerFav("browser", "Web Browser", "Web Tarayıcısı", web("https://www.kali.org/")),
    WhiskerFav("@menu/kali-offsec-links", "Kali Linux", "Kali Linux", web("https://www.kali.org/")),
    WhiskerFav("@menu/kali-offsec-links", "Kali Tools", "Kali Araçları", web("https://www.kali.org/tools/")),
    WhiskerFav("@menu/kali-offsec-links", "Kali Docs", "Kali Belgeleri", web("https://www.kali.org/docs/")),
    WhiskerFav("@menu/kali-offsec-links", "Kali Bugs", "Kali Hataları", web("https://bugs.kali.org/")),
    WhiskerFav("@menu/kali-offsec-links", "OffSec Training", "OffSec Eğitimi", web("https://www.offsec.com/")),
    WhiskerFav("@menu/kali-offsec-links", "Exploit Database", "Exploit Veritabanı", web("https://www.exploit-db.com/")),
    WhiskerFav("@menu/kali-offsec-links", "VulnHub", "VulnHub", web("https://www.vulnhub.com/")),
)

@Composable
private fun WhiskerPicture(key: String, size: Dp, d: Distro) {
    if (key.startsWith("@")) KaliPicture(key.removePrefix("@") + ".png", size) { PIcon("apps", d.text, size * .8f) }
    else if (FlatRemix.bitmap(LocalContext.current, key) != null) FlatRemixIcon(key, size) else PIcon("apps", d.text, size * .8f)
}

/**
 * Kali's Whisker menu, laid out as its defaults.rc sets it: the search at the top, the apps on the left, the categories with their pictures on the
 * right (switched by hovering, as hover-switch-category is on), the user at the foot with Settings Manager and Log Out.
 */
@Composable
internal fun KaliWhiskerMenu(state: LauncherState, onClose: () -> Unit, modifier: Modifier, panelH: Dp) {
    val ctx = LocalContext.current
    val d = Distro.KALI
    var q by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("fav") }
    val groups = remember(state.apps) { groupedApps(state.apps) }
    val bg = KaliArt.title; val sel = Color(0xFF367BF0); val line = Color(0xFF2F323D)
    Box(modifier.fillMaxSize().clickable(onClick = onClose).statusBarsPadding().navigationBarsPadding().padding(top = panelH), contentAlignment = Alignment.TopStart) {
        Column(Modifier.padding(start = 2.dp).widthIn(max = 570.dp).fillMaxWidth(.97f).fillMaxHeight(.86f).background(bg).border(1.dp, line).clickable(enabled = false) {}) {
            // the search
            Row(Modifier.padding(8.dp).fillMaxWidth().clip(RoundedCornerShape(3.dp)).background(Color(0xFF1A1C23)).border(1.dp, if (q.isEmpty()) line else sel, RoundedCornerShape(3.dp))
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
                @Composable fun Item(pic: @Composable () -> Unit, label: String, onClick: () -> Unit) {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        pic()
                        Text(label, color = d.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp))
                    }
                }
                LazyColumn(Modifier.weight(1f).fillMaxHeight()) {
                    when {
                        q.isNotBlank() -> items(state.apps.filter { !it.pkg.startsWith("pulse:x:win:fun:") && it.label.contains(q.trim(), true) }, key = { it.pkg }) { app ->
                            Item({ LaunchAppPicture(app, 28.dp, d.accent, Color.White) }, app.label) { state.open(app); onClose() }
                        }
                        cat == "fav" -> {
                            items(KALI_FAVS) { f -> Item({ WhiskerPicture(f.key, 28.dp, d) }, tr(f.en, f.trName)) { onClose(); f.go(ctx) } }
                            items(state.dock, key = { "dock:" + it.pkg }) { app -> Item({ LaunchAppPicture(app, 28.dp, d.accent, Color.White) }, app.label) { state.open(app); onClose() } }
                        }
                        cat == "links" -> items(KALI_FAVS.drop(5)) { f -> Item({ WhiskerPicture(f.key, 28.dp, d) }, tr(f.en, f.trName)) { onClose(); f.go(ctx) } }
                        cat == "all" -> items(state.apps.filter { !it.pkg.startsWith("pulse:x:win:fun:") }, key = { it.pkg }) { app ->
                            Item({ LaunchAppPicture(app, 28.dp, d.accent, Color.White) }, app.label) { state.open(app); onClose() }
                        }
                        else -> items(groups.firstOrNull { it.first.name == cat }?.second.orEmpty(), key = { it.pkg }) { app ->
                            Item({ LaunchAppPicture(app, 28.dp, d.accent, Color.White) }, app.label) { state.open(app); onClose() }
                        }
                    }
                }
                Box(Modifier.padding(horizontal = 6.dp).width(1.dp).fillMaxHeight().background(line))
                // the categories, on the right (position-categories-alternate)
                LazyColumn(Modifier.width(170.dp).fillMaxHeight()) {
                    val rows = listOf(Triple("fav", "@menu/usual-applications", tr("Favorites", "Sık Kullanılanlar")), Triple("all", "@menu/usual-applications", tr("All Applications", "Tüm Uygulamalar"))) +
                        Triple("tools", "kali", tr("Kali Tools", "Kali Araçları")) +
                        groups.map { Triple(it.first.name, FlatRemix.groupKey(it.first), tr(it.first.en, it.first.tr)) } +
                        Triple("links", "@menu/kali-offsec-links", "Kali & OffSec Links")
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
            // the user at the foot (position-profile-alternate), with Settings Manager and Log Out
            Box(Modifier.fillMaxWidth().height(1.dp).background(line))
            Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(32.dp).clip(CircleShape), contentAlignment = Alignment.Center) { FlatRemixIcon("person", 32.dp) }
                Text("kali", color = d.text, fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp).weight(1f))
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(3.dp)).clickable { onClose(); openLinuxSettings(ctx, "kali") }, contentAlignment = Alignment.Center) { DockPictureOrIcon("settings", "settings", d) }
                PowerClick(onDone = onClose, modifier = Modifier.size(34.dp)) { KaliPicture("panel/system-log-out.png", 20.dp) { PIcon("power", d.text, 18.dp) } }
            }
        }
    }
}

@Composable
private fun DockPictureOrIcon(key: String, fb: String, d: Distro) {
    if (FlatRemix.bitmap(LocalContext.current, key) != null) FlatRemixIcon(key, 20.dp) else PIcon(fb, d.text, 18.dp)
}
