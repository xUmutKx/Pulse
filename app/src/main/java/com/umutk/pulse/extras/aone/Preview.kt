package com.umutk.pulse.extras.aone

import androidx.compose.material3.Text
import com.umutk.pulse.PButton
import com.umutk.pulse.PChip
import com.umutk.pulse.PSwitch
import com.umutk.pulse.WinAlert
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.graphics.luminance
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Ayar detay penceresi: tam açılır, açıklama + ayara özel canlı önizleme + anahtar. */
@Composable
fun InfoSheet(title: String, info: Info, checked: Boolean?, onChange: (Boolean) -> Unit, onDismiss: () -> Unit) {
    val key = remember(info) { INFO.entries.firstOrNull { it.value === info }?.key ?: title }
    var demo by remember { mutableStateOf(checked ?: true) }
    var auto by remember { mutableStateOf(true) }
    LaunchedEffect(auto) { while (auto) { delay(1600); demo = !demo } }
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(tl(title)) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(info.text, Modifier.fillMaxWidth(), color = Cs.onSurface, style = Ty.bodyMedium)
                Spacer(Modifier.height(12.dp))
                PhonePreview(info.p, demo, key)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PChip(!demo, if (L.en) "Before" else "Önce") { auto = false; demo = false }
                    PChip(demo, if (L.en) "After" else "Sonra") { auto = false; demo = true }
                    if (checked != null) {
                        Spacer(Modifier.width(12.dp))
                        PSwitch(checked, { onChange(it); auto = false; demo = it })
                    }
                }
            }
        },
        confirmButton = { PButton(tl("KAPAT"), onClick = onDismiss) },
    )
}

/** What the change is marked with on the drawn phone: the look's accent, or a blue when the accent is as light or dark as the drawing itself. */
private val NRed: Color get() = Hot.let { if (it.luminance() > .6f || it.luminance() < .04f) Color(0xFF3E91FF) else it }
private val Mono: FontFamily = FontFamily.Monospace

// ───────── küçük yapı taşları ─────────
@Composable private fun Bx(w: Int, h: Int, c: Color, r: Int = 4, m: Modifier = Modifier) = Box(m.size(w.dp, h.dp).clip(RoundedCornerShape(r.dp)).background(c))
@Composable private fun T(s: String, size: Int = 8, c: Color = Color.White, mono: Boolean = true, m: Modifier = Modifier) =
    Text(tl(s), color = c, fontSize = size.sp, fontFamily = if (mono) Mono else FontFamily.Default, modifier = m, maxLines = 1)
@Composable private fun Ic(v: String, size: Int = 14, c: Color = Color.White, m: Modifier = Modifier) = AGlyph(v, null, m, c, size.dp)
private val Card = Color(0xFF1C1C1C)
private val Tile = Color(0xFF2A2A2A)

/** Ayara özel telefon sahnesi. [k] = Türkçe başlık anahtarı, [on] = sonra/önce. */
@Composable
fun PhonePreview(p: P, on: Boolean, k: String = "") {
    val cs = Cs
    val pulse by rememberInfiniteTransition(label = "pv").animateFloat(0.35f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "pl")
    val hl = NRed.copy(alpha = pulse)
    val t by animateFloatAsState(if (on) 1f else 0f, tween(450), label = "t")
    val dim = Color.White.copy(alpha = .18f)
    val hideStatus = (k in setOf("Durum çubuğunu otomatik gizle", "Tam ekranı zorla", "Ekran perdesi")) && on
    val hideNav = if (k == "Hareket ipucu çubuğu (Samsung)") !on else (k in setOf("Gezinme çubuğunu otomatik gizle", "Tam ekranı zorla", "Ekran perdesi")) && on

    Box(Modifier.width(184.dp).height(360.dp)) {
        val keyHl = p == P.KEYS
        val sideA = if (keyHl) (if (on) 1f else .35f) else .2f
        Bx(4, 46, if (keyHl && (k.contains("Ses") || k.contains("Uzun bas"))) hl else cs.onSurface.copy(sideA), 2, Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = 74.dp))
        Bx(4, 28, if (keyHl && !k.contains("Ses")) hl else cs.onSurface.copy(sideA), 2, Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = 132.dp))
        val rot = when (k) { "Otomatik döndürme" -> 90f * t; "Tüm döndürme açılarına izin ver" -> 180f * t; else -> 0f }
        Column(
            Modifier.padding(end = 4.dp).fillMaxSize().rotate(rot).clip(RoundedCornerShape(28.dp)).background(Color.Black)
                .border(2.dp, cs.outline, RoundedCornerShape(28.dp)).padding(9.dp)
        ) {
            if (p == P.BACK) { BackOfPhone(t, hl); return@Column }
            val sbA by animateFloatAsState(if (hideStatus) 0f else 1f, tween(400), label = "sb")
            Box(Modifier.alpha(sbA)) { StatusBar(p, on, k, hl) }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.weight(1f).fillMaxWidth()) { Scene(p, on, t, k, hl, dim) }
            val navA by animateFloatAsState(if (hideNav) 0f else 1f, tween(400), label = "nav")
            Box(Modifier.fillMaxWidth().height(16.dp).then(if (p == P.NAV) Modifier.border(1.dp, hl, RoundedCornerShape(6.dp)) else Modifier),
                contentAlignment = Alignment.Center) {
                when (k) {
                    "Gezinme tuş sırası: geri sağda" -> Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                        if (on) { Ic("Menu", 10); Ic("CropSquare", 10); Ic("ChevronLeft", 12, NRed) }
                        else { Ic("ChevronLeft", 12); Ic("CropSquare", 10); Ic("Menu", 10) }
                    }
                    "Klavye gizle butonu (Samsung)" -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Spacer(Modifier.width(12.dp)); Bx(44, 4, Color.White.copy(.8f), 2)
                        if (on) Ic("KeyboardHide", 12, NRed) else Spacer(Modifier.width(12.dp))
                    }
                    else -> Bx(48, 4, Color.White.copy(.8f * navA), 2)
                }
            }
        }
    }
}

