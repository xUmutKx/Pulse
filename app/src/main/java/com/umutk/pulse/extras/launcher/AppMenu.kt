package com.umutk.pulse.extras.launcher

import androidx.compose.material.icons.filled.*
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.PIcon
import com.umutk.pulse.extras.gamehub.FluentIcon
import com.umutk.pulse.tr

/** One thing the menu of an app can do. [quick] ones also go in the row of icons at the top of the Windows 11 menu. */
class MenuAct(val key: String, val en: String, val trName: String, val icon: String, val quick: Boolean = false, val danger: Boolean = false, val defOff: Boolean = false)

/** An action switched on: the usual ones unless turned off, the [MenuAct.defOff] ones only once turned on ("+key" is kept with the switched-off keys). */
fun menuActOn(a: MenuAct): Boolean = if (a.defOff) "+${a.key}" in LauncherPrefs.menuOff else a.key !in LauncherPrefs.menuOff
fun setMenuActOn(a: MenuAct, on: Boolean) {
    LauncherPrefs.menuOff = if (a.defOff) (if (on) LauncherPrefs.menuOff + "+${a.key}" else LauncherPrefs.menuOff - "+${a.key}")
        else (if (on) LauncherPrefs.menuOff - a.key else LauncherPrefs.menuOff + a.key)
}

/** The app's own extra rows (a name and a link, an "intent:" address or "package/activity"), shared with the Supernova launcher's Edit sheet. */
internal object ExtraActs {
    private fun sp(c: Context) = c.getSharedPreferences("pulse_app_actions", Context.MODE_PRIVATE)
    fun of(c: Context, pkg: String): List<Pair<String, String>> = runCatching {
        val a = org.json.JSONArray(sp(c).getString(pkg, "[]"))
        List(a.length()) { a.getJSONObject(it).let { o -> o.optString("n") to o.optString("t") } }.filter { it.second.isNotBlank() }
    }.getOrDefault(emptyList())
    fun set(c: Context, pkg: String, l: List<Pair<String, String>>) {
        val a = org.json.JSONArray(); l.filter { it.second.isNotBlank() }.forEach { a.put(org.json.JSONObject().put("n", it.first).put("t", it.second)) }
        sp(c).edit().apply { if (a.length() == 0) remove(pkg) else putString(pkg, a.toString()) }.apply()
    }
    fun run(c: Context, target: String) {
        val t = target.trim()
        // an app's own shortcut picked in the Supernova editor: "shortcut:pkg|id@serial"
        if (t.startsWith("shortcut:")) {
            runCatching {
                val b = t.removePrefix("shortcut:"); val serial = b.substringAfterLast('@', "").toLongOrNull()
                val user = serial?.let { c.getSystemService(android.os.UserManager::class.java).getUserForSerialNumber(it) } ?: android.os.Process.myUserHandle()
                c.getSystemService(android.content.pm.LauncherApps::class.java).startShortcut(b.substringBefore('|'), b.substringAfter('|').substringBefore('@'), null, null, user)
            }
            return
        }
        val i = runCatching {
            when {
                t.startsWith("intent:") || t.startsWith("#Intent") -> Intent.parseUri(t, Intent.URI_INTENT_SCHEME)
                t.contains("://") || Regex("^[a-z]+:[^/]").containsMatchIn(t) -> Intent(Intent.ACTION_VIEW, Uri.parse(t))
                t.contains('/') -> android.content.ComponentName.unflattenFromString(t)?.let { Intent().setComponent(it) }
                else -> null
            }
        }.getOrNull() ?: return
        runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
    var editing by mutableStateOf<String?>(null)
}

/** The editor of an app's extra rows, drawn by the look. */
@Composable
fun ExtraActsDialog() {
    val pkg = ExtraActs.editing ?: return
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val w = LocalWindowLook.current
    val rows = remember(pkg) { androidx.compose.runtime.mutableStateListOf<Pair<String, String>>().apply { addAll(ExtraActs.of(ctx, pkg)); add("" to "") } }
    com.umutk.pulse.WinAlert({ ExtraActs.editing = null }, title = { Text(tr("Extra actions", "Ek eylemler")) },
        confirmButton = { Text(tr("OK", "Tamam"), Modifier.clickable { ExtraActs.set(ctx, pkg, rows.toList()); ExtraActs.editing = null }) },
        dismissButton = { Text(tr("Cancel", "İptal"), Modifier.clickable { ExtraActs.editing = null }) },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                rows.forEachIndexed { i, (n, t) ->
                    com.umutk.pulse.PField(n, { v -> rows[i] = v to rows[i].second }, tr("Name", "Ad"))
                    com.umutk.pulse.PField(t, { v -> rows[i] = rows[i].first to v; if (i == rows.lastIndex && v.isNotBlank()) rows.add("" to "") }, tr("Link, intent: or package/activity", "Bağlantı, intent: ya da paket/etkinlik"))
                    Spacer(Modifier.height(8.dp))
                }
            }
        })
}

