@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.umutk.pulse.extras.aone

import androidx.compose.material3.Text
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.sharp.*
import androidx.compose.material.icons.twotone.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/** key: kanca tarafında tile adında aranan anahtar; match: virgülle ayrılmış parçalar. */
private class QsTile(val key: String, val name: String, val match: String, val v: List<ImageVector>)

private val QS_STYLES = listOf("Yuvarlak", "Çizgili", "Dolu", "Keskin", "İki ton")

private val QS_ICON_TILES by lazy {
    listOf(
        QsTile("wifi", "Wi-Fi", "wifi,internet", listOf(Icons.Rounded.Wifi, Icons.Outlined.Wifi, Icons.Filled.Wifi, Icons.Sharp.Wifi, Icons.TwoTone.Wifi)),
        QsTile("bt", "Bluetooth", "bluetooth,bt", listOf(Icons.Rounded.Bluetooth, Icons.Outlined.Bluetooth, Icons.Filled.Bluetooth, Icons.Sharp.Bluetooth, Icons.TwoTone.Bluetooth)),
        QsTile("sound", "Ses modu", "soundmode,sound,ringer", listOf(Icons.Rounded.VolumeUp, Icons.Outlined.VolumeUp, Icons.Filled.VolumeUp, Icons.Sharp.VolumeUp, Icons.TwoTone.VolumeUp)),
        QsTile("rot", "Döndürme", "rotation,rotate", listOf(Icons.Rounded.ScreenRotation, Icons.Outlined.ScreenRotation, Icons.Filled.ScreenRotation, Icons.Sharp.ScreenRotation, Icons.TwoTone.ScreenRotation)),
        QsTile("torch", "El feneri", "flashlight,torch", listOf(Icons.Rounded.FlashlightOn, Icons.Outlined.FlashlightOn, Icons.Filled.FlashlightOn, Icons.Sharp.FlashlightOn, Icons.TwoTone.FlashlightOn)),
        QsTile("plane", "Uçak modu", "airplane,flight", listOf(Icons.Rounded.Flight, Icons.Outlined.Flight, Icons.Filled.Flight, Icons.Sharp.Flight, Icons.TwoTone.Flight)),
        QsTile("data", "Mobil veri", "mobiledata,cell,data", listOf(Icons.Rounded.SwapVert, Icons.Outlined.SwapVert, Icons.Filled.SwapVert, Icons.Sharp.SwapVert, Icons.TwoTone.SwapVert)),
        QsTile("power", "Güç tasarrufu", "powersaving,battery,saver", listOf(Icons.Rounded.BatterySaver, Icons.Outlined.BatterySaver, Icons.Filled.BatterySaver, Icons.Sharp.BatterySaver, Icons.TwoTone.BatterySaver)),
        QsTile("dnd", "Rahatsız etme", "dnd,donotdisturb,zen", listOf(Icons.Rounded.DoNotDisturbOn, Icons.Outlined.DoNotDisturbOn, Icons.Filled.DoNotDisturbOn, Icons.Sharp.DoNotDisturbOn, Icons.TwoTone.DoNotDisturbOn)),
        QsTile("loc", "Konum", "location,gps", listOf(Icons.Rounded.LocationOn, Icons.Outlined.LocationOn, Icons.Filled.LocationOn, Icons.Sharp.LocationOn, Icons.TwoTone.LocationOn)),
        QsTile("nfc", "NFC", "nfc", listOf(Icons.Rounded.Nfc, Icons.Outlined.Nfc, Icons.Filled.Nfc, Icons.Sharp.Nfc, Icons.TwoTone.Nfc)),
        QsTile("hot", "Erişim noktası", "hotspot,tether,mobileap", listOf(Icons.Rounded.WifiTethering, Icons.Outlined.WifiTethering, Icons.Filled.WifiTethering, Icons.Sharp.WifiTethering, Icons.TwoTone.WifiTethering)),
        QsTile("eye", "Göz konforu", "bluelight,eyecomfort,night", listOf(Icons.Rounded.RemoveRedEye, Icons.Outlined.RemoveRedEye, Icons.Filled.RemoveRedEye, Icons.Sharp.RemoveRedEye, Icons.TwoTone.RemoveRedEye)),
        QsTile("dark", "Karanlık mod", "dark,uimode", listOf(Icons.Rounded.DarkMode, Icons.Outlined.DarkMode, Icons.Filled.DarkMode, Icons.Sharp.DarkMode, Icons.TwoTone.DarkMode)),
        QsTile("rec", "Ekran kaydı", "record", listOf(Icons.Rounded.Videocam, Icons.Outlined.Videocam, Icons.Filled.Videocam, Icons.Sharp.Videocam, Icons.TwoTone.Videocam)),
        QsTile("share", "Quick Share", "quickshare,share", listOf(Icons.Rounded.Share, Icons.Outlined.Share, Icons.Filled.Share, Icons.Sharp.Share, Icons.TwoTone.Share)),
        QsTile("sync", "Eşitleme", "sync", listOf(Icons.Rounded.Sync, Icons.Outlined.Sync, Icons.Filled.Sync, Icons.Sharp.Sync, Icons.TwoTone.Sync)),
    )
}