@Composable
private fun StatusBar(p: P, on: Boolean, k: String, hl: Color) {
    val clock = when (k) {
        "Saniyeyi göster" -> if (on) "12:34:56" else "12:34"
        "24 saat biçimi" -> if (on) "14:34" else "2:34 PM"
        else -> "12:34"
    }
    Row(
        Modifier.fillMaxWidth().height(18.dp).then(if (p == P.STATUS) Modifier.border(1.dp, hl, RoundedCornerShape(6.dp)) else Modifier).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        T(clock, 8)
        if (k == "Bildirim ikonları (Samsung)") Row(Modifier.padding(start = 4.dp)) {
            if (on) listOf(Color(0xFF25D366), Color(0xFFE1306C), Color(0xFF1DA1F2)).forEach { Bx(7, 7, it, 2, Modifier.padding(end = 2.dp)) } else T("•3", 7)
        }
        if (k == "Ağ hızı (Samsung)" && on) T(" ↓2.4MB/s", 7, NRed)
        Spacer(Modifier.weight(1f))
        if (k == "Kamera deliğini doldur (UDC)") Box(Modifier.size(8.dp).clip(CircleShape).background(if (on) Color.Black else Color(0xFF333333)).border(1.dp, if (on) Color.Black else Color.Gray, CircleShape))
        Spacer(Modifier.weight(1f))
        repeat(if (k == "Simple Indicator") (if (on) 1 else 4) else 3) { Box(Modifier.padding(start = 3.dp).size(5.dp).clip(CircleShape).background(Color.White.copy(.7f))) }
        Box(Modifier.padding(start = 4.dp).size(13.dp, 7.dp).border(1.dp, Color.White, RoundedCornerShape(2.dp)).padding(1.dp)) { Bx(8, 5, Color.White, 1) }
        if ((k == "Pil yüzdesi" && on) || k == "Daha fazla pil bilgisi") T(" 85%", 7)
    }
}

@Composable
private fun Scene(p: P, on: Boolean, t: Float, k: String, hl: Color, dim: Color) {
    if (HookScene(on, k, hl)) return
    when (p) {
        P.STATUS -> StatusScene(on, t, k, dim)
        P.NOTIF -> NotifScene(on, t, k, hl)
        P.QS -> QsScene(on, t, k, hl)
        P.LOCK -> LockScene(on, t, k, hl)
        P.SCREEN -> ScreenScene(on, t, k, hl, dim)
        P.CAMERA -> CameraScene(on, t, k, hl)
        P.VOLUME, P.KEYS -> SoundScene(on, t, k, hl, dim)
        P.BATTERY -> BatteryScene(on, t, k, hl)
        P.WINDOW -> WindowScene(on, t, k, hl)
        P.THERMAL -> Center { Thermo(t, hl); T(if (on) "37°C" else "46°C", 12, m = Modifier.padding(top = 6.dp)); T(tl(k).take(28), 7, Color.White.copy(.6f), false) }
        P.MEMORY -> MemoryScene(t, k, hl)
        P.NAV -> NavScene(on, t, k, dim)
        else -> Box(Modifier.fillMaxSize()) { AppGrid(Color.White.copy(.25f + .5f * t), badges = (k == "Bildirim noktaları" && on)) }
    }
}

@Composable private fun Center(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, content = content)

@Composable
private fun StatusScene(on: Boolean, t: Float, k: String, dim: Color) {
    Box(Modifier.fillMaxSize()) {
        AppGrid(dim)
        when (k) {
            "Çift dokunarak kapat (Samsung)" -> {
                Row(Modifier.align(Alignment.TopCenter).alpha(1f - t)) { Ic("TouchApp", 18, NRed); Ic("TouchApp", 18, NRed) }
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = t)))
            }
            "Durum çubuğunu otomatik gizle" -> if (on) T("↑", 14, NRed, m = Modifier.align(Alignment.TopCenter))
        }
    }
}

@Composable
private fun NotifScene(on: Boolean, t: Float, k: String, hl: Color) {
    Box(Modifier.fillMaxSize()) {
        if (k == "Açılır bildirimler") {
            AppGrid(Color.White.copy(.15f))
            NotifCard(Modifier.align(Alignment.TopCenter).offset(y = (-60 + 60 * t).dp).alpha(t), hl, "WhatsApp", banner = true)
            return@Box
        }
        Column {
            when (k) {
                "Bildirim gruplamayı kapat" -> if (on) repeat(3) { NotifCard(Modifier.padding(bottom = 4.dp), if (it == 0) hl else null, "Mesaj ${it + 1}") }
                    else Box { NotifCard(Modifier.padding(top = 8.dp, start = 6.dp).alpha(.4f), null, ""); NotifCard(Modifier.padding(top = 4.dp, start = 3.dp).alpha(.6f), null, ""); NotifCard(Modifier, hl, "3 mesaj") }
                "Bildirim geçmişi" -> { T(if (on) "Son 24 saat" else "", 7, NRed); repeat(4) { NotifCard(Modifier.padding(bottom = 4.dp).alpha(if (on) .5f + .1f * it else if (it == 0) 1f else 0f), if (it == 0) hl else null, "Silindi ${it + 1}") } }
                "Bildirim ertele" -> NotifCard(Modifier, hl, "Hatırlatıcı") { if (on) Ic("Snooze", 12, NRed) }
                "Notification Multi-Window" -> {
                    NotifCard(Modifier, hl, "Mesajlar") { if (on) Ic("OpenInNew", 12, NRed) }
                    if (on) Bx(90, 110, Card, 10, Modifier.padding(top = 10.dp).border(1.dp, NRed, RoundedCornerShape(10.dp)))
                }
                "Tüm sistem bildirim kategorilerini kapatılabilir yap" -> repeat(3) { i ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(8.dp)).background(Card).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        T("Sistem ${i + 1}", 7); Spacer(Modifier.weight(1f)); Bx(18, 10, if (on) NRed else Tile, 5)
                    }
                }
                "FCM ağ sınırını kaldır" -> { NotifCard(Modifier, hl, "Gmail · " + if (on) "şimdi" else "12 dk önce"); Ic("Cloud", 22, if (on) NRed else Color.Gray, Modifier.padding(top = 10.dp)) }
                else -> repeat(3) { NotifCard(Modifier.padding(bottom = 4.dp), if (it == 0) hl else null, "Bildirim", expanded = it == 0 && t > .5f) }
            }
        }
    }
}

@Composable
private fun NotifCard(m: Modifier, border: Color?, title: String, banner: Boolean = false, expanded: Boolean = false, extra: @Composable () -> Unit = {}) {
    Column(m.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Card).then(if (border != null) Modifier.border(1.dp, border, RoundedCornerShape(10.dp)) else Modifier).padding(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Bx(10, 10, Color(0xFF25D366), 3); T(" $title", 7, mono = false); Spacer(Modifier.weight(1f)); extra() }
        Spacer(Modifier.height(3.dp)); Bx(100, 3, Color.White.copy(.4f), 1)
        if (expanded || banner) repeat(if (banner) 1 else 3) { Spacer(Modifier.height(3.dp)); Bx(120, 3, Color.White.copy(.3f), 1) }
    }
}

