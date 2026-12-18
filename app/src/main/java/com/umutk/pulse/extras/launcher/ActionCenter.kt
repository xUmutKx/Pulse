package com.umutk.pulse.extras.launcher

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.content.IntentFilter
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AirplanemodeActive
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.BlurCircular
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.ScreenLockRotation
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.ExtraToolActivity
import com.umutk.pulse.Shell
import com.umutk.pulse.tr

/** The Windows 10 Mobile action center: the quick tiles, "Collapse" and the notification area. It opens with a pull down from the top edge. */
object ActionCenter {
    var open by mutableStateOf(false)
    var torch by mutableStateOf(false)
}

/** A quick tile. [state] says whether the thing is on (null: it is not a switch, the tile only opens something). */
internal class QTile(val icon: ImageVector, val en: String, val trName: String, val run: (Context) -> Unit, val state: ((Context) -> Boolean)? = null)

/** True when root or Shizuku can run a command for the app (the tiles then switch things in place; without them they open the settings page). */
private fun privileged(): Boolean = com.umutk.pulse.extras.blackout.Privilege.mode != com.umutk.pulse.extras.blackout.Privilege.Mode.None

/** A tile that is a switch: with root or Shizuku the command [on] / [off] runs at once, else the settings page [fallback] opens. */
private fun toggle(isOn: (Context) -> Boolean, on: String, off: String, fallback: String): (Context) -> Unit = { c ->
    if (!privileged()) settings(fallback)(c)
    else { val now = runCatching { isOn(c) }.getOrDefault(false); Thread { com.umutk.pulse.extras.blackout.Privilege.run(if (now) off else on) }.start() }
}

private fun settingsInt(c: Context, global: Boolean, key: String, def: Int): Int = runCatching { if (global) Settings.Global.getInt(c.contentResolver, key, def) else Settings.System.getInt(c.contentResolver, key, def) }.getOrDefault(def)

private fun wifiOn(c: Context) = runCatching { (c.applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager).isWifiEnabled }.getOrDefault(false)
/** The name of the Wi-Fi network the phone is on (null when it is not on one or the phone does not tell the name: that needs the location permission). */
@Suppress("DEPRECATION")
internal fun wifiName(c: Context): String? = runCatching {
    val wm = c.applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager
    wm.connectionInfo?.ssid?.removeSurrounding("\"")?.takeIf { it.isNotBlank() && it != "<unknown ssid>" && it != "0x" }
}.getOrNull()

private fun saverOn(c: Context) = runCatching { (c.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager).isPowerSaveMode }.getOrDefault(false)

/** Battery saver: written straight to the system when Pulse may write secure settings (adb's WRITE_SECURE_SETTINGS), else with root or Shizuku; only when neither is there the settings page opens. */
private fun batterySaver(c: Context) {
    val to = if (saverOn(c)) 0 else 1
    val done = runCatching { Settings.Global.putInt(c.contentResolver, "low_power", to) }.getOrDefault(false)
    if (done) return
    if (privileged()) { Thread { com.umutk.pulse.extras.blackout.Privilege.run("settings put global low_power $to") }.start(); return }
    settings(Settings.ACTION_BATTERY_SAVER_SETTINGS)(c)
}