/** Vektör simgeyi beyaz PNG'ye çizer (kanca SystemUI içinde bunu kullanır). */
private fun render(v: ImageVector, size: Int = 96): Bitmap {
    val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(b)
    c.scale(size / v.viewportWidth, size / v.viewportHeight)
    fun draw(n: VectorNode) {
        when (n) {
            is VectorGroup -> n.forEach(::draw)
            is VectorPath -> c.drawPath(PathParser().addPathNodes(n.pathData).toPath().asAndroidPath(),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = -1; alpha = (n.fillAlpha * 255).toInt() })
        }
    }
    draw(v.root)
    return b
}

private fun encode(b: Bitmap) = ByteArrayOutputStream().let { o -> b.compress(Bitmap.CompressFormat.PNG, 100, o); Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP) }
private fun decode(s: String) = runCatching { Base64.decode(s, Base64.NO_WRAP).let { BitmapFactory.decodeByteArray(it, 0, it.size) } }.getOrNull()

/** One of the styles, drawn as it lands in the panel. */
@Composable
private fun VecIcon(v: ImageVector, tint: Color) = Image(v, null, Modifier.size(24.dp), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(tint))

/** The five drawing styles of a tile side by side. */
@Composable
private fun StyleRow(v: List<ImageVector>, onPick: (Int) -> Unit) = Row(Modifier.fillMaxWidth()) {
    QS_STYLES.forEachIndexed { i, s ->
        Column(Modifier.weight(1f).clip(boxShape()).clickable { onPick(i) }.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF333336)), Alignment.Center) { VecIcon(v[i], Color.White) }
            Text(tl(s), fontSize = 10.sp, maxLines = 1, color = Cs.onSurface)
        }
    }
}

@Composable
fun QsIconSection() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { ctx.hookPrefs() }
    var on by remember { mutableStateOf(prefs.getBoolean("qs_icons", false)) }
    var icons by remember { mutableStateOf(QS_ICON_TILES.mapNotNull { t -> prefs.getString("qsi_${t.key}", null)?.let { t.key to it } }.toMap()) }
    var sel by remember { mutableStateOf<String?>(null) }

    fun save(m: Map<String, String>) {
        icons = m
        prefs.edit().apply {
            QS_ICON_TILES.forEach { t -> m[t.key]?.let { putString("qsi_${t.key}", it) } ?: remove("qsi_${t.key}") }
            putString("qsi_match", QS_ICON_TILES.filter { it.key in m }.joinToString(";") { it.key + "=" + it.match })
            putBoolean("qs_icons", m.isNotEmpty()); on = m.isNotEmpty()
        }.apply()
        Restart.need("sui_qsicons")
    }
    fun pack(i: Int) = scope.launch { save(withContext(Dispatchers.Default) { QS_ICON_TILES.associate { it.key to encode(render(it.v[i])) } }) }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val key = sel
        if (uri != null && key != null) scope.launch {
            val b = withContext(Dispatchers.IO) { ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } }
            if (b != null) save(icons + (key to encode(Bitmap.createScaledBitmap(b, 96, 96, true))))
        }
    }

    Sec("Panel simgeleri") {
        Hint("Hızlı panel kutucuklarının simgelerini değiştirir (LSPosed).")
        StyleRow(QS_ICON_TILES[0].v) { pack(it) }
        Spacer(Modifier.height(8.dp))
        QS_ICON_TILES.chunked(5).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                row.forEach { t ->
                    Column(Modifier.weight(1f).clickable { sel = if (sel == t.key) null else t.key }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(46.dp).clip(CircleShape).background(if (sel == t.key) Hot else Color(0xFF333336)), Alignment.Center) {
                            val custom = remember(icons[t.key]) { icons[t.key]?.let(::decode)?.asImageBitmap() }
                            if (custom != null) Image(custom, t.name, Modifier.size(24.dp)) else VecIcon(t.v[0], Color(0xFFAAAAAA))
                        }
                        Text(tl(t.name), fontSize = 9.sp, maxLines = 1)
                    }
                }
                repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        QS_ICON_TILES.firstOrNull { it.key == sel }?.let { t ->
            Text(tl(t.name))
            StyleRow(t.v) { i -> scope.launch { save(icons + (t.key to encode(render(t.v[i])))) } }
            ActRow {
                ActBtn("Resmimi seç") { pick.launch("image/*") }
                if (t.key in icons) ActBtn("Varsayılan") { save(icons - t.key) }
            }
        }
        if (on) NOutlined("Tüm simgeleri varsayılana döndür", Modifier.fillMaxWidth()) { save(emptyMap()) }
        NOutlined("SystemUI'ı yeniden başlat", Modifier.fillMaxWidth()) { scope.launch { Root.exec(REFRESH_ONEUI) } }
    }
}