@Composable
private fun QsScene(on: Boolean, t: Float, k: String, hl: Color) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF151515)).border(1.dp, hl, RoundedCornerShape(14.dp)).padding(9.dp)) {
        if (k == "Monet · sistem paleti") { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(NRed, Color(0xFFFF8A80), Color(0xFF5D1A1A)).forEach { Bx(30, 30, if (on) it else Tile, 15) } }; Spacer(Modifier.height(8.dp)) }
        val flash = k == "Düşük pilde feneri engelleme"
        repeat(3) { r -> Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(4) { c ->
                val act = (r * 4 + c) % 3 == 0 && t > .5f
                Box(Modifier.size(28.dp).clip(CircleShape).background(if (act || (flash && r == 0 && c == 0 && on)) NRed else Tile), contentAlignment = Alignment.Center) {
                    if (flash && r == 0 && c == 0) Ic("FlashlightOn", 12)
                }
            }
        } }
        if (flash) T(if (on) "Pil 4% · fener açık" else "Pil 4% · fener kapalı", 7, if (on) NRed else Color.Gray)
        Box(Modifier.fillMaxWidth().height(9.dp).clip(CircleShape).background(Tile)) { Box(Modifier.fillMaxWidth(0.3f + 0.5f * t).fillMaxHeight().clip(CircleShape).background(Color.White)) }
    }
}

@Composable
private fun LockScene(on: Boolean, t: Float, k: String, hl: Color) {
    val aod = k == "Always On Display (Samsung)"
    val wake = k == "Kaldırınca uyandır" || k == "Çift dokunarak uyandır"
    Box(Modifier.fillMaxSize().border(1.dp, hl, RoundedCornerShape(12.dp))) {
        Column(Modifier.fillMaxSize().alpha(when { aod -> .35f + .3f * t; wake -> .1f + .9f * t; else -> 1f }), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(26.dp))
            T("12:34", 32)
            T("Pzt 21 Ara", 8, Color.White.copy(.6f))
            Spacer(Modifier.height(10.dp))
            if (k == "Kilit ekranında bildirimler") repeat(2) { NotifCard(Modifier.padding(horizontal = 6.dp, vertical = 2.dp).alpha(t), null, "Mesaj") }
            Spacer(Modifier.weight(1f))
            when (k) {
                "Kilit ekranında acil arama butonunu gizle" -> T("Acil arama", 8, Color.White.copy(1f - t), false)
                "72 saatte bir PIN sorma" -> if (on) Ic("Fingerprint", 34, NRed)
                    else Column(horizontalAlignment = Alignment.CenterHorizontally) { T("PIN gerekli", 7, Color.Gray, false)
                        repeat(3) { Row { repeat(3) { Bx(16, 16, Tile, 8, Modifier.padding(2.dp)) } } } }
                "Ekran kilidi sesi" -> Ic(if (on) "VolumeUp" else "VolumeOff", 20, if (on) NRed else Color.Gray)
            }
            Spacer(Modifier.height(16.dp))
        }
        if (wake) Ic(if (k.startsWith("Çift")) "TouchApp" else "PanTool", 26, NRed, Modifier.align(Alignment.BottomCenter).padding(bottom = 30.dp).alpha(1f - t))
    }
}

@Composable
private fun ScreenScene(on: Boolean, t: Float, k: String, hl: Color, dim: Color) {
    val inf = rememberInfiniteTransition(label = "sc")
    val x by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Reverse), label = "x")
    Box(Modifier.fillMaxSize().border(1.dp, hl, RoundedCornerShape(10.dp))) {
        when (k) {
            "Yenileme hızı", "Geliştirici: “En yüksek yenileme hızını zorla”" -> Center {
                Box(Modifier.width(130.dp).height(40.dp)) {
                    val ghosts = if (on) 6 else 2
                    repeat(ghosts) { g -> Box(Modifier.offset(x = (110 * x - g * (if (on) 4 else 14)).coerceAtLeast(0f).dp, y = 12.dp).size(16.dp).alpha(1f - g / ghosts.toFloat()).clip(CircleShape).background(NRed)) }
                }
                T(if (on) "120 Hz" else "60 Hz", 14)
            }
            "Ekran zaman aşımı" -> Center { CircularProgressIndicator(progress = { 1f - x }, color = NRed, trackColor = Tile, modifier = Modifier.size(60.dp)); T(if (on) "10 dk" else "30 sn", 10, m = Modifier.padding(top = 6.dp)) }
            "Ekranı açık tut", "Şarjda uyanık kal" -> {
                AppGrid(Color.White.copy(.5f)); Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (on) 0f else .85f * x)))
                Ic(if (on) "Visibility" else "Bedtime", 22, NRed, Modifier.align(Alignment.Center))
            }
            "Ekran perdesi" -> { AppGrid(Color.White.copy(.5f)); Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = t))); if (on) Ic("TouchApp", 22, NRed.copy(.6f), Modifier.align(Alignment.Center)) }
            "Çözünürlük · DPI" -> { val n = if (on) 5 else 4; val s = if (on) 20 else 26
                Column(Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { repeat(n) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { repeat(n) { Bx(s, s, Color.White.copy(.4f), 6) } } } } }
            "Animasyon", "Animasyonları kaldır" -> {
                AppGrid(dim)
                val s by animateFloatAsState(if (on) 1f else .3f, if (k == "Animasyonları kaldır" && on) snap() else tween(if (on) 300 else 900), label = "a")
                Bx(130, 200, Color(0xFF262626), 14, Modifier.align(Alignment.Center).scale(s))
            }
            "Dokunuşları göster", "İşaretçi konumu" -> {
                AppGrid(dim)
                if (on) {
                    Box(Modifier.offset((40 + 60 * x).dp, (80 + 40 * x).dp).size(22.dp).clip(CircleShape).background(Color.White.copy(.5f)))
                    if (k == "İşaretçi konumu") { Bx(200, 1, NRed, 0, Modifier.offset(y = (91 + 40 * x).dp)); Bx(1, 400, NRed, 0, Modifier.offset(x = (51 + 60 * x).dp)); T("X:${(40 + 60 * x).toInt()} Y:${(80 + 40 * x).toInt()}", 7, NRed) }
                }
            }
            "Tek el modu (Samsung)" -> Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth(1f - .3f * t).fillMaxHeight(1f - .35f * t).border(1.dp, NRed, RoundedCornerShape(8.dp))) { AppGrid(Color.White.copy(.4f)) }
            "Dokunma hassasiyeti (Samsung)" -> Center { Ic("PanTool", 40, if (on) NRed else Color.Gray); T(if (on) "eldivenle ✓" else "eldivenle ✕", 9, m = Modifier.padding(top = 6.dp)) }
            "Ekran görüntüsü kısıtını kaldır" -> Center {
                Box(Modifier.size(110.dp, 150.dp).clip(RoundedCornerShape(10.dp)).background(if (on) Color(0xFF263238) else Color.Black).border(1.dp, NRed, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                    Ic(if (on) "Screenshot" else "Lock", 30, if (on) NRed else Color.Gray) }
                T(if (on) "görüntü alındı" else "engellendi", 7, m = Modifier.padding(top = 6.dp))
            }
            "Ekran görüntüsü sesini kapat" -> Center { Ic("Screenshot", 30); Ic(if (on) "VolumeOff" else "VolumeUp", 20, if (on) NRed else Color.White, Modifier.padding(top = 8.dp)) }
            "Her fontu kullanabil" -> Center { Text("Aa", color = Color.White, fontSize = 44.sp, fontFamily = if (on) FontFamily.Cursive else FontFamily.Default, fontStyle = if (on) FontStyle.Italic else FontStyle.Normal); T(if (on) "Özel font" else "Varsayılan", 8) }
            "Ters çevirince sessize al" -> Center { Ic("PhoneAndroid", 40, Color.White, Modifier.rotate(180f * t)); Ic(if (on) "VolumeOff" else "RingVolume", 20, NRed, Modifier.padding(top = 8.dp)) }
            "Dış mekan modunu aç" -> { AppGrid(Color.White.copy(.3f + .6f * t)); Ic("WbSunny", 26, NRed, Modifier.align(Alignment.TopEnd)) }
            else -> {
                AppGrid(Color.White.copy(.5f)); Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f * (1 - t))))
                if (k.contains("arlak") || k == "Ekstra karartma") Ic("BrightnessMedium", 22, NRed, Modifier.align(Alignment.TopEnd))
            }
        }
    }
}

