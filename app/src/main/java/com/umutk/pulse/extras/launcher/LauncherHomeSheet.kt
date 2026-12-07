package com.umutk.pulse.extras.launcher

import com.umutk.pulse.ExtraToolActivity
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.frame
import com.umutk.pulse.tr

/** Open flags of the home sheet. The long press on empty home space sets [sheet]; its entries set the rest. */
object HomeSheetState {
    var sheet by mutableStateOf(false)
    var widgets by mutableStateOf(false)
    var pickApp by mutableStateOf(false)
    var newFolder by mutableStateOf(false)
    /** What the "New" name box makes: a "folder", a "text" document or a web address ("url"). */
    var newKind by mutableStateOf("folder")
    /** The taskbar's own menu (a long press on the taskbar). */
    var taskbar by mutableStateOf(false)
}

/** The file behind a document the picker returned ("primary:Download/x.pdf" is /storage/emulated/0/Download/x.pdf), or null. */
private fun pathOf(ctx: android.content.Context, uri: android.net.Uri): String? = runCatching {
    val id = android.provider.DocumentsContract.getDocumentId(uri)
    val (vol, rel) = id.split(':', limit = 2).let { it[0] to it.getOrElse(1) { "" } }
    val root = if (vol.equals("primary", true)) android.os.Environment.getExternalStorageDirectory().path else "/storage/$vol"
    java.io.File(root, rel).path.takeIf { java.io.File(it).exists() }
}.getOrNull()

/**
 * The home sheet (long press on empty space) with Settings and Widgets, drawn in the active look, and the widget picker
 * it can open. Composes the picker's add callback every time, so it sits at the top level of the home screen.
 */