private fun btOn(c: Context) = runCatching { android.bluetooth.BluetoothAdapter.getDefaultAdapter()?.isEnabled == true }.getOrDefault(false)
private fun locOn(c: Context) = runCatching { (c.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager).isLocationEnabled }.getOrDefault(false)
private fun dndOn(c: Context) = runCatching { (c.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager).currentInterruptionFilter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL }.getOrDefault(false)
private fun airOn(c: Context) = settingsInt(c, true, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
private fun dataOn(c: Context) = settingsInt(c, true, "mobile_data", 1) == 1
private fun autoBrightOn(c: Context) = settingsInt(c, false, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == 1
private fun rotationLocked(c: Context) = settingsInt(c, false, Settings.System.ACCELEROMETER_ROTATION, 1) == 0

private fun settings(a: String): (Context) -> Unit = { c -> runCatching { c.startActivity(Intent(a).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

/** Flips airplane mode in place when the phone gives Pulse root or Shizuku; without them the settings page opens, as Android does not let an app switch it. */
private fun airplane(c: Context) {
    if (Shell.root != true && Shell.shizuku != 2) return settings(Settings.ACTION_AIRPLANE_MODE_SETTINGS)(c)
    val on = Settings.Global.getInt(c.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
    Thread { Shell.run("cmd connectivity airplane-mode ${if (on) "disable" else "enable"}") }.start()
}

internal val QUICK = listOf(
    QTile(Icons.Outlined.SignalCellularAlt, "Cellular", "Hücresel", toggle(::dataOn, "svc data enable", "svc data disable", Settings.ACTION_WIRELESS_SETTINGS), ::dataOn),
    QTile(Icons.Outlined.WifiTethering, "Mobile hotspot", "Mobil erişim noktası", settings("android.settings.TETHER_SETTINGS")),
    QTile(Icons.Outlined.NightsStay, "Quiet hours", "Sessiz saatler", toggle(::dndOn, "cmd notification set_dnd on", "cmd notification set_dnd off", Settings.ACTION_SOUND_SETTINGS), ::dndOn),
    QTile(Icons.Outlined.BrightnessAuto, "Automatic", "Otomatik", toggle(::autoBrightOn, "settings put system screen_brightness_mode 1", "settings put system screen_brightness_mode 0", Settings.ACTION_DISPLAY_SETTINGS), ::autoBrightOn),
    QTile(Icons.Outlined.VpnKey, "VPN", "VPN", settings(Settings.ACTION_VPN_SETTINGS)),
    QTile(Icons.Outlined.LocationOn, "Location", "Konum", toggle(::locOn, "cmd location set-location-enabled true", "cmd location set-location-enabled false", Settings.ACTION_LOCATION_SOURCE_SETTINGS), ::locOn),
    QTile(Icons.Outlined.AirplanemodeActive, "Airplane mode", "Uçak modu", ::airplane, ::airOn),
    QTile(Icons.Outlined.CameraAlt, "Camera", "Kamera", { c -> runCatching { c.startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }),
    QTile(Icons.Outlined.QrCode2, "QR reader", "QR okuyucu", { c -> com.umutk.pulse.features.startQrReader(c) }),
    QTile(Icons.Outlined.Cast, "Connect", "Bağlan", settings(Settings.ACTION_CAST_SETTINGS)),
    // Pulse's own screen recorder, in a window of the launcher (or its own screen when windows are off)
    QTile(Icons.Outlined.FiberManualRecord, "Screen recorder", "Ekran kaydı", { c -> openDesktopItem(c, "pulse:x:screenrec", "win11") }),
    // Pulse's own tiles of the phone's quick settings, here too: they work at once (no settings page)
    QTile(Icons.Outlined.BlurCircular, "Motion cues", "Hareket noktaları", { c -> com.umutk.pulse.MotionCueService.toggle(c) }, { com.umutk.pulse.MotionCueService.running }),
    QTile(Icons.Outlined.HourglassEmpty, "Floating timer", "Yüzen zamanlayıcı", { c -> if (com.umutk.pulse.features.FloatingTimer.showing) com.umutk.pulse.features.FloatingTimer.hide(c) else com.umutk.pulse.features.FloatingTimer.show(c) }, { com.umutk.pulse.features.FloatingTimer.showing }),
    QTile(Icons.Outlined.TouchApp, "Auto clicker", "Otomatik tıklayıcı", { c ->
        val sv = com.umutk.pulse.features.AutoClickService.instance
        if (sv != null) sv.tileToggle() else com.umutk.pulse.features.A11yRepair.enableOrOpen(c, "com.umutk.pulse.features.AutoClickService") { com.umutk.pulse.features.AutoClickService.instance?.tileToggle() }
    }, { com.umutk.pulse.features.AutoClickService.instance != null && com.umutk.pulse.features.AutoClick.running }),
    QTile(Icons.Outlined.BatterySaver, "Battery saver", "Pil tasarrufu", ::batterySaver, ::saverOn),
    QTile(Icons.Outlined.FlashlightOn, "Flashlight", "El feneri", state = { ActionCenter.torch }, run = { c ->
        runCatching {
            val m = c.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = m.cameraIdList.first()
            ActionCenter.torch = !ActionCenter.torch
            if (android.os.Build.VERSION.SDK_INT >= 23) m.setTorchMode(id, ActionCenter.torch)
        }
    }),
    QTile(Icons.Outlined.StickyNote2, "Note", "Not", { c -> runCatching { c.startActivity(Intent(c, ExtraToolActivity::class.java).putExtra("route", "notes").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }),
    QTile(Icons.Outlined.Wifi, "Wi-Fi", "Wi-Fi", toggle(::wifiOn, "svc wifi enable", "svc wifi disable", Settings.ACTION_WIFI_SETTINGS), ::wifiOn),
    QTile(Icons.Outlined.Bluetooth, "Bluetooth", "Bluetooth", toggle(::btOn, "svc bluetooth enable", "svc bluetooth disable", Settings.ACTION_BLUETOOTH_SETTINGS), ::btOn),
    QTile(Icons.Outlined.ScreenLockRotation, "Rotation lock", "Döndürme kilidi", toggle(::rotationLocked, "settings put system accelerometer_rotation 0", "settings put system accelerometer_rotation 1", Settings.ACTION_DISPLAY_SETTINGS), ::rotationLocked),
    // with root or Shizuku these work in place; without them the matching page of the phone opens
    QTile(Icons.Outlined.Screenshot, "Screenshot", "Ekran görüntüsü", { c ->
        if (privileged()) Thread { Thread.sleep(400); com.umutk.pulse.extras.blackout.Privilege.run("input keyevent 120") }.start()
        else android.widget.Toast.makeText(c, tr("Needs root or Shizuku", "Root veya Shizuku gerekir"), android.widget.Toast.LENGTH_SHORT).show()
    }),
    QTile(Icons.Outlined.Dns, "Private DNS", "Özel DNS", { c ->
        val on = runCatching { Settings.Global.getString(c.contentResolver, "private_dns_mode") }.getOrNull() == "hostname"
        if (!privileged()) settings(Settings.ACTION_WIRELESS_SETTINGS)(c)
        else Thread { com.umutk.pulse.extras.blackout.Privilege.run(if (on) "settings put global private_dns_mode opportunistic" else "settings put global private_dns_mode hostname") }.start()
    }, { c -> runCatching { Settings.Global.getString(c.contentResolver, "private_dns_mode") }.getOrNull() == "hostname" }),
    QTile(Icons.Outlined.DarkMode, "Dark mode", "Koyu mod", { c ->
        val dark = (c.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        if (!privileged()) settings(Settings.ACTION_DISPLAY_SETTINGS)(c) else Thread { com.umutk.pulse.extras.blackout.Privilege.run(if (dark) "cmd uimode night no" else "cmd uimode night yes") }.start()
    }, { c -> (c.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES }),
    QTile(Icons.Outlined.Nfc, "NFC", "NFC", settings(Settings.ACTION_NFC_SETTINGS), { c -> runCatching { android.nfc.NfcAdapter.getDefaultAdapter(c)?.isEnabled == true }.getOrDefault(false) }),
    QTile(Icons.Outlined.Sync, "Sync", "Eşitleme", { c ->
        runCatching { val on = android.content.ContentResolver.getMasterSyncAutomatically(); android.content.ContentResolver.setMasterSyncAutomatically(!on) }
            .onFailure { runCatching { c.startActivity(android.content.Intent(Settings.ACTION_SYNC_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }, { runCatching { android.content.ContentResolver.getMasterSyncAutomatically() }.getOrDefault(false) }),
    QTile(Icons.Outlined.Settings, "All settings", "Tüm ayarlar", settings(Settings.ACTION_SETTINGS)),
)

/** A strip along the top edge that opens the action center when it is pulled down. */
@Composable
fun ActionCenterHandle(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(28.dp).pointerInput(Unit) {
        var total = 0f
        detectVerticalDragGestures(onDragStart = { total = 0f }, onDragEnd = { if (total > 60f) ActionCenter.open = true }) { _, d -> total += d }
    })
}

/** The panel itself, over the whole screen; black, the grey tiles four to a row. */
@Composable
fun ActionCenterPanel() {
    if (!ActionCenter.open) return
    val c = LocalContext.current
    val teal = Color(0xFF00B7C3)
    val battery = remember(ActionCenter.open) {
        c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let { i -> i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1) } ?: 0
    }
    Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().pointerInput(Unit) {
        var total = 0f
        detectVerticalDragGestures(onDragStart = { total = 0f }, onDragEnd = { if (total < -60f) ActionCenter.open = false }) { _, d -> total += d }
    }.padding(horizontal = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp), horizontalArrangement = Arrangement.End) { Text("$battery%", color = Color(0xFFBBBBBB), fontSize = 14.sp) }
        QUICK.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { t ->
                    val on = runCatching { t.state?.invoke(c) == true }.getOrDefault(false)
                    Column(Modifier.weight(1f).aspectRatio(1.1f).background(if (on) teal else Color(0xFF2D2D2D)).clickable { t.run(c) }.padding(8.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Icon(t.icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
                        Text(tr(t.en, t.trName), color = Color.White, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.End) {
            Text(tr("Collapse", "Daralt") + " ⌃", color = teal, fontSize = 16.sp, modifier = Modifier.clickable { ActionCenter.open = false }.padding(8.dp))
        }
        WpNotifications(c)
        Box(Modifier.fillMaxWidth().height(24.dp).background(teal).clickable { ActionCenter.open = false }, contentAlignment = Alignment.Center) {
            Text("═", color = Color.White, fontSize = 14.sp)
        }
    }
}

/**
 * The notifications of the Windows Phone action centre: the newest first, the app's name small above the title, a tap opens the app. They come from the
 * notification history, which keeps them while it is switched on (Settings > Notification history).
 */
@Composable
private fun ColumnScope.WpNotifications(c: Context) {
    val entries by com.umutk.pulse.extras.notifhist.NotifHist.entries.collectAsState()
    val on = com.umutk.pulse.extras.notifhist.NotifHist.enabled(c)
    if (!on) Text(tr("Notifications are not kept yet. Turn on Notification history in Settings.", "Bildirimler henüz tutulmuyor. Ayarlar'dan Bildirim geçmişini aç."),
        color = Color(0xFFCCCCCC), fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp, top = 16.dp))
    else if (entries.isEmpty()) Text(tr("No notifications", "Bildirim yok"), color = Color(0xFFCCCCCC), fontSize = 18.sp, modifier = Modifier.padding(start = 10.dp, top = 24.dp))
    else androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp)) {
        items(entries.take(40)) { e ->
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 10.dp).clickable {
                c.packageManager.getLaunchIntentForPackage(e.pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let { if (!com.umutk.pulse.applock.AppLockGate.start(c, e.pkg, it)) c.startActivity(it) }
                ActionCenter.open = false
            }) {
                Text(e.app, color = Color(0xFF00B7C3), fontSize = 12.sp, maxLines = 1)
                if (e.title.isNotBlank()) Text(e.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (e.text.isNotBlank()) Text(e.text, color = Color(0xFFBBBBBB), fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        item {
            Text(tr("Clear all", "Tümünü temizle"), color = Color(0xFF00B7C3), fontSize = 15.sp, modifier = Modifier.clickable { com.umutk.pulse.extras.notifhist.NotifHist.clear(c) }.padding(10.dp))
        }
    }
}