@Composable
private fun CameraScene(on: Boolean, t: Float, k: String, hl: Color) {
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(Color(0xFF202A30)).border(1.dp, hl, RoundedCornerShape(10.dp))) {
        when {
            k.contains("zoom", true) -> Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 54.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(".6", "1", if (on) "2" else "", "3", if (k.contains("100") && on) "100" else "").filter { it.isNotEmpty() }.forEach {
                    Box(Modifier.size(22.dp).clip(CircleShape).background(if (it == "2" || it == "100") NRed else Color(0x66000000)), contentAlignment = Alignment.Center) { T(it, 7) }
                }
            }
            k.contains("HDR") || k.contains("Night") -> Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = .05f + .25f * t)))
            k.contains("ndicator") -> Row(Modifier.align(Alignment.TopCenter).padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("FlashOn", "Timer", "AspectRatio", "Tune").forEachIndexed { i, ic -> Ic(ic, 12, if (i == 0 && !on) Color.Transparent else Color.White) }
            }
            k.contains("ocus") || k.contains("AF") -> Box(Modifier.align(Alignment.Center).size((70 - 20 * t).dp).border(2.dp, if (on) Color(0xFF00E676) else Color.White, RoundedCornerShape(4.dp)))
            else -> Box(Modifier.align(Alignment.Center).size((50 + 20 * t).dp).border(1.dp, Color.White.copy(.6f), RoundedCornerShape(4.dp)))
        }
        if (k.contains("Deklanşör") || k.contains("shutter", true)) Ic(if (on) "VolumeOff" else "VolumeUp", 16, NRed, Modifier.align(Alignment.TopEnd).padding(6.dp))
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp).size(36.dp).clip(CircleShape).background(Color.White).border(3.dp, if (t > .5f) NRed else Color.Gray, CircleShape))
        T(tl(k).take(26), 7, Color.White.copy(.7f), false, Modifier.align(Alignment.TopStart).padding(6.dp))
    }
}

@Composable
private fun SoundScene(on: Boolean, t: Float, k: String, hl: Color, dim: Color) {
    val inf = rememberInfiniteTransition(label = "snd")
    val w by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "w")
    Box(Modifier.fillMaxSize()) {
        when (k) {
            "Ekolayzır", "Global ekolayzır" -> Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                listOf(.8f, .6f, .3f, .5f, .9f).forEach { h -> Bx(16, (20 + 90 * (if (on) h else .5f) * (.8f + .2f * w)).toInt(), if (on) NRed else Tile, 4) }
            }
            "Mono ses" -> Center { Row(horizontalArrangement = Arrangement.spacedBy(if (on) 0.dp else 40.dp)) { T("L", 18, if (on) NRed else Color.White); T("R", 18, if (on) NRed else Color.White) }; Ic("Headphones", 30, m = Modifier.padding(top = 8.dp)) }
            "Multi sound" -> Center {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { Ic("PhoneAndroid", 30); if (on) Ic("Speaker", 30, NRed) }
                T(if (on) "♪ → hoparlör · ▶ → telefon" else "her şey telefonda", 7, m = Modifier.padding(top = 8.dp))
            }
            "Navigasyonda medya sesini kısma" -> Center {
                Ic("Navigation", 22, NRed); T("“200 m sonra sağa”", 7, mono = false); Spacer(Modifier.height(8.dp))
                Box(Modifier.width(120.dp).height(10.dp).clip(CircleShape).background(Tile)) { Box(Modifier.fillMaxWidth(if (on) .8f else .25f).fillMaxHeight().clip(CircleShape).background(Color.White)) }
                T("♪ müzik", 7)
            }
            "Gelişmiş ses adımı" -> Center {
                Row(horizontalArrangement = Arrangement.spacedBy(if (on) 1.dp else 6.dp), verticalAlignment = Alignment.Bottom) {
                    repeat(if (on) 40 else 15) { Bx(if (on) 2 else 5, 8 + it * (if (on) 2 else 5), if (it < (if (on) 26 else 10)) Color.White else Tile, 1) }
                }
                T(if (on) "150 adım" else "15 adım", 9, m = Modifier.padding(top = 6.dp))
            }
            "Uygulama sesi (medya)" -> Column(Modifier.align(Alignment.Center)) {
                listOf(Color(0xFFFF0000) to .8f, Color(0xFF1DB954) to .4f, Color(0xFF25D366) to .2f).forEach { (c, v) ->
                    Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) { Bx(16, 16, c, 4); Spacer(Modifier.width(6.dp))
                        Box(Modifier.width(100.dp).height(8.dp).clip(CircleShape).background(Tile)) { Box(Modifier.fillMaxWidth(if (on) v else .6f).fillMaxHeight().clip(CircleShape).background(Color.White)) } }
                }
            }
            "Titreşimi zil sesiyle eşle", "Titreşimi bildirim sesiyle eşle", "Dokunmatik titreşim", "Şarj titreşimi" -> Center {
                Row(verticalAlignment = Alignment.CenterVertically) { repeat(6) { Bx(4, (if (on) (if (it % 2 == 0) 30 else 12) else 20) + (6 * w).toInt(), NRed, 2, Modifier.padding(2.dp)) } }
                Ic("Vibration", 22, m = Modifier.padding(top = 8.dp))
            }
            "Uzun bas: sonraki / önceki parça", "Sadece müzik çalarken" -> Center { Ic("MusicNote", 30); T(if (on) "⏭ sonraki parça" else "ses +", 10, if (on) NRed else Color.White) }
            "Ses tuşları yalnızca medyayı ayarlasın (Samsung)" -> Center { Ic(if (on) "MusicNote" else "RingVolume", 30, NRed); T(if (on) "Medya" else "Zil", 10) }
            "Yan tuş", "Güç tuşuna 2 kez: kamera", "Güç tuşu aramayı bitirsin" -> Center {
                T(if (on) "2×" else "", 18, NRed)
                Ic(when { k.contains("kamera") -> "PhotoCamera"; k.contains("arama") -> "CallEnd"; else -> "Bolt" }, 36, if (on) NRed else Color.Gray)
            }
            else -> {
                AppGrid(dim)
                Box(Modifier.align(Alignment.CenterEnd).width(28.dp).height(130.dp).clip(RoundedCornerShape(14.dp)).background(Card).border(1.dp, hl, RoundedCornerShape(14.dp))) {
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.25f + 0.55f * t).clip(RoundedCornerShape(14.dp)).background(Color.White))
                }
            }
        }
    }
}

