@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.umutk.pulse.extras.aone

import androidx.compose.material3.Text
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private val SYS_ICONS = listOf(
    "Durum çubuğu" to listOf("stat_sys_wifi_signal_4", "stat_sys_signal_4", "stat_sys_data_bluetooth", "stat_sys_airplane_mode", "stat_sys_alarm", "stat_sys_do_not_disturb", "sec_stat_sys_ringer_vibrate", "stat_sys_battery_charging", "stat_sys_vpn_ic", "stat_sys_location"),
    "Ayarlar" to listOf("sec_ic_settings_connections", "sec_ic_settings_sound", "sec_ic_settings_display", "sec_ic_settings_wallpaper", "sec_ic_settings_battery", "sec_ic_settings_security", "sec_ic_settings_accounts", "sec_ic_settings_about"),
)

/** Sistem ikonlarını (durum çubuğu, Ayarlar) kaynak adına göre LSPosed ile değiştir. Resim / paket / video seçilebilir. */
@Composable
fun SysIconCard() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var edit by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var ver by remember { mutableStateOf(0) }
    val set = remember(ver) { IconStore.list(ctx).keys }
    Sec(tl("Sistem ikonları")) {
        Text(tl("Durum çubuğu ve Ayarlar ikonlarını kaynak adıyla değiştir. Sistem dosyasına dokunulmaz, LSPosed ile SystemUI/Ayarlar içinde çalışır (soft-root uyumlu)."),
            style = Ty.bodySmall, color = Cs.onSurfaceVariant)
        SYS_ICONS.forEach { (g, l) ->
            AddRow(g, l.map { n -> n to (if ("res.$n" in set) "● " else "") + n.removePrefix("sec_").removePrefix("stat_sys_").replace('_', ' ') }, icon = if (g == "Ayarlar") "Settings" else "SignalCellularAlt", stay = false) { edit = "res.$it" }
        }
        val all by produceState(emptyList<String>()) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { ResNames.of(ctx, "com.android.systemui", "drawable").filter { it.contains("stat_sys") || it.startsWith("qs_tile") || it.contains("battery") } }.getOrDefault(emptyList())
            }
        }
        AField(name, { name = it.trim() }, Modifier.fillMaxWidth().padding(top = 8.dp), hint = tl("Başka kaynak adı (stat_sys_…)"), singleLine = true, mono = true)
        if (name.length >= 3) PillRow { all.filter { name in it }.take(24).forEach { n -> Pill(n, "res.$n" in set) { edit = "res.$n" } } }
        if (all.isNotEmpty()) Text("SystemUI · ${all.size} " + tl("ikon adı"), style = MonoStyle)
        if (name.isNotBlank()) NButton("Düzenle", Modifier.fillMaxWidth().padding(top = 6.dp)) { edit = "res.$name" }
        val used = set.filter { it.startsWith("res.") }
        if (used.isNotEmpty()) NButton(tl("Sistem ikonlarını sıfırla") + " (${used.size})", Modifier.fillMaxWidth().padding(top = 6.dp)) { used.forEach { IconStore.clear(ctx, it) }; ver++; scope.launch { Root.exec(REFRESH_ONEUI) } }
    }
    edit?.let { k -> IconEditDialog(k, k.removePrefix("res."), { edit = null }, { ver++ }, res = true) }
}
