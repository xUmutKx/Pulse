package com.umutk.pulse.extras.launcher

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.BuildConfig
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr

/** A line of System Settings' list. */
internal class KdeLine(val id: String, val label: String, val head: String, val picture: @Composable () -> Unit)

/** The list at the left of Plasma's System Settings: a search field, then the pages under their headings, the open one marked. */
@Composable
internal fun PlasmaSettingsList(lines: List<KdeLine>, page: String, modifier: Modifier, go: (String) -> Unit) {
    var q by remember { mutableStateOf("") }; val d = Distro.KALI; val shape = RoundedCornerShape(4.dp)
    Column(modifier.fillMaxHeight().padding(horizontal = 6.dp)) {
        Row(Modifier.padding(vertical = 8.dp).fillMaxWidth().height(32.dp).clip(shape).background(Plasma.well).border(1.dp, if (q.isEmpty()) Plasma.line else Plasma.hi, shape).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("search", Plasma.dim, 14.dp)
            Box(Modifier.padding(start = 7.dp).weight(1f)) { if (q.isEmpty()) Text(tr("Search…", "Ara…"), color = Plasma.dim, fontSize = 13.sp)
                BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = d.text, fontSize = 13.sp), cursorBrush = SolidColor(Plasma.hi), modifier = Modifier.fillMaxWidth()) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 10.dp)) {
            lines.filter { q.isBlank() || it.label.contains(q.trim(), true) }.groupBy { it.head }.forEach { (head, l) ->
                Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 10.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(head, color = Plasma.dim, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1); Box(Modifier.padding(start = 8.dp).weight(1f).height(1.dp).background(Plasma.line)) }
                l.forEach { e -> val on = e.id == page
                    Row(Modifier.fillMaxWidth().clip(shape).then(if (on) Modifier.background(Plasma.hi.copy(alpha = .35f)).border(1.dp, Plasma.hi.copy(alpha = .6f), shape) else Modifier).clickable { go(e.id) }.padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) { e.picture() }
                        Text(e.label, color = d.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 9.dp).weight(1f)) } }
            }
        }
    }
}

/** About this System as Plasma lays it out: the emblem beside the name, then what it runs and what it runs on, the names to the right of the middle line. */
@Composable
internal fun PlasmaAbout() {
    val ctx = LocalContext.current; val d = Distro.KALI; val name = LinuxMix.of("kali")?.name ?: "Kali GNU/Linux Rolling"
    val am = remember { ctx.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager }
    val soft = remember { listOf(tr("Desktop", "Masaüstü") to "KDE Plasma 6", tr("Kernel Version", "Çekirdek sürümü") to (System.getProperty("os.version") ?: "") + if (android.os.Process.is64Bit()) " (64-bit)" else " (32-bit)", "Android" to "${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})", "OpenGL ES" to am.deviceConfigurationInfo.glEsVersion, "Pulse" to BuildConfig.VERSION_NAME) }
    val hard = remember { val mi = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }; val chip = if (android.os.Build.VERSION.SDK_INT >= 31) listOf(android.os.Build.SOC_MANUFACTURER, android.os.Build.SOC_MODEL).filter { it.isNotBlank() && it != "unknown" }.joinToString(" ") else android.os.Build.HARDWARE
        listOf(tr("Processors", "İşlemciler") to "${Runtime.getRuntime().availableProcessors()} × ${chip.ifBlank { android.os.Build.HARDWARE }}", tr("Architecture", "Mimari") to (android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: ""), tr("Memory", "Bellek") to "%.1f GiB".format(mi.totalMem / 1073741824.0), tr("Manufacturer", "Üretici") to android.os.Build.MANUFACTURER, tr("Product Name", "Ürün adı") to android.os.Build.MODEL) }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.align(Alignment.End).clip(RoundedCornerShape(4.dp)).clickable { runCatching { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("Kali", (listOf(name) + (soft + hard).map { "${it.first}: ${it.second}" }).joinToString("\n"))) } }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("copy", d.text, 15.dp); Text(tr("Copy Details", "Ayrıntıları kopyala"), color = d.text, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp)) }
        Row(Modifier.padding(top = 10.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            MixLogo("kali", 74.dp) { KaliPicture("panel-menu.png", 74.dp) { FlatRemixIcon("kali", 74.dp) } }
            Column(Modifier.padding(start = 16.dp)) { Text(name, color = d.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                if (LinuxMix.of("kali") == null) Text("https://www.kali.org/", color = Plasma.hi, fontSize = 13.sp, textDecoration = TextDecoration.Underline, modifier = Modifier.padding(top = 3.dp).clickable { runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.kali.org/")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }) } }
        for ((head, rows) in listOf(tr("Software", "Yazılım") to soft, tr("Hardware", "Donanım") to hard)) {
            Text(head, color = d.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
            rows.forEach { (k, v) -> Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("$k:", color = d.text, fontSize = 13.sp, textAlign = TextAlign.End, modifier = Modifier.weight(.46f)); Text(v, color = d.text, fontSize = 13.sp, modifier = Modifier.weight(.54f)) } }
        }
    }
}