/** Every action of the menu, in the default order. The order and the switches are the user's (Settings > Context menu, and the menu's own "Customize"). */
val MENU_ACTS = listOf(
    MenuAct("open", "Open", "Aç", "open", quick = true),
    MenuAct("window", "Open as window", "Pencere olarak aç", "open"),
    MenuAct("snap", "Snap layouts", "Ekran düzenleri", "gridView"),
    MenuAct("pin", "Pin to dock", "Dock'a sabitle", "pin", quick = true),
    MenuAct("rename", "Rename", "Yeniden adlandır", "rename", quick = true),
    MenuAct("share", "Share", "Paylaş", "share", quick = true),
    MenuAct("cut", "Cut", "Kes", "cut"),
    MenuAct("copy", "Copy", "Kopyala", "copy"),
    MenuAct("paste", "Paste", "Yapıştır", "paste"),
    MenuAct("convert", "Convert", "Dönüştür", "convert"),
    MenuAct("uninstall", "Uninstall", "Kaldır", "trash", danger = true),
    MenuAct("info", "App info", "Uygulama bilgisi", "info"),
    MenuAct("desk", "Pin to desktop", "Masaüstüne sabitle", "pin"),
    MenuAct("icon", "Change icon", "Simgeyi değiştir", "image"),
    MenuAct("iconreset", "Reset icon", "Simgeyi sıfırla", "history"),
    MenuAct("removehome", "Remove from home", "Ana ekrandan kaldır", "trash", quick = true),
    MenuAct("folder", "Add to folder", "Klasöre ekle", "folder"),
    MenuAct("copypkg", "Copy package name", "Paket adını kopyala", "copy"),
    MenuAct("store", "Open in Play Store", "Play Store'da aç", "globe"),
    MenuAct("stop", "Force stop", "Durmaya zorla", "forceStop"),
    MenuAct("extract", "Extract APK", "APK çıkar", "apkPackage"),
    MenuAct("actions", "Extra actions", "Ek eylemler", "edit", defOff = true),
    MenuAct("props", "Properties", "Özellikler", "properties"),
)

/** The actions in the user's order, with the switched-off ones left out; an action added by a later version joins at its default place. */
fun orderedMenuActs(includeOff: Boolean = false): List<MenuAct> {
    val order = LauncherPrefs.menuOrder
    val sorted = MENU_ACTS.sortedBy { a -> order.indexOf(a.key).let { if (it < 0) 1000 + MENU_ACTS.indexOf(a) else it } }
    return if (includeOff) sorted else sorted.filter { menuActOn(it) }
}

/** True for the icon sets that are Fluent (the Windows 11 and 10 menus); the other looks draw the look's own icons. */
@Composable
private fun MenuGlyph(key: String, tint: Color, size: androidx.compose.ui.unit.Dp, fluent: Boolean) {
    if (fluent) FluentIcon(key, tint, size) else PIcon(key, tint, size)
}