@Composable
private fun BatteryScene(on: Boolean, t: Float, k: String, hl: Color) {
    val target = when (k) { "Pili koru (%85 sınırı)" -> if (on) .85f else 1f; "Güç tasarrufu", "Uyarlanabilir pil" -> .4f; else -> .3f + .55f * t }
    val fast = k.contains("hızlı", true) && on
    val fill by rememberInfiniteTransition(label = "bt").animateFloat(.2f, 1f, infiniteRepeatable(tween(if (fast) 900 else 2200, easing = LinearEasing)), label = "f")
    val lvl = fill.coerceAtMost(target)
    Center {
        Box(Modifier.size(56.dp, 100.dp).border(2.dp, hl, RoundedCornerShape(8.dp)).padding(4.dp)) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(lvl).clip(RoundedCornerShape(4.dp)).background(if (on) Color(0xFF00C853) else Color.White))
            if (k.contains("şarj", true)) Ic("Bolt", 22, if (on) NRed else Color.Black, Modifier.align(Alignment.Center))
            if (k == "Güç tasarrufu" && on) Ic("EnergySavingsLeaf", 20, Color.Black, Modifier.align(Alignment.Center))
        }
        T("${(lvl * 100).toInt()}%" + if (k == "Pili koru (%85 sınırı)" && on) " · durdu" else "", 11, m = Modifier.padding(top = 6.dp))
        if (k == "Daha fazla pil bilgisi" && on) { T("Döngü: 312", 8, NRed); T("Sağlık: %92", 8, NRed); T("Üretim: 2024-03", 8, NRed) }
        if (k == "Şarjdan çıkınca ekranı açma") T(if (on) "kablo çıktı · ekran kapalı" else "kablo çıktı · ekran açıldı", 7, if (on) NRed else Color.White)
    }
}

@Composable
private fun WindowScene(on: Boolean, t: Float, k: String, hl: Color) {
    Box(Modifier.fillMaxSize()) {
        when {
            k.contains("Açılır") || k.contains("Notification Multi") -> {
                AppGrid(Color.White.copy(.2f))
                Box(Modifier.align(Alignment.Center).size((60 + 50 * t).dp, (80 + 70 * t).dp).alpha(.3f + .7f * t).clip(RoundedCornerShape(10.dp)).background(Color(0xFF262626)).border(1.dp, hl, RoundedCornerShape(10.dp))) {
                    Bx(30, 3, Color.White.copy(.6f), 1, Modifier.align(Alignment.TopCenter).padding(top = 4.dp))
                }
            }
            k == "Letterbox kullan" -> Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(.12f * t + .001f).fillMaxHeight().background(Color.Black))
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(Color(0xFF262626)).border(1.dp, hl, RoundedCornerShape(6.dp)))
                Box(Modifier.weight(.12f * t + .001f).fillMaxHeight().background(Color.Black))
            }
            k.startsWith("DeX") -> Center { Ic("DesktopWindows", 60, if (on) NRed else Color.White); T(if (on) "2560×1440" else "1920×1080", 9) }
            else -> Column(Modifier.fillMaxSize()) {
                val mf = k.startsWith("Çoklu odak")
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp)).background(Card).border(1.dp, if (mf && on) NRed else hl, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    if (mf) Ic("PlayArrow", 20, if (on) NRed else Color.Gray)
                }
                Box(Modifier.height(5.dp))
                Box(Modifier.fillMaxWidth().weight(0.3f + 0.7f * t).clip(RoundedCornerShape(8.dp)).background(Color(0xFF262626)).border(1.dp, hl, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    if (mf) Ic("PlayArrow", 20, NRed)
                }
            }
        }
    }
}

@Composable
private fun MemoryScene(t: Float, k: String, hl: Color) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        T("RAM", 9)
        Row(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(4.dp)).border(1.dp, hl, RoundedCornerShape(4.dp))) {
            Box(Modifier.weight(0.35f).fillMaxHeight().background(Color.White)); Box(Modifier.weight(0.05f + 0.3f * t).fillMaxHeight().background(NRed)); Box(Modifier.weight(0.6f - 0.3f * t).fillMaxHeight().background(Tile))
        }
        Spacer(Modifier.height(10.dp))
        val pinned = k.contains("Açık tut")
        repeat(5) { i ->
            Row(Modifier.padding(bottom = 4.dp).fillMaxWidth().height(16.dp).alpha(if (i < 2 || t > .5f) 1f else .2f).clip(RoundedCornerShape(4.dp)).background(Card).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Bx(8, 8, Color.White.copy(.5f), 2); Spacer(Modifier.weight(1f)); if (pinned && (i < 2 || t > .5f)) Ic("PushPin", 10, NRed)
            }
        }
    }
}