@Composable
fun HomeSheet() {
    val ctx = LocalContext.current
    // the Properties window of an app (opened from its menu) is drawn from here, at the top level of the home
    PropertiesHost()
    val addWidget = rememberWidgetAdd { }
    val adGate = com.umutk.pulse.ads.rememberAdGate(tr("Add the gadget", "Gadget ekle"), tr("Watch a short ad to add this gadget. It is added only when the ad is watched to the end.", "Bu gadget'ı eklemek için kısa bir reklam izle. Reklam sonuna kadar izlenirse eklenir."))
    // a file or a picture for the home screen: its place on the phone is kept, the file itself is not copied
    fun addLink(path: String?) {
        if (path == null) { android.widget.Toast.makeText(ctx, tr("This file cannot be put on the home screen", "Bu dosya ana ekrana konamaz"), android.widget.Toast.LENGTH_SHORT).show(); return }
        LauncherPrefs.links = (LauncherPrefs.links + "file:$path").distinct(); LauncherPrefs.save(ctx)
    }
    val pickFile = androidx.activity.compose.rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { u -> if (u != null) addLink(pathOf(ctx, u)) }
    var folderName by androidx.compose.runtime.remember { mutableStateOf("") }
    // the taskbar's menu, as on Windows: Task Manager, hiding the taskbar by itself, the taskbar's settings
    if (HomeSheetState.taskbar) ContextPopup(240.dp, 200.dp, onDismiss = { HomeSheetState.taskbar = false }) {
        val w = com.umutk.pulse.LocalWindowLook.current
        val ink = LocalMenuSkin.current?.text ?: w.text
        ActionRow("processes", tr("Task Manager", "Görev Yöneticisi"), ink) { HomeSheetState.taskbar = false; openDesktopItem(ctx, "pulse:taskmgr", LauncherPrefs.look) }
        ActionRow(if (LauncherPrefs.taskbarAutoHide) "check" else "eyeOff", tr("Automatically hide the taskbar", "Görev çubuğunu otomatik gizle"), ink) {
            HomeSheetState.taskbar = false; LauncherPrefs.taskbarAutoHide = !LauncherPrefs.taskbarAutoHide; LauncherSession.taskbarPeek = false; LauncherPrefs.save(ctx)
        }
        ActionRow("settings", tr("Taskbar settings", "Görev çubuğu ayarları"), ink) { HomeSheetState.taskbar = false; ctx.startActivity(Intent(ctx, LauncherSettingsActivity::class.java)) }
    }
    // the hidden taskbar shown from the edge goes away again after a few seconds
    androidx.compose.runtime.LaunchedEffect(LauncherSession.taskbarPeek, LauncherSession.startOpen, LauncherSession.clockOpen) {
        if (LauncherSession.taskbarPeek && !LauncherSession.startOpen && !LauncherSession.clockOpen) { kotlinx.coroutines.delay(4000); LauncherSession.taskbarPeek = false }
    }
    if (HomeSheetState.sheet) ContextPopup(220.dp, 420.dp, onDismiss = { HomeSheetState.sheet = false }) {
        val w = com.umutk.pulse.LocalWindowLook.current
        val ink = LocalMenuSkin.current?.text ?: w.text
        ActionRow("settings", tr("Settings", "Ayarlar"), ink) {
            HomeSheetState.sheet = false
            // Windows 10 Mobile's Settings page for the phone looks
            if (LauncherPrefs.look.startsWith("winphone")) ctx.startActivity(Intent(ctx, ExtraToolActivity::class.java).putExtra("route", "wpsettings"))
            else ctx.startActivity(Intent(ctx, LauncherSettingsActivity::class.java))
        }
        ActionRow("light", tr("Display settings", "Ekran ayarları"), ink) { HomeSheetState.sheet = false; ctx.startActivity(Intent(ctx, LauncherSettingsActivity::class.java)) }
        ActionRow("palette", tr("Personalize", "Kişiselleştir"), ink) {
            HomeSheetState.sheet = false
            // the Windows looks open it in a window of the desktop (Windows 11: the Personalization page of its Settings), the others on a screen of their own
            if (LauncherPrefs.look in WINDOWS_LOOKS && LauncherPrefs.windowedApps) DesktopWindows.open("win:lsettings", tr("Personalization", "Kişiselleştirme"))
            else ctx.startActivity(Intent(ctx, LauncherSettingsActivity::class.java).putExtra("cat", "look"))
        }
        // paste what was cut or copied in a file window or on a file of the desktop: into the Desktop folder, each file also put on the desktop
        if (FileClip.files.isNotEmpty()) ActionRow("paste", tr("Paste", "Yapıştır"), ink) {
            HomeSheetState.sheet = false
            val desk = com.umutk.pulse.PulseDirs.desktop().also { it.mkdirs() }
            val names = FileClip.files.map { it.name }
            pasteInto(desk)
            val now = names.mapNotNull { n -> desk.listFiles()?.firstOrNull { it.name == n || it.name.startsWith(n.substringBeforeLast('.') + " (") }?.let { "file:" + it.path } }
            if (now.isNotEmpty()) { LauncherPrefs.links = (LauncherPrefs.links + now).distinct(); LauncherPrefs.save(ctx) }
        }
        ActionRow("gridView", tr("Gadgets", "Gadget'lar"), ink) { HomeSheetState.sheet = false; HomeSheetState.widgets = true }
        var addOpen by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
        ActionRow("add", tr("New", "Yeni"), ink) { addOpen = !addOpen }
        if (addOpen) androidx.compose.foundation.layout.Column(Modifier.padding(start = 24.dp)) {
            ActionRow("apps", tr("App", "Uygulama"), ink) { HomeSheetState.sheet = false; HomeSheetState.pickApp = true }
            ActionRow("document", tr("File", "Dosya"), ink) { HomeSheetState.sheet = false; pickFile.launch(arrayOf("*/*")) }
            ActionRow("image", tr("Picture", "Resim"), ink) { HomeSheetState.sheet = false; pickFile.launch(arrayOf("image/*")) }
            ActionRow("folder", tr("Folder", "Klasör"), ink) { HomeSheetState.sheet = false; folderName = ""; HomeSheetState.newKind = "folder"; HomeSheetState.newFolder = true }
            ActionRow("notes", tr("Text document", "Metin belgesi"), ink) { HomeSheetState.sheet = false; folderName = ""; HomeSheetState.newKind = "text"; HomeSheetState.newFolder = true }
            ActionRow("globe", tr("Website", "Web sitesi"), ink) { HomeSheetState.sheet = false; folderName = ""; HomeSheetState.newKind = "url"; HomeSheetState.newFolder = true }
        }
    }
    if (HomeSheetState.pickApp) AppCheckDialog(tr("Add an app", "Uygulama ekle"), emptyList(), Int.MAX_VALUE, onDismiss = { HomeSheetState.pickApp = false }) { pkgs ->
        LauncherPrefs.links = (LauncherPrefs.links + pkgs.map { "app:$it" }).distinct(); LauncherPrefs.save(ctx); HomeSheetState.pickApp = false
    }
    if (HomeSheetState.newFolder) com.umutk.pulse.WinAlert(
        onDismissRequest = { HomeSheetState.newFolder = false },
        title = { Text(when (HomeSheetState.newKind) { "text" -> tr("New text document", "Yeni metin belgesi"); "url" -> tr("New website", "Yeni web sitesi"); else -> tr("New folder", "Yeni klasör") }) },
        text = { com.umutk.pulse.PField(folderName, { folderName = it }, if (HomeSheetState.newKind == "url") "https://" else tr("Name", "Ad"), Modifier.fillMaxWidth()) },
        confirmButton = { com.umutk.pulse.PButton(tr("Create", "Oluştur")) {
            val raw = folderName.trim()
            when (HomeSheetState.newKind) {
                "url" -> if (raw.isNotEmpty()) {
                    val u = if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "https://$raw"
                    LauncherPrefs.links = (LauncherPrefs.links + "url:$u").distinct(); LauncherPrefs.save(ctx)
                }
                "text" -> {
                    val n = raw.replace(Regex("[/\\\\:*?\"<>|]"), "_").ifEmpty { tr("New text document", "Yeni metin belgesi") }
                    val dir = java.io.File(android.os.Environment.getExternalStorageDirectory(), "Documents").also { it.mkdirs() }
                    var f = java.io.File(dir, "$n.txt"); var k = 2
                    while (f.exists()) f = java.io.File(dir, "$n ($k).txt").also { k++ }
                    if (runCatching { f.createNewFile() }.getOrDefault(false)) addLink(f.path) else android.widget.Toast.makeText(ctx, tr("Could not create the file", "Dosya oluşturulamadı"), android.widget.Toast.LENGTH_SHORT).show()
                }
                else -> {
                    val n = raw.replace(Regex("[/\\\\:*?\"<>|]"), "_")
                    if (n.isNotEmpty()) {
                        val d = java.io.File(android.os.Environment.getExternalStorageDirectory(), "Documents/$n")
                        if (d.exists() || d.mkdirs()) addLink(d.path) else android.widget.Toast.makeText(ctx, tr("Could not create the folder", "Klasör oluşturulamadı"), android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
            HomeSheetState.newFolder = false
        } },
        dismissButton = { com.umutk.pulse.PButton(tr("Cancel", "Vazgeç")) { HomeSheetState.newFolder = false } },
    )
    if (HomeSheetState.widgets) WidgetPickDialog(
        onPick = { adGate { addWidget(it) } },
        onDismiss = { HomeSheetState.widgets = false })
}

@Composable
private fun SheetEntry(icon: String, label: String, onClick: () -> Unit) {
    Column(Modifier.size(96.dp).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        PIcon(icon, T.text, 32.dp)
        Spacer(Modifier.height(6.dp))
        Text(label, color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
