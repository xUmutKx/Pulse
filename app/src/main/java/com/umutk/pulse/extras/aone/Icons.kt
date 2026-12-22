package com.umutk.pulse.extras.aone

import android.content.ComponentName
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap

/** Kutucuk / durum çubuğu yuvası / güç düğmesi kimliğinden simge. Sıra önemli: özel olan önce. */
private val ICON_RULES: List<Pair<String, String>> by lazy {
    listOf(
        "restart_systemui" to "Refresh", "restart_recovery" to "Build", "restart_download" to "Download",
        "soft_reboot" to "Autorenew", "force_restart" to "Info", "restart" to "RestartAlt",
        "emergency" to "Emergency", "lock_down" to "Lock", "medical" to "MedicalServices",
        "safe_mode" to "HealthAndSafety", "data_mode" to "DataUsage", "side_key" to "Tune",
        "power_saver" to "BatterySaver", "batterymode" to "BatterySaver", "power" to "PowerSettingsNew",
        "hotspot" to "WifiTethering", "wifi" to "Wifi", "bluetooth" to "Bluetooth",
        "airplane" to "AirplanemodeActive", "flashlight" to "FlashlightOn", "rotat" to "ScreenRotation",
        "dnd" to "DoNotDisturbOn", "zen" to "DoNotDisturbOn", "location" to "LocationOn",
        "nfc" to "Nfc", "battery" to "BatteryFull", "dark" to "DarkMode",
        "sync" to "Sync", "data_saver" to "DataSaverOn", "mobiledata" to "SwapVert",
        "mobile" to "SignalCellularAlt", "cell" to "SignalCellularAlt", "call" to "Call",
        "alarm" to "Alarm", "volume" to "VolumeUp", "sound" to "VolumeUp",
        "mute" to "VolumeOff", "headset" to "Headset", "speaker" to "SpeakerPhone",
        "vpn" to "VpnKey", "cast" to "Cast", "smartview" to "Cast",
        "mirroring" to "Cast", "ethernet" to "SettingsEthernet", "managed" to "Work",
        "record" to "FiberManualRecord", "ime" to "Keyboard", "clock" to "Schedule",
        "camera" to "CameraAlt", "mic" to "Mic", "cover" to "Smartphone",
        "visibility" to "Visibility", "share" to "Share", "data" to "SwapVert",
        "secure" to "Lock", "vibrat" to "Vibration",
    )
}

fun iconFor(id: String): String {
    val k = id.lowercase()
    return ICON_RULES.firstOrNull { it.first in k }?.second ?: "Extension"
}

private fun tileComponent(spec: String): ComponentName? =
    if (spec.startsWith("custom(")) ComponentName.unflattenFromString(spec.removePrefix("custom(").removeSuffix(")")) else null

/** Kutucuğun okunur adı; üçüncü taraf kutucuklarda uygulamanın verdiği gerçek ad. */
fun tileLabel(ctx: Context, spec: String): String {
    val c = tileComponent(spec)
    if (c != null) return runCatching { ctx.packageManager.getServiceInfo(c, 0).loadLabel(ctx.packageManager).toString() }
        .getOrDefault(c.shortClassName.substringAfterLast('.'))
    val s = spec.removeSuffix("Tile").replace(Regex("(?<=[a-z])(?=[A-Z])"), " ")
    return tl(mapOf("wifi" to "Wi‑Fi", "Wifi" to "Wi‑Fi", "Mobile Data" to "Mobil veri", "Rotation" to "Döndürme",
        "Battery Mode" to "Güç tasarrufu", "Dnd" to "Rahatsız etme", "Location" to "Konum", "Device Visibility" to "Görünürlük")[s] ?: s)
}

/** Gerçek simge: üçüncü taraf kutucukta uygulamanınki, sistem kutucuğunda eşleşen Material simge. */
@Composable
fun TileIcon(spec: String, size: Int = 20, tint: Color = Color.White) {
    val ctx = LocalContext.current
    val real = remember(spec) {
        tileComponent(spec)?.let { c ->
            runCatching { ctx.packageManager.getServiceInfo(c, 0).loadIcon(ctx.packageManager).toBitmap(96, 96).asImageBitmap() }.getOrNull()
        }
    }
    if (real != null) Image(real, null, Modifier.size(size.dp)) else AGlyph(iconFor(spec), null, Modifier, tint, size.dp)
}

fun cmdIcon(cmd: String?): String = when (cmd) {
    "svc power reboot || reboot" -> "RestartAlt"
    "setprop ctl.restart zygote" -> "Autorenew"
    "reboot recovery" -> "Build"
    "reboot bootloader" -> "Memory"
    "reboot download" -> "Download"
    "reboot -p" -> "PowerSettingsNew"
    "pkill -f com.android.systemui" -> "Refresh"
    "input keyevent 223" -> "Lock"
    "input keyevent 120" -> "Screenshot"
    "input keyevent 187" -> "Layers"
    "input keyevent 3" -> "Home"
    "input keyevent 4" -> "Undo"
    "input keyevent 219" -> "Assistant"
    "cmd statusbar expand-notifications" -> "Notifications"
    "cmd statusbar expand-settings" -> "Settings"
    "input keyevent 85" -> "PlayArrow"
    "input keyevent 87" -> "SkipNext"
    "am start -a android.media.action.STILL_IMAGE_CAMERA" -> "CameraAlt"
    null, "" -> "RadioButtonUnchecked"
    else -> if ("wifi" in cmd) "Wifi" else "Bolt"
}

fun actIcon(name: String): String = cmdIcon(ACTIONS.firstOrNull { it.name == name }?.cmd)