@Composable
private fun NavScene(on: Boolean, t: Float, k: String, dim: Color) {
    Box(Modifier.fillMaxSize()) {
        AppGrid(dim)
        when (k) {
            "Tam ekranda hareketler (Samsung)" -> {
                Box(Modifier.fillMaxSize().background(Color(0xFF263238))); T("▶ oyun", 9, m = Modifier.align(Alignment.Center))
                Ic("SwipeUp", 22, if (on) NRed else Color.Gray, Modifier.align(Alignment.BottomCenter))
            }
            "Hareketler", "NavStar" -> {
                Box(Modifier.align(Alignment.CenterStart).width((6 + 18 * t).dp).fillMaxHeight(.6f).background(NRed.copy(.35f)))
                Ic("ChevronLeft", 20, NRed, Modifier.align(Alignment.CenterStart).offset(x = (8 * t).dp))
            }
        }
    }
}

@Composable
private fun Thermo(t: Float, hl: Color) = Box(Modifier.size(20.dp, 120.dp).clip(CircleShape).background(Tile).border(1.dp, hl, CircleShape)) {
    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.85f - 0.4f * t).clip(CircleShape).background(NRed))
}

@Composable
private fun AppGrid(c: Color, badges: Boolean = false) {
    Column(Modifier.padding(top = 6.dp, start = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(5) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(4) { k -> Box { Bx(26, 26, c, 8); if (badges && k % 2 == 0) Box(Modifier.align(Alignment.TopEnd).offset(3.dp, (-3).dp).size(9.dp).clip(CircleShape).background(NRed)) } }
            }
        }
    }
}

@Composable
private fun BackOfPhone(t: Float, hl: Color) {
    Box(Modifier.fillMaxSize()) {
        Bx(48, 64, Card, 12, Modifier.padding(6.dp))
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            repeat(2) { k -> Box(Modifier.padding(4.dp).size((14 + 26 * t * (k + 1) / 2).dp).clip(CircleShape).border(2.dp, hl, CircleShape)) }
            T(if (t > .5f) "tap · tap" else "", 9)
        }
    }
}

// ───────── hook başına önce/sonra sahneleri ─────────

/** Büyütülmüş durum çubuğu. */
@Composable private fun Sb(left: List<String>, right: List<String>, pad: Int = 8, top: Boolean = false, size: Int = 10, hl: Color) =
    Box(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(10.dp)).background(Card).border(1.dp, hl, RoundedCornerShape(10.dp)).padding(horizontal = pad.dp, vertical = 3.dp)) {
        val v = if (top) Alignment.Top else Alignment.CenterVertically
        Row(Modifier.align(if (top) Alignment.TopStart else Alignment.CenterStart), verticalAlignment = v) { left.forEach { T("$it ", size) } }
        Row(Modifier.align(if (top) Alignment.TopEnd else Alignment.CenterEnd), verticalAlignment = v) { right.forEach { T(" $it", size) } }
    }

/** Kutucuklar; boş olanlar çizilmez. */
@Composable private fun Tl(items: List<String>, mark: String = "") = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    items.filter { it.isNotEmpty() }.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { n -> Box(Modifier.size(46.dp).clip(CircleShape).background(if (n == mark) NRed else Tile), contentAlignment = Alignment.Center) { T(n, 8) } }
        }
    }
}

/** Uygulama içi satır listesi. İkinci değer: satır vurgulu mu. */
@Composable private fun Ls(title: String, rows: List<Pair<String, Boolean>>) = Column(Modifier.fillMaxWidth()) {
    T(tl(title), 9, Color.White.copy(.6f), false, Modifier.padding(bottom = 6.dp))
    rows.filter { it.first.isNotEmpty() }.forEach { (s, m) ->
        Box(Modifier.fillMaxWidth().padding(bottom = 4.dp).clip(RoundedCornerShape(8.dp)).background(Card)
            .then(if (m) Modifier.border(1.dp, NRed, RoundedCornerShape(8.dp)) else Modifier).padding(8.dp)) { T(tl(s), 8, mono = false) }
    }
}

/** Uyarı penceresi. */
@Composable private fun Dlg(text: String, show: Boolean) = if (show) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Tile).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Ic("Warning", 18, NRed); T(tl(text), 8, mono = false, m = Modifier.padding(vertical = 6.dp)); T("OK", 9, NRed)
    }
} else T("✓", 26, Color(0xFF00C853))

private fun yn(on: Boolean, a: String, b: String) = if (on) a else b

