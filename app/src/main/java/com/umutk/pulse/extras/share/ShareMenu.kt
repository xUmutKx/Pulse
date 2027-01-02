package com.umutk.pulse.extras.share

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PCard
import com.umutk.pulse.SwitchRow
import com.umutk.pulse.tr

/** What the share sheet offers for a shared link or text: each entry is an alias of its own in the manifest, switched on or off here. */
private class ShareEntry(val alias: String, val en: String, val trName: String, val on: Boolean)

private val SHARE_ENTRIES = listOf(
    ShareEntry("ShareTextBookmarks", "Bookmarks", "Yer imleri", true),
    ShareEntry("ShareTextDownload", "Download", "İndir", true),
    ShareEntry("ShareTextYtx", "YTXTube", "YTXTube", false),
    ShareEntry("ShareTextMaps", "Directions in Maps", "Haritada yol tarifi", false),
    ShareEntry("ShareTextNotes", "Notes", "Notlar", false),
    ShareEntry("ShareTextMessages", "Messages", "Mesajlar", false),
    ShareEntry("ShareTextSave", "Save to…", "Şuraya kaydet…", false),
    ShareEntry("ShareTextConvert", "Converter", "Dönüştürücü", false),
)

private fun component(c: Context, e: ShareEntry) = ComponentName(c.packageName, "com.umutk.pulse.${e.alias}")

/** An app of its own carries only its own entries. */
private fun there(c: Context, e: ShareEntry) = runCatching { c.packageManager.getActivityInfo(component(c, e), PackageManager.MATCH_DISABLED_COMPONENTS) }.isSuccess

private fun isOn(c: Context, e: ShareEntry) = when (runCatching { c.packageManager.getComponentEnabledSetting(component(c, e)) }.getOrNull()) {
    PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
    PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
    else -> e.on
}

@Composable
fun ShareMenuSettings() {
    val ctx = LocalContext.current
    val entries = remember { SHARE_ENTRIES.filter { there(ctx, it) } }
    if (entries.isEmpty()) return
    var tick by remember { mutableIntStateOf(0) }
    PCard {
        Text(tr("Share menu (links and text)", "Paylaş menüsü (link ve metin)"), color = Look.accent, fontSize = 15.sp)
        entries.forEach { e ->
            val on = remember(tick) { isOn(ctx, e) }
            SwitchRow(tr(e.en, e.trName), "", on) { v ->
                runCatching { ctx.packageManager.setComponentEnabledSetting(component(ctx, e), if (v) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP) }
                tick++
            }
        }
    }
}