/** Pulse's own App info page of [pkg]. */
internal fun openAppPage(ctx: Context, pkg: String) {
    runCatching { ctx.startActivity(Intent(ctx, com.umutk.pulse.ExtraToolActivity::class.java).putExtra("route", "app:$pkg").putExtra("look", "material").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun runAct(ctx: Context, a: MenuAct, app: LaunchApp, auto: List<String>, dismiss: () -> Unit, winLook: Boolean = true) {
    val pkg = app.pkg
    fun open(i: Intent) { runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    when (a.key) {
        "open" -> ctx.packageManager.getLaunchIntentForPackage(pkg)?.let { if (!com.umutk.pulse.applock.AppLockGate.start(ctx, pkg, it)) open(it) }
        // a window in the middle of the screen (the phone's freeform windows; Pulse turns them on in Settings > Windows when it has the power)
        "window" -> ctx.packageManager.getLaunchIntentForPackage(pkg)?.let { startApp(ctx, it, true); LauncherPrefs.touch(ctx, pkg) }
        // the snap layouts panel for this app: a part of the screen for it, then what goes beside it
        "snap" -> WinSnap.openForApp(app)
        "pin" -> togglePin(ctx, pkg, auto)
        "rename", "props" -> { PropState.app = app; PropState.tab = 0 }
        "share" -> open(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${app.label}: https://play.google.com/store/apps/details?id=$pkg"), null))
        "uninstall" -> com.umutk.pulse.features.AppUninstall.run(ctx, pkg) { ok -> if (ok) DeskPins.forget(ctx, pkg) }
        // the app's information page is Pulse's own (Properties); the phone's page is one tap from there
        // the Windows desktops keep their Properties window; the other homes (Supernova, One UI …) open Pulse's own App info page, in Material
        "info" -> if (winLook) { PropState.app = app; PropState.tab = 0 }
            else openAppPage(ctx, pkg)
        "desk" -> {
            DeskPins.put(ctx, pkg, !DeskPins.has(pkg))
        }
        "icon" -> AppIcons.pick = app
        "iconreset" -> AppIcons.clear(ctx, pkg)
        "removehome" -> {
            LauncherPrefs.dock = LauncherPrefs.dock - pkg
            LauncherPrefs.links = LauncherPrefs.links.filterNot { link -> link == "app:$pkg" }
            LauncherPrefs.homeHidden = LauncherPrefs.homeHidden + pkg
            LauncherPrefs.folders = LauncherPrefs.folders.mapValues { (_, value) ->
                val name = value.substringBefore('|')
                val members = value.substringAfter('|', "").split(',').filter { it.isNotBlank() && it != pkg }
                name + "|" + members.joinToString(",")
            }.filterValues { it.substringAfter('|', "").isNotEmpty() }
            LauncherPrefs.save(ctx)
        }
        "folder" -> FolderUi.pick = app
        "copypkg" -> { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("package", pkg)); android.widget.Toast.makeText(ctx, pkg, android.widget.Toast.LENGTH_SHORT).show() }
        "store" -> open(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")))
        "stop" -> Thread { com.umutk.pulse.extras.blackout.Privilege.run("am force-stop $pkg") }.start()
        // a file or a folder of the desktop: cut and copy fill the clipboard the file windows share, paste (on a folder) puts it in
        "cut" -> { FileClip.files = listOf(java.io.File(pkg.removePrefix("file:"))); FileClip.cut = true }
        "copy" -> { FileClip.files = listOf(java.io.File(pkg.removePrefix("file:"))); FileClip.cut = false }
        "paste" -> { val d = java.io.File(pkg.removePrefix("file:")); pasteInto(d); android.widget.Toast.makeText(ctx, d.name, android.widget.Toast.LENGTH_SHORT).show() }
        "convert" -> com.umutk.pulse.extras.convert.ConvertActivity.open(ctx, listOf(java.io.File(pkg.removePrefix("file:"))))
        "actions" -> ExtraActs.editing = pkg
        "extract" -> Thread { val r = com.umutk.pulse.features.extractApp(ctx, pkg); android.os.Handler(android.os.Looper.getMainLooper()).post { android.widget.Toast.makeText(ctx, r, android.widget.Toast.LENGTH_LONG).show() } }.start()
    }
    dismiss()
}

/**
 * The menu of one app (a long press, or a right click): in Windows 11 it is the new compact menu, a row of icons on top (open, pin, rename, share, uninstall) and the rest as rows with
 * Fluent icons, the less common ones behind "Show more options"; the other looks list every action as rows. Which actions there are, and in what order, is the user's to set.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AppActionDialog(app: LaunchApp, auto: List<String>, onDismiss: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val w = LocalWindowLook.current
    val pinned = app.pkg in LauncherPrefs.dock
    val deskPinned = DeskPins.has(app.pkg)
    val tiles = LauncherPrefs.look == "winphone" && LauncherPrefs.phoneTiles
    if (isFolder(app)) { ContextPopup(230.dp, 250.dp, onDismiss) { FolderActionRows(app, onDismiss) }; return }
    val inFolder = LauncherFolders.of(app.pkg) != null
    val real = !app.pkg.startsWith("pulse:")
    val acts = orderedMenuActs().filter { a ->
        when (a.key) {
            "uninstall" -> real && !app.system
            "info", "store", "stop", "extract", "copypkg", "share" -> real
            "open" -> real
            "window" -> real && android.os.Build.VERSION.SDK_INT >= 24
            "snap" -> real && LauncherPrefs.look in WINDOWS_LOOKS && android.os.Build.VERSION.SDK_INT >= 24
            "desk" -> real
            "iconreset" -> AppIcons.has(ctx, app.pkg)
            "cut", "copy" -> app.pkg.startsWith("file:")
            "convert" -> app.pkg.startsWith("file:") && java.io.File(app.pkg.removePrefix("file:")).isFile && com.umutk.pulse.features.canConvert(ctx)
            "paste" -> app.pkg.startsWith("file:") && FileClip.files.isNotEmpty() && java.io.File(app.pkg.removePrefix("file:")).isDirectory
            else -> true
        }
    }
    val win11 = w.id == "win11"
    var more by remember { mutableStateOf(false) }
    ContextPopup(if (win11) 260.dp else 236.dp, if (tiles) 460.dp else if (win11) 420.dp else 400.dp, onDismiss) {
        val sk = LocalMenuSkin.current
        val fluent = w.id == "win11" || w.id == "win10" || w.id == "win10black"
        fun label(a: MenuAct) = when (a.key) {
            "pin" -> if (pinned) tr("Unpin from dock", "Dock'tan çıkar") else tr(a.en, a.trName)
            "desk" -> if (deskPinned) tr("Remove from desktop", "Masaüstünden kaldır") else tr(a.en, a.trName)
            // a Windows desktop deletes the shortcut, as Windows does
            "removehome" -> if (w.id in setOf("win11", "win10", "win10black", "win7", "xp", "win95")) tr("Delete", "Sil") else tr(a.en, a.trName)
            else -> tr(a.en, a.trName)
        }
        fun go(a: MenuAct) = runAct(ctx, a, app, auto, onDismiss, w.id in setOf("win11", "win10", "win10black", "win7", "xp", "win95"))
        if (sk == null) Text(app.label, color = w.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 6.dp))
        // Windows Phone: the size of this app's tile
        if (tiles) listOf("s" to tr("Small tile", "Küçük kutucuk"), "m" to tr("Medium tile", "Orta kutucuk"), "w" to tr("Wide tile", "Geniş kutucuk")).forEach { (k, n) ->
            ActionRow("gridView", n, w.text) { LauncherPrefs.tileSizes = LauncherPrefs.tileSizes + (app.pkg to k); LauncherPrefs.save(ctx); onDismiss() }
        }
        if (win11 && sk != null) {
            // the row of icons at the top
            // Uninstall sits in the row too, second from the right
            val quick = acts.filter { it.quick || it.key == "uninstall" }.let { q -> secondFromRight(q) { it.key == "uninstall" } }
            if (quick.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(bottom = 2.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    quick.forEach { a ->
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(4.dp)).clickable { go(a) }, contentAlignment = Alignment.Center) {
                            FluentIcon(if (a.key == "pin" && pinned) "pin" else a.icon, if (a.danger) Color(0xFFD13438) else sk.text, 18.dp)
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().padding(vertical = 3.dp).height(1.dp).background(sk.text.copy(alpha = .12f)))
            }
            ExtraActs.of(ctx, app.pkg).forEach { (n, t) -> ActionRow("open", n.ifBlank { t }, sk.text) { ExtraActs.run(ctx, t); onDismiss() } }
            val rest = acts.filter { !it.quick && it.key != "uninstall" }
            val firstSet = rest.take(4); val moreSet = rest.drop(4)
            firstSet.forEach { a -> ActionRow(a.icon, label(a), sk.text) { go(a) } }
            if (moreSet.isNotEmpty()) {
                Box(Modifier.fillMaxWidth().padding(vertical = 3.dp).height(1.dp).background(sk.text.copy(alpha = .12f)))
                if (!more) Row(Modifier.fillMaxWidth().height(sk.rowH).clip(RoundedCornerShape(sk.rowRadius)).clickable { more = true }.padding(horizontal = sk.rowPad), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(sk.gutter), contentAlignment = Alignment.CenterStart) { FluentIcon("more", sk.text, sk.icon) }
                    Text(tr("Show more options", "Daha fazla seçenek göster"), color = sk.text, fontSize = sk.font, modifier = Modifier.weight(1f))
                    Text("Shift+F10", color = sk.text.copy(alpha = .6f), fontSize = 11.sp)
                } else moreSet.forEach { a -> ActionRow(a.icon, label(a), sk.text) { go(a) } }
            }
        } else {
            // the actions as icons, five to a row (a long press names the icon): a short menu in place of a long list
            val ink = sk?.text ?: w.text
            // the app's own extra rows (set in Extra actions) as rows above the icons
            ExtraActs.of(ctx, app.pkg).forEach { (n, t) -> ActionRow("open", n.ifBlank { t }, ink) { ExtraActs.run(ctx, t); onDismiss() } }
            val items = acts.map { a -> Triple(a, label(a), { go(a) }) } + (if (inFolder) listOf(Triple(null as MenuAct?, tr("Remove from folder", "Klasörden çıkar"), { LauncherFolders.remove(ctx, app.pkg); onDismiss() })) else emptyList())
            // Uninstall is the second icon from the right of the first row, in every look
            val firstRow = items.size.coerceAtMost(5)
            val ordered = items.toMutableList().also { l ->
                val i = l.indexOfFirst { it.first?.key == "uninstall" }
                if (i >= 0 && firstRow >= 2) { val u = l.removeAt(i); l.add((firstRow - 2).coerceAtMost(l.size), u) }
            }
            ordered.chunked(5).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    row.forEach { (a, name, act) ->
                        Box(Modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape)
                            .combinedClickable(onLongClick = { android.widget.Toast.makeText(ctx, name, android.widget.Toast.LENGTH_SHORT).show() }, onClick = act), contentAlignment = Alignment.Center) {
                            val tint = if (a?.danger == true) Color(0xFFD13438) else ink
                            if (a == null) PIcon("close", tint, 22.dp)
                            else if (fluent) FluentIcon(if (a.key == "pin" && pinned) "pin" else a.icon, tint, 22.dp)
                            else if (com.umutk.pulse.T.material) filledGlyph(a.icon)?.let { androidx.compose.material3.Icon(it, null, tint = tint, modifier = Modifier.size(22.dp)) } ?: PIcon(a.icon, tint, 22.dp)
                            else PIcon(a.icon, tint, 22.dp)
                        }
                    }
                    repeat(5 - row.size) { Spacer(Modifier.size(44.dp)) }
                }
            }
        }
        // (arranging the menu is in the launcher settings, Context menu: no row for it here)
    }
}

/** [l] with the first item that [pick] matches moved to the second place from the right. */
private fun <T> secondFromRight(l: List<T>, pick: (T) -> Boolean): List<T> {
    val i = l.indexOfFirst(pick); if (i < 0 || l.size < 2) return l
    val m = l.toMutableList(); val u = m.removeAt(i); m.add(m.size - 1, u); return m
}

/** A row of the Windows 10 menu with a Fluent icon (the look's own pictures are not used there). */
@Composable
private fun FluentRow(a: MenuAct, text: String, ink: Color, onClick: () -> Unit) {
    val sk = LocalMenuSkin.current
    Row(Modifier.fillMaxWidth().height(sk?.rowH ?: 36.dp).clickable(onClick = onClick).padding(horizontal = sk?.rowPad ?: 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(sk?.gutter ?: 30.dp), contentAlignment = Alignment.CenterStart) { FluentIcon(a.icon, if (a.danger) Color(0xFFD13438) else ink, sk?.icon ?: 16.dp) }
        Text(text, color = ink, fontSize = sk?.font ?: 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The page that arranges the menu of an app: each action has a switch and arrows to move it up and down; the first five that are on and marked as quick make the icon row of the
 * Windows 11 menu. Shown in the launcher settings (Context menu) and so in the Control Panel and the right-click menu.
 */
@Composable
fun MenuEditor() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val w = LocalWindowLook.current
    val all = orderedMenuActs(includeOff = true)
    fun move(key: String, by: Int) {
        val keys = all.map { it.key }.toMutableList()
        val i = keys.indexOf(key); val j = i + by
        if (i < 0 || j !in keys.indices) return
        keys.removeAt(i); keys.add(j, key)
        LauncherPrefs.menuOrder = keys; LauncherPrefs.save(ctx)
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(tr("Actions of the menu of an app, in their order", "Uygulama menüsünün eylemleri, sırasıyla"), color = w.sub, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
        all.forEachIndexed { i, a ->
            val on = menuActOn(a)
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                FluentIcon(a.icon, if (on) w.text else w.sub, 20.dp)
                Spacer(Modifier.width(12.dp))
                Text(tr(a.en, a.trName) + if (a.quick) "  •" else "", color = if (on) w.text else w.sub, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Box(Modifier.size(36.dp).clickable(enabled = i > 0) { move(a.key, -1) }, contentAlignment = Alignment.Center) { PIcon("up", if (i > 0) w.text else w.sub.copy(alpha = .3f), 18.dp) }
                Box(Modifier.size(36.dp).clickable(enabled = i < all.lastIndex) { move(a.key, 1) }, contentAlignment = Alignment.Center) { PIcon("down", if (i < all.lastIndex) w.text else w.sub.copy(alpha = .3f), 18.dp) }
                com.umutk.pulse.PSwitch(on, { setMenuActOn(a, it); LauncherPrefs.save(ctx) })
            }
        }
        Text("• " + tr("also in the icon row at the top of the Windows 11 menu", "Windows 11 menüsünün üstündeki simge satırında da yer alır"), color = w.sub, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
        com.umutk.pulse.PButton(tr("Reset the menu", "Menüyü sıfırla"), Modifier.padding(top = 8.dp)) { LauncherPrefs.menuOrder = emptyList(); LauncherPrefs.menuOff = emptySet(); LauncherPrefs.save(ctx) }
    }
}


/**
 * The menu of a thing on the desktop that is not an installed app: a desktop shortcut (This PC, Recycle Bin, ...), a file, a folder, a picture or a web address. Open, take it off the
 * desktop (the file itself stays), and Properties. It is drawn by the look like every other menu.
 */
@Composable
fun DesktopItemMenu(app: LaunchApp, open: (LaunchApp) -> Unit, onDismiss: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val w = LocalWindowLook.current
    ContextPopup(236.dp, 270.dp, onDismiss) {
        val ink = LocalMenuSkin.current?.text ?: w.text
        val path = app.pkg.removePrefix("file:").takeIf { app.pkg.startsWith("file:") }
        // a file or folder: cut, copy, paste and rename as a row of icons at the top, as Windows 11 does
        if (path != null) Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf(
                "cut" to { DeskClip.set(path, cut = true) },
                "copy" to { DeskClip.set(path, cut = false) },
                "paste" to { DeskClip.pasteInto(ctx, java.io.File(path).let { if (it.isDirectory) it else it.parentFile }) },
                "rename" to { PropState.app = app; PropState.tab = 0 },
            ).forEach { (k, act) ->
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(6.dp)).clickable { act(); onDismiss() }, contentAlignment = Alignment.Center) { PIcon(k, ink, 19.dp) }
            }
        }
        ActionRow("open", tr("Open", "Aç"), ink) { onDismiss(); open(app) }
        // the same menu opens on a Pulse app in the apps list: there it is put on the desktop, unless it is there already
        if (DeskPins.has(app.pkg)) ActionRow("eyeOff", tr("Remove from the desktop", "Masaüstünden kaldır"), ink) { DeskPins.put(ctx, app.pkg, false); onDismiss() }
        else ActionRow("pin", tr("Pin to desktop", "Masaüstüne sabitle"), ink) { DeskPins.put(ctx, app.pkg, true); onDismiss() }
        ActionRow("icon", tr("Change icon", "Simgeyi değiştir"), ink) { onDismiss(); AppIcons.pick = app }
        ActionRow("settings", tr("Customize this menu", "Bu menüyü düzenle"), ink) {
            onDismiss(); openLauncherSettings(ctx, "menu")
        }
        ActionRow("properties", tr("Properties", "Özellikler"), ink) { onDismiss(); PropState.app = app; PropState.tab = 0 }
    }
}


/** The desktop's own clipboard for files: what was cut or copied, pasted into a folder (a cut moves it). */
object DeskClip {
    private var src: String? = null
    private var move = false
    fun set(path: String, cut: Boolean) { src = path; move = cut }
    fun pasteInto(ctx: Context, dir: java.io.File?) {
        val from = src?.let { java.io.File(it) } ?: return
        if (dir == null || !from.exists()) return
        var to = java.io.File(dir, from.name)
        var n = 2
        while (to.exists()) { to = java.io.File(dir, from.nameWithoutExtension + " ($n)" + (if (from.extension.isEmpty()) "" else "." + from.extension)); n++ }
        val ok = runCatching { if (move) from.renameTo(to) || (from.copyRecursively(to) && from.deleteRecursively()) else from.copyRecursively(to) }.getOrDefault(false)
        if (ok && move) src = null
        android.widget.Toast.makeText(ctx, if (ok) to.name else tr("Could not paste", "Yapıştırılamadı"), android.widget.Toast.LENGTH_SHORT).show()
    }
}

/** The Material look's menu draws filled glyphs (as the phone's own long-press menu), not the outlines of the pages. */
private fun filledGlyph(k: String): androidx.compose.ui.graphics.vector.ImageVector? = with(androidx.compose.material.icons.Icons.Filled) {
    when (k) {
        "open" -> OpenInNew
        "pin" -> PushPin; "rename", "edit" -> Edit; "share" -> Share; "trash" -> Delete; "info" -> Info; "image" -> Image; "history" -> History
        "folder" -> Folder; "copy" -> ContentCopy; "cut" -> ContentCut; "paste" -> ContentPaste; "globe" -> Public; "forceStop" -> Block
        "apkPackage" -> Inventory2; "properties" -> Tune
        else -> null
    }
}