/** Bu ayarın kendine özel sahnesi varsa çizer. */
@Composable
private fun HookScene(on: Boolean, k: String, hl: Color): Boolean {
    val body: (@Composable ColumnScope.() -> Unit)? = when (k) {
        "“Açık tut” uygulama sınırı" -> ({ Ls("Son uygulamalar", (1..6).map { "📌 " + tl("Uygulama") + " $it" + (if (!on && it > 3) " ✕" else "") to (on && it > 3) }) })
        "Uygulama yönlendirme engelleme" -> ({ Dlg("Başka uygulama açılmak isteniyor", !on); if (on) T(tl("engellendi"), 8, NRed) })
        "Bildirimleri hep genişletilmiş göster" -> ({ repeat(2) { NotifCard(Modifier.padding(bottom = 4.dp), hl, "WhatsApp", expanded = on) } })
        "Hızlı ayarlarda Cihaz kontrolü kutucuğunu gizle" -> ({ Tl(listOf("Wi-Fi", "BT", yn(on, "", "Ev"), "Ses", "DND", "NFC"), "Ev") })
        "Hızlı ayarlarda Smart View kutucuğunu gizle" -> ({ Tl(listOf("Wi-Fi", "BT", yn(on, "", "View"), "Ses", "DND", "NFC"), "View") })
        "Hızlı ayarlarda veri kullanımı çubuğunu gizle" -> ({ Tl(listOf("Wi-Fi", "BT", "Ses")); Spacer(Modifier.height(10.dp)); if (!on) Ls("", listOf("12,4 GB / 20 GB" to true)) })
        "Yüksek parlaklık uyarısını kapat" -> ({ Dlg("Yüksek parlaklık pili tüketir", !on) })
        "Durum çubuğuna çift dokun: ekranı kapat" -> ({ Sb(listOf("12:34"), listOf("▮"), hl = hl); Ic("TouchApp", 24, NRed, Modifier.padding(8.dp)); T(tl(yn(on, "2× → ekran kapanır", "2× → bir şey olmaz")), 8) })
        "Kilit ekranında durum çubuğunu gizle" -> ({ if (!on) Sb(listOf("12:34"), listOf("5G", "▮85%"), hl = hl); Spacer(Modifier.height(30.dp)); Ic("Lock", 24); T("12:34", 28) })
        "Özel operatör adı" -> ({ T("12:34", 28); Spacer(Modifier.height(14.dp)); T(yn(on, "A ●", "Turkcell"), 14, if (on) NRed else Color.White) })
        "AOD'de durum çubuğunu gizle" -> ({ if (!on) Sb(listOf("✉"), listOf("▮85%"), hl = hl); Spacer(Modifier.height(30.dp)); T("12:34", 28, Color.White.copy(.5f)) })
        "AOD parlaklık sınırını kaldır" -> ({ T("12:34", 34, Color.White.copy(if (on) 1f else .25f)); T("AOD", 9, Color.Gray) })
        "Durum çubuğu içeriğini üste hizala" -> ({ Sb(listOf("12:34"), listOf("▮85%"), top = on, hl = hl) })
        "Durum çubuğu yan boşlukları" -> ({ Sb(listOf("12:34"), listOf("▮85%"), pad = if (on) 34 else 6, hl = hl) })
        "Yalnızca pil simgesi" -> ({ Sb(listOf("12:34"), listOf("5G", "▮", yn(on, "", "85%")), size = 14, hl = hl); Spacer(Modifier.height(14.dp)); Ic("BatteryFull", 56, if (on) NRed else Color.White); T(yn(on, "", "%85"), 14) })
        "Pilde şarj / güç tasarrufu işaretini gizle" -> ({ Sb(listOf("12:34"), listOf("▮" + yn(on, "", "⚡")), size = 16, hl = hl); Spacer(Modifier.height(14.dp)); Box(contentAlignment = Alignment.Center) { Ic("BatteryFull", 64, Color(0xFFFFB300)); if (!on) Ic("Bolt", 26, Color.Black) } })
        "Arama kaydını etkinleştir" -> ({ Ic("Call", 30); T("+90 5•• ••• •• ••", 10); Spacer(Modifier.height(16.dp)); if (on) { Ic("Mic", 28, NRed); T(tl("Kaydet"), 9, NRed) } else T("—", 9, Color.Gray) })
        "Pil simgesi boyutu" -> ({ Ic("BatteryFull", if (on) 80 else 36, if (on) NRed else Color.White) })
        "Pil yüzdesinde % işaretini gizle", "Pil yazısında % işaretini gizle" -> ({ Sb(listOf("12:34"), listOf("▮", yn(on, "85", "85%")), size = 14, hl = hl) })
        "Pil seviyesini yazıyla ekle" -> ({ Sb(listOf("12:34"), listOf("▮", yn(on, "85%", "")), size = 14, hl = hl) })
        "Saati saniyeli göster" -> ({ Sb(listOf(yn(on, "12:34:56", "12:34")), listOf("▮"), size = 14, hl = hl) })
        "Saat yazı boyutu" -> ({ Sb(listOf("12:34"), listOf("▮"), size = if (on) 20 else 11, hl = hl) })
        "Saat biçimi (özel)" -> ({ Sb(listOf(yn(on, "Pzt 12:34", "12:34")), listOf("▮"), size = 13, hl = hl) })
        "Güvenli Klasör simgesini gizle" -> ({ Sb(listOf("12:34", yn(on, "", "🔒")), listOf("▮"), size = 13, hl = hl) })
        "Bluetooth simgesini geri getir" -> ({ Sb(listOf("12:34"), listOf(yn(on, "ᛒ", ""), "5G", "▮"), size = 13, hl = hl) })
        "Durum çubuğu bildirim simgesi sayısı" -> ({ Sb(listOf("12:34") + List(if (on) 8 else 3) { "●" } + yn(on, "", "•"), listOf("▮"), size = 9, hl = hl) })
        "Renkli bildirim simgeleri" -> ({
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Color(0xFF25D366), Color(0xFFE1306C), Color(0xFF1DA1F2), Color(0xFFFFC400)).forEach { Bx(26, 26, if (on) it else Color.White, 8) }
            }
        })
        "Ağ hızını gerçek zamanlı göster" -> ({ Sb(listOf("12:34", yn(on, "↓2.4MB/s", "")), listOf("▮"), size = 11, hl = hl) })
        "Hızlı ayarlarda 5G kutucuğu" -> ({ Tl(listOf("Wi-Fi", "BT", "Ses", yn(on, "5G", "")), "5G") })
        "Kutucuk bölümünü hep açık tut" -> ({ Tl(listOf("Wi-Fi", "BT", "Ses") + if (on) listOf("NFC", "DND", "GPS", "VPN", "Fener", "Uçak") else emptyList()); T(if (on) "" else "▼", 14) })
        "Ses silici bannerını gizle" -> ({ if (!on) Ls("", listOf("Ses silici · dinlemek için dokun" to true)); Tl(listOf("Wi-Fi", "BT", "Ses")) })
        "AOD: sadece duvar kâğıdı" -> ({ Box(Modifier.size(120.dp, 180.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF263238)), contentAlignment = Alignment.Center) { if (!on) T("12:34\n✉ ▮85%", 14) } })
        "AOD: şarj bilgisini gizle" -> ({ T("12:34", 30); Spacer(Modifier.height(30.dp)); T(tl(yn(on, "", "⚡ 34 dk sonra dolu")), 9, NRed) })
        "AOD/Kilit: ay takvimi" -> ({ T("12:34", 30); T("Pzt 21 Ara" + yn(on, " · 十一月十三", ""), 9) })
        "Medya devam eden etkinliğini gizle" -> ({ Sb(listOf("12:34", yn(on, "", "(♪ Spotify)")), listOf("▮"), hl = hl) })
        "Telefon durumu: Resmi" -> ({ Ls("Telefon durumu", listOf(yn(on, "Resmi ✓", "Özel ✕") to on)) })
        "Wi-Fi bağlantı hızını göster" -> ({ Ls("Wi-Fi", listOf("Ev-5G" + yn(on, "\n↑866 ↓866 Mbps", "") to on, "Komşu" to false)) })
        "Dual Messenger: tüm uygulamalar" -> ({ Ls("Dual Messenger", listOf("WhatsApp" to false, "Telegram" to false) + if (on) listOf("Instagram" to true, "Spotify" to true, "Oyun" to true) else emptyList()) })
        "Tema denemeleri hiç bitmesin" -> ({ Dlg("Deneme süresi doldu", !on) })
        "Samsung Notes: tüm AI özellikleri" -> ({ Ls("Notes AI", if (on) listOf("Özetle" to true, "Çevir" to true, "Matematik" to true, "Görsel üret" to true) else listOf("Özetle" to false)) })
        "Launcher: kısayol rozetini kaldır" -> ({ Box { Bx(72, 72, Tile, 20); if (!on) Box(Modifier.align(Alignment.BottomEnd).size(22.dp).clip(CircleShape).background(Color.White)) } })
        "Launcher: “Tümünü kapat” düğmesini gizle" -> ({ Bx(110, 150, Card, 14); Spacer(Modifier.height(10.dp)); if (!on) Ls("", listOf("Tümünü kapat" to true)) })
        "Launcher: uygulama aramasını gizle" -> ({ if (!on) Ls("", listOf("🔍 Ara" to true)); Tl(listOf("A", "B", "C", "D", "E", "F")) })
        "Launcher: dock alt boşluğu" -> ({ Spacer(Modifier.weight(1f)); Tl(listOf("☎", "✉", "◉")); Spacer(Modifier.height(if (on) 48.dp else 6.dp)) })
        "Kamera: gizli menüler" -> ({ Ls("Kamera ayarları", listOf("Izgara" to false) + if (on) listOf("Deklanşör sesi" to true, "Auto HDR" to true, "Log video" to true, "Filigran" to true) else emptyList()) })
        "Kamera: sıcaklık kısıtını kapat" -> ({ Dlg("Telefon çok sıcak, kamera kapatılacak", !on) })
        "Health Monitor: ülke kontrolünü atla" -> ({ Dlg("Ülkende kullanılamıyor", !on) })
        "Samsung Health: Keşfet/promosyon gizle" -> ({ Ls("Samsung Health", listOf("Adım 6.214" to false, "Uyku 7s" to false, yn(on, "", "Keşfet · reklam") to true)) })
        "Fotoğraf düzenleme: AI filigranı kaldır", "SketchBook: AI filigranı kaldır" -> ({
            Box(Modifier.size(130.dp, 160.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF37474F))) { if (!on) T("✦ AI-generated", 8, m = Modifier.align(Alignment.BottomStart).padding(6.dp)) }
        })
        "Smart Manager CN: Resmi durum" -> ({ Ls("Smart Manager", listOf(yn(on, "Resmi ✓", "Değiştirilmiş ✕") to on)) })
        "Mesajlar: RCS’i aç" -> ({ Ls("Mesajlar", listOf("Merhaba" to false, yn(on, "✓✓ Okundu · RCS", "SMS") to on)) })
        "Mesajlar: spam/engelleme özellikleri" -> ({ Ls("Mesaj menüsü", listOf("Sil" to false) + if (on) listOf("Numarayı engelle" to true, "Spam bildir" to true) else emptyList()) })
        "Dosyalarım: güncelleme yönlendirmesini düzelt" -> ({ Dlg("Güncelleme gerekli", !on) })
        "NFC: kart filtresi" -> ({ Ic("Nfc", 44, if (on) NRed else Color.White); T(tl(yn(on, "kart yok sayıldı", "kart okundu")), 9) })
        "Hava durumu: Çin sağlayıcısı" -> ({ Ic("WbCloudy", 40); T("21°", 22); T(yn(on, "China Weather", "The Weather Channel"), 8, if (on) NRed else Color.Gray) })
        "Takvim: yerel tatil gösterimi" -> ({ Ls("Takvim", listOf("21 Aralık" to false, yn(on, "Tatil günü", "") to true)) })
        "Diğer cihazlarda arama/SMS" -> ({ Row { Ic("PhoneAndroid", 34); Ic("SwapHoriz", 22, if (on) NRed else Color.Gray, Modifier.padding(horizontal = 6.dp)); Ic("TabletAndroid", 34, if (on) Color.White else Color.Gray) } })
        "S Pen çeviri: Google" -> ({ Ls("S Pen çeviri", listOf("hello → merhaba" to false, yn(on, "Google", "Baidu") to on)) })
        "Galeri: tüm ayarlar" -> ({ Ls("Galeri ayarları", listOf("Görünüm" to false) + if (on) listOf("Çöp kutusu" to true, "HEIF dönüştür" to true, "Ses silici" to true) else emptyList()) })
        "Galeri: Studio menüsünü gizle" -> ({ Spacer(Modifier.weight(1f)); Tl(listOf("♡", "✎", yn(on, "", "Studio"), "⋮"), "Studio") })
        "Tarayıcı: daha fazla oynatma hızı" -> ({ Tl(listOf("1x", "1.5x", "2x") + if (on) listOf("3x", "4x", "0.25x") else emptyList()) })
        "Tarayıcı: ülke kodu" -> ({ Ic("Public", 44); T(yn(on, "US", "TR"), 22, if (on) NRed else Color.White) })
        "Tarayıcı: özel sekmeyi normal aç" -> ({ Sb(if (on) listOf("⌂", "[ adres ]") else listOf("✕", "özel sekme"), listOf(yn(on, "▢3", "")), hl = hl) })
        "Watch: bölge kontrolünü atla" -> ({ Ic("Watch", 50); T(tl(yn(on, "eşleşti ✓", "bölge desteklenmiyor")), 9, if (on) Color(0xFF00C853) else NRed) })
        "Watch: Çin Wear OS GMS paketi" -> ({ Ic("Watch", 50); Ls("", listOf("Wear OS" to false) + if (on) listOf("wearable.app.cn" to true) else emptyList()) })
        "Güç menüsünü değiştir" -> ({ Tl(if (on) listOf("Kapat", "Restart", "Recov.", "DL", "SysUI") else listOf("Kapat", "Restart", "Acil"), "Recov.") })
        "Özel ikon sırası" -> ({ Sb(listOf("12:34"), if (on) listOf("⏰", "ᛒ", "Wi", "5G", "▮") else listOf("ᛒ", "⏰", "5G", "Wi", "▮"), size = 12, hl = hl) })
        "Hepsinde ayır" -> ({ if (on) repeat(3) { NotifCard(Modifier.padding(bottom = 4.dp), null, "Mesaj ${it + 1}") } else NotifCard(Modifier, hl, "3 mesaj") })
        "Ses tuşlarında A panelini göster" -> ({ Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) { if (on) listOf(130, 80, 100).forEach { Bx(30, it, NRed, 14) } else Bx(18, 110, Color.White, 9) } })
        "AMOLED siyah arka plan" -> ({ Box(Modifier.size(120.dp, 180.dp).clip(RoundedCornerShape(14.dp)).background(if (on) Color.Black else Color(0xFF1F2430)).border(1.dp, hl, RoundedCornerShape(14.dp))) })
        "Güç tuşu anında kilitlesin" -> ({ Ic(if (on) "Lock" else "LockOpen", 48, if (on) NRed else Color.White); T(tl(yn(on, "hemen kilitli", "5 sn sonra")), 9) })
        "Bildirim içeriğini göster" -> ({ NotifCard(Modifier, hl, if (on) "Ali: akşam geliyor musun?" else "1 yeni mesaj") })
        else -> null
    }
    if (body == null) return false
    Column(Modifier.fillMaxSize().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, content = body)
    return true
}
