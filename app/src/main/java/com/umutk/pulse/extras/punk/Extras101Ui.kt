// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch

/** Colours for the 1.01 pieces: Steam's in the Steam looks, the phone's Material You ones otherwise. */
private class XC(val box: Color, val text: Color, val dim: Color, val link: Color, val btn: Color, val onBtn: Color)
@Composable private fun xc(s: Store): XC = if (s.design.steam) XC(Steam.box, Steam.text, Steam.dim, Steam.link, Steam.btn, Color.White)
    else MaterialTheme.colorScheme.let { XC(it.surfaceContainerHigh, it.onSurface, it.onSurfaceVariant, it.primary, it.primary, it.onPrimary) }

@Composable private fun XBtn(s: Store, label: String, mod: Modifier = Modifier, go: () -> Unit) {
    val c = xc(s)
    Box(mod.clip(RoundedCornerShape(if (s.design.steam) Steam.corner.dp else 20.dp)).background(c.btn).clickable(onClick = go).padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
        Text(label, color = c.onBtn, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

/** "What's new" under an update: the notes of the new version (from the item, or fetched from Google Play / Aptoide when opened). */
@Composable
fun WhatsNew(s: Store, a: AppItem) {
    val c = xc(s)
    var open by remember(a.pkg) { mutableStateOf(false) }
    var text by remember(a.pkg) { mutableStateOf(a.extra["whatsNew"].orEmpty()) }
    var loading by remember(a.pkg) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text((if (open) "▾ " else "▸ ") + t("Bu sürümde ne değişti", "What's new in this version") + if (a.versionName.isNotBlank()) " · ${a.versionName}" else "",
            Modifier.clickable {
                open = !open
                if (open && text.isBlank() && !loading) { loading = true; scope.launch { text = s.whatsNew(a); loading = false } }
            }.padding(vertical = 6.dp), color = c.link, fontSize = 13.sp)
        if (open) Text(when { loading -> t("Yükleniyor…", "Loading…"); text.isBlank() -> t("Bu kaynak değişiklik notu vermiyor.", "This source gives no release notes."); else -> text.replace(Regex("<br\\s*/?>"), "\n").replace(Regex("<[^>]+>"), "").trim().take(1500) },
            Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(c.box).padding(10.dp), color = c.text, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

/** For an installed app: the trackers found in its code and the sensitive permissions it asks for. */
@Composable
fun TrackerScan(s: Store, a: AppItem) {
    val c = xc(s)
    val ctx = LocalContext.current
    val real = s.ghReal(a.pkg)
    var rep by remember(real) { mutableStateOf<Privacy.Report?>(null) }
    var done by remember(real) { mutableStateOf(false) }
    LaunchedEffect(real) { rep = Privacy.ofInstalled(ctx, real); done = true }
    Column(Modifier.padding(top = 8.dp)) {
        if (!s.isInstalled(a)) { Text(t("Kurulunca kodu taranır ve izleyiciler burada listelenir.", "Once installed, its code is scanned and the trackers are listed here."), color = c.dim, fontSize = 13.sp); return@Column }
        val r = rep
        if (!done) { Text(t("Uygulamanın kodu taranıyor…", "Scanning the app's code…"), color = c.dim, fontSize = 13.sp); return@Column }
        if (r == null) return@Column
        Text(if (r.trackers.isEmpty()) "✓ " + t("Kodunda bilinen izleyici bulunmadı", "No known trackers in its code") else "⚠ " + t("${r.trackers.size} izleyici bulundu", "${r.trackers.size} trackers found"),
            color = if (r.trackers.isEmpty()) Color(0xFF8CC63F) else Color(0xFFE8A33D), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        if (r.trackers.isNotEmpty()) Text(r.trackers.joinToString(" · "), Modifier.padding(top = 2.dp), color = c.text, fontSize = 13.sp)
        Text(t("İzinler: ${r.allPerms} (hassas ${r.perms.size})", "Permissions: ${r.allPerms} (${r.perms.size} sensitive)"), Modifier.padding(top = 6.dp), color = c.text, fontSize = 14.sp)
        if (r.perms.isNotEmpty()) Text(r.perms.joinToString(" · "), Modifier.padding(top = 2.dp), color = c.dim, fontSize = 13.sp)
    }
}

/** A QR code on a white card, with a line under it. */
@Composable
fun QrDialog(s: Store, text: String, title: String, onDismiss: () -> Unit) {
    val c = xc(s)
    val bmp = remember(text) { Qr.bitmap(text) }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(RoundedCornerShape(if (s.design.steam) Steam.corner.dp else 24.dp)).background(if (s.design.steam) Steam.panel else MaterialTheme.colorScheme.surfaceContainerHigh).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.size(260.dp).clip(RoundedCornerShape(8.dp)).background(Color.White).padding(8.dp))
            else Text(t("QR kodu oluşturulamadı", "Could not make the QR code"), color = c.dim)
            Text(t("Telefonun kamerasıyla okut", "Scan it with a phone camera"), Modifier.padding(top = 10.dp), color = c.dim, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            XBtn(s, t("Kapat", "Close"), Modifier.fillMaxWidth(), onDismiss)
        }
    }
}

/** Take the app list to another phone: save it as a file, load one, or show it as a QR code. */
@Composable
fun ListMovePanel(s: Store) {
    val c = xc(s)
    val ctx = LocalContext.current
    var msg by remember { mutableStateOf("") }
    var qr by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<List<String>?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u ->
        if (u != null) msg = runCatching { ctx.contentResolver.openOutputStream(u)?.use { it.write(AppList.toJson(ctx).toByteArray()) }; t("Liste kaydedildi", "List saved") }.getOrElse { t("Kaydedilemedi: ", "Could not save: ") + it.message }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) runCatching { ctx.contentResolver.openInputStream(u)?.use { it.readBytes().decodeToString() }.orEmpty() }.getOrNull()?.let { txt ->
            val l = AppList.parse(txt); if (l.isEmpty()) msg = t("Dosyada uygulama yok", "No apps in the file") else pending = l
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(t("Kurulu uygulamaların listesini kaydet, yeni telefonda aç ve eksikleri tek dokunuşla kur.", "Save the list of your apps, open it on a new phone and install the missing ones in one go."), color = c.dim, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            XBtn(s, t("Dışa aktar", "Export"), Modifier.weight(1f)) { save.launch("punkstore-apps.json") }
            XBtn(s, t("İçe aktar", "Import"), Modifier.weight(1f)) { load.launch(arrayOf("application/json", "text/plain", "*/*")) }
        }
        XBtn(s, t("QR ile paylaş", "Share as QR"), Modifier.fillMaxWidth()) { qr = AppList.link(AppList.userApps(ctx).map { it.first }) }
        if (msg.isNotBlank()) Text(msg, color = c.text, fontSize = 13.sp)
    }
    qr?.let { QrDialog(s, it, t("Uygulama listem", "My app list")) { qr = null } }
    pending?.let { l -> ImportListDialog(s, l) { pending = null } }
}

/** A list came in (file, QR, link): shows what is missing and installs it on a yes. */
@Composable
fun ImportListDialog(s: Store, pkgs: List<String>, onDismiss: () -> Unit) {
    val c = xc(s)
    val ctx = LocalContext.current
    val missing = remember(pkgs) { pkgs.filter { !s.installed.containsKey(it) } }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(RoundedCornerShape(if (s.design.steam) Steam.corner.dp else 24.dp)).background(if (s.design.steam) Steam.panel else MaterialTheme.colorScheme.surfaceContainerHigh).padding(18.dp)) {
            Text(t("Uygulama listesi", "App list"), color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(t("${pkgs.size} uygulama, ${missing.size} tanesi bu telefonda yok.", "${pkgs.size} apps, ${missing.size} not on this phone."), Modifier.padding(top = 6.dp), color = c.dim, fontSize = 14.sp)
            Text(missing.take(12).joinToString("\n") + if (missing.size > 12) "\n…" else "", Modifier.padding(top = 8.dp), color = c.text, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                XBtn(s, t("Vazgeç", "Cancel"), Modifier.weight(1f), onDismiss)
                if (missing.isNotEmpty()) XBtn(s, t("Eksikleri kur", "Install missing"), Modifier.weight(1f)) { s.installList(missing, ctx); onDismiss() }
            }
        }
    }
}

/** Download speed limit and how many downloads run at once. */
@Composable
fun DownloadLimits(s: Store) {
    val c = xc(s)
    var par by remember { mutableIntStateOf(s.dlParallel) }
    var kb by remember { mutableIntStateOf(s.dlLimitKB) }
    val steps = listOf(0, 256, 512, 1024, 2048, 5120, 10240)
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
        Text(t("Aynı anda indirme: $par", "Downloads at once: $par"), color = c.text, fontSize = 15.sp)
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..5).forEach { n -> Text("$n", Modifier.clip(RoundedCornerShape(4.dp)).background(if (par == n) c.btn else c.box).clickable { par = n; s.changeDlParallel(n) }.padding(horizontal = 14.dp, vertical = 8.dp), color = if (par == n) c.onBtn else c.text, fontWeight = if (par == n) FontWeight.Bold else FontWeight.Normal) }
        }
        Text(t("Hız sınırı: ", "Speed limit: ") + if (kb == 0) t("sınırsız", "unlimited") else if (kb >= 1024) "${kb / 1024} MB/s" else "$kb KB/s", Modifier.padding(top = 12.dp), color = c.text, fontSize = 15.sp)
        Slider(steps.indexOf(kb).coerceAtLeast(0).toFloat(), { i -> kb = steps[i.toInt().coerceIn(0, steps.size - 1)]; s.changeDlLimit(kb) }, valueRange = 0f..(steps.size - 1).toFloat(), steps = steps.size - 2,
            colors = SliderDefaults.colors(thumbColor = c.btn, activeTrackColor = c.btn))
    }
}
