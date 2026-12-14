package com.umutk.pulse.extras.island

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.umutk.pulse.BuildConfig
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.PButton
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PRadio
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.extras.blackout.BoBtn
import com.umutk.pulse.extras.blackout.BoButtons
import com.umutk.pulse.extras.blackout.BoCard
import com.umutk.pulse.extras.blackout.BoStatus
import com.umutk.pulse.extras.blackout.BoSwitchRow
import com.umutk.pulse.extras.blackout.readable
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// ---- the look's set ---------------------------------------------------------------------------------------------------------------------------------

@Composable
private fun styleOf(look: String): IslandLookStyle { IslandStyle.ver.intValue; return IslandStyle.of(LocalContext.current, look) }

@Composable
private fun editor(look: String): ((IslandLookStyle) -> IslandLookStyle) -> Unit {
    val ctx = LocalContext.current
    return { f -> IslandStyle.save(ctx, look, f(IslandStyle.of(ctx, look))) }
}

private fun bodyModes(withSame: Boolean) = (if (withSame) listOf("same" to tr("As the small island", "Küçük adadaki gibi")) else emptyList()) + listOf(
    "look" to tr("The look's own", "Görünümün kendi"),
    "black" to tr("Black", "Siyah"),
    "solid" to tr("One colour", "Tek renk"),
    "gradient" to tr("Gradient", "Geçişli"),
    "glass" to tr("See-through tint", "Şeffaf renk"),
    "clear" to tr("See-through (nothing)", "Tamamen şeffaf"),
    "dynamic" to tr("Material You", "Material You"),
    "art" to tr("Colour of the cover", "Kapağın rengi"),
)
private val dirs get() = listOf("v" to tr("Top to bottom", "Yukarıdan aşağı"), "h" to tr("Left to right", "Soldan sağa"), "d" to tr("Diagonal", "Çapraz"))
private fun pct(v: Float) = "${(v * 100).roundToInt()}%"

@Composable
internal fun LookPage(look: String) {
    val s = styleOf(look); val edit = editor(look)
    Grp(tr("Body", "Gövde"), "palette") {
        IsPick("palette", tr("Fill", "Dolgu"), bodyModes(false), s.bg) { v -> edit { it.copy(bg = v) } }
        if (s.bg in setOf("solid", "gradient", "glass")) IsColor("palette", tr("Colour", "Renk"), s.bgColor) { v -> edit { it.copy(bgColor = v) } }
        if (s.bg == "gradient") {
            IsColor("palette", tr("Second colour", "İkinci renk"), s.bgColor2) { v -> edit { it.copy(bgColor2 = v) } }
            IsPick("rotate", tr("Direction", "Yön"), dirs, s.bgDir) { v -> edit { it.copy(bgDir = v) } }
        }
        if (s.bg != "clear") IsSlide(tr("Opacity", "Opaklık"), s.bgAlpha, .1f..1f, ::pct, .05f) { v -> edit { it.copy(bgAlpha = v) } }
    }
    Grp(tr("Opened card", "Açık kart"), "fullscreen", false) {
        IsPick("palette", tr("Fill", "Dolgu"), bodyModes(true), s.openBg) { v -> edit { it.copy(openBg = v) } }
        if (s.openBg in setOf("solid", "gradient", "glass")) IsColor("palette", tr("Colour", "Renk"), s.openColor) { v -> edit { it.copy(openColor = v) } }
        if (s.openBg == "gradient") {
            IsColor("palette", tr("Second colour", "İkinci renk"), s.openColor2) { v -> edit { it.copy(openColor2 = v) } }
            IsPick("rotate", tr("Direction", "Yön"), dirs, s.openDir) { v -> edit { it.copy(openDir = v) } }
        }
        if (s.openBg != "same" && s.openBg != "clear") IsSlide(tr("Opacity", "Opaklık"), s.openAlpha, .1f..1f, ::pct, .05f) { v -> edit { it.copy(openAlpha = v) } }
        IsPick("view", tr("Design", "Tasarım"), listOf("island" to tr("Floating island", "Yüzen ada"), "notch" to tr("Joins the top edge", "Üst kenara yapışık")), s.design) { v -> edit { it.copy(design = v) } }
        if (s.design == "island") IsSlide(tr("Width", "Genişlik"), s.openW, 60f..100f, { "${it.roundToInt()}%" }) { v -> edit { it.copy(openW = v) } }
        IsSlide(tr("Extra height", "Ek yükseklik"), s.openH, 0f..60f) { v -> edit { it.copy(openH = v) } }
    }
    Grp(tr("Launcher blur", "Launcher bulanıklığı"), "image", false) {
        val can = Build.VERSION.SDK_INT >= 31
        BoSwitchRow(tr("Blur behind the island", "Adanın arkasını bulanıklaştır"), if (can) tr("The same blur as the launcher. Pairs well with a see-through tint.", "Launcher'daki bulanıklığın aynısı. Şeffaf renkle iyi gider.") else tr("Needs Android 12", "Android 12 gerekir"),
            s.blur && can, enabled = can, blocked = tr("Needs Android 12", "Android 12 gerekir")) { v -> edit { it.copy(blur = v) } }
        if (s.blur && can) {
            IsPick("tune", tr("Strength", "Güç"), listOf("l" to tr("As the launcher", "Launcher'daki gibi"), "c" to tr("Own", "Kendi")), if (s.blurDp < 0f) "l" else "c") { v -> edit { it.copy(blurDp = if (v == "l") -1f else 24f) } }
            if (s.blurDp >= 0f) IsSlide(tr("Blur", "Bulanıklık"), s.blurDp, 2f..60f) { v -> edit { it.copy(blurDp = v) } }
            IsNote(tr("A blurred island has no shadow; the phone must allow blur between windows.", "Bulanık adanın gölgesi olmaz; telefonun pencereler arası bulanıklığa izin vermesi gerekir."))
        }
    }
    Grp(tr("Corners", "Köşeler"), "resize", false) {
        IsPick("tune", tr("Set", "Ayar"), listOf("all" to tr("All the same", "Hepsi aynı"), "tb" to tr("Top and bottom", "Üst ve alt"), "each" to tr("Each corner", "Her köşe ayrı")), s.cornerMode) { v -> edit { it.copy(cornerMode = v) } }
        val round: (Float) -> String = { if (it < 0f) tr("Round", "Yuvarlak") else "${it.roundToInt()} dp" }
        val own: (Float) -> String = { if (it < 0f) tr("Own", "Kendi") else "${it.roundToInt()} dp" }
        IsNote(tr("Small island", "Küçük ada"))
        when (s.cornerMode) {
            "all" -> IsSlide(tr("Corners", "Köşeler"), s.rTL, -1f..32f, round) { v -> edit { it.copy(rTL = v, rTR = v, rBL = v, rBR = v) } }
            "tb" -> {
                IsSlide(tr("Top", "Üst"), s.rTL, -1f..32f, round) { v -> edit { it.copy(rTL = v, rTR = v) } }
                IsSlide(tr("Bottom", "Alt"), s.rBL, -1f..32f, round) { v -> edit { it.copy(rBL = v, rBR = v) } }
            }
            else -> {
                IsSlide(tr("Top left", "Sol üst"), s.rTL, -1f..32f, round) { v -> edit { it.copy(rTL = v) } }
                IsSlide(tr("Top right", "Sağ üst"), s.rTR, -1f..32f, round) { v -> edit { it.copy(rTR = v) } }
                IsSlide(tr("Bottom left", "Sol alt"), s.rBL, -1f..32f, round) { v -> edit { it.copy(rBL = v) } }
                IsSlide(tr("Bottom right", "Sağ alt"), s.rBR, -1f..32f, round) { v -> edit { it.copy(rBR = v) } }
            }
        }
        IsNote(tr("Opened card", "Açık kart"))
        when (s.cornerMode) {
            "all" -> IsSlide(tr("Corners", "Köşeler"), s.oTL, -1f..48f, own) { v -> edit { it.copy(oTL = v, oTR = v, oBL = v, oBR = v) } }
            "tb" -> {
                IsSlide(tr("Top", "Üst"), s.oTL, -1f..48f, own) { v -> edit { it.copy(oTL = v, oTR = v) } }
                IsSlide(tr("Bottom", "Alt"), s.oBL, -1f..48f, own) { v -> edit { it.copy(oBL = v, oBR = v) } }
            }
            else -> {
                IsSlide(tr("Top left", "Sol üst"), s.oTL, -1f..48f, own) { v -> edit { it.copy(oTL = v) } }
                IsSlide(tr("Top right", "Sağ üst"), s.oTR, -1f..48f, own) { v -> edit { it.copy(oTR = v) } }
                IsSlide(tr("Bottom left", "Sol alt"), s.oBL, -1f..48f, own) { v -> edit { it.copy(oBL = v) } }
                IsSlide(tr("Bottom right", "Sağ alt"), s.oBR, -1f..48f, own) { v -> edit { it.copy(oBR = v) } }
            }
        }
    }
    Grp(tr("Shadow and edge", "Gölge ve kenar"), "view", false) {
        BoSwitchRow(tr("Shadow", "Gölge"), "", s.shadow) { v -> edit { it.copy(shadow = v) } }
        if (s.shadow) IsSlide(tr("Shadow size", "Gölge boyu"), s.shadowDp, 1f..20f) { v -> edit { it.copy(shadowDp = v) } }
        BoSwitchRow(tr("Edge line", "Kenar çizgisi"), "", s.stroke) { v -> edit { it.copy(stroke = v) } }
        if (s.stroke) {
            IsSlide(tr("Width", "Kalınlık"), s.strokeDp, .5f..6f, { "%.1f dp".format(it) }, .5f) { v -> edit { it.copy(strokeDp = v) } }
            IsColor("palette", tr("Colour", "Renk"), s.strokeColor) { v -> edit { it.copy(strokeColor = v) } }
            IsSlide(tr("Opacity", "Opaklık"), s.strokeAlpha, .05f..1f, ::pct, .05f) { v -> edit { it.copy(strokeAlpha = v) } }
        }
    }
    Grp(tr("Text and colour", "Yazı ve renk"), "edit", false) {
        IsColor("edit", tr("Text colour", "Yazı rengi"), s.textColor, tr("Readable", "Okunur")) { v -> edit { it.copy(textColor = v) } }
        IsColor("star", tr("Accent", "Vurgu rengi"), s.accent, tr("Material You", "Material You")) { v -> edit { it.copy(accent = v) } }
        IsSlide(tr("Text size", "Yazı boyu"), s.textScale, .8f..1.4f, ::pct, .05f) { v -> edit { it.copy(textScale = v) } }
        BoSwitchRow(tr("Bold title", "Kalın başlık"), "", s.boldTitle) { v -> edit { it.copy(boldTitle = v) } }
    }
}

@Composable
internal fun ButtonsPage(look: String) {
    val s = styleOf(look); val edit = editor(look)
    Grp(tr("Buttons", "Düğmeler"), "touch") {
        IsPick("touch", tr("Style", "Stil"), listOf("tonal" to tr("Tonal", "Tonlu"), "filled" to tr("Filled", "Dolu"), "you" to "Material You", "outlined" to tr("Outlined", "Çerçeveli"),
            "text" to tr("Text only", "Yalnız yazı"), "look" to tr("The look's own", "Görünümün kendi")), s.btnStyle) { v -> edit { it.copy(btnStyle = v) } }
        IsPick("resize", tr("Shape", "Şekil"), listOf("pill" to tr("Pill", "Hap"), "rounded" to tr("Rounded", "Yuvarlatılmış"), "square" to tr("Square", "Kare")), s.btnShape) { v -> edit { it.copy(btnShape = v) } }
        IsSlide(tr("Height", "Yükseklik"), s.btnH, 32f..56f) { v -> edit { it.copy(btnH = v) } }
        IsPick("sort", tr("Place", "Yerleşim"), listOf("left" to tr("Left", "Sol"), "center" to tr("Centre", "Orta"), "right" to tr("Right", "Sağ"), "full" to tr("Full width", "Tam genişlik")), s.btnAlign) { v -> edit { it.copy(btnAlign = v) } }
        IsColor("palette", tr("Colour", "Renk"), s.btnColor, tr("Of the alert", "Uyarının rengi")) { v -> edit { it.copy(btnColor = v) } }
    }
    Grp(tr("Icons", "Simgeler"), "apps") {
        IsPick("apps", tr("Shape", "Şekil"), listOf("circle" to tr("Circle", "Daire"), "squircle" to "Squircle", "rounded" to tr("Rounded", "Yuvarlatılmış"), "square" to tr("Square", "Kare"), "look" to tr("The look's own", "Görünümün kendi")), s.iconShape) { v -> edit { it.copy(iconShape = v) } }
        IsSlide(tr("Size", "Boyut"), s.iconScale, .7f..1.4f, ::pct, .05f) { v -> edit { it.copy(iconScale = v) } }
        IsPick("palette", tr("Colour", "Renk"), listOf("app" to tr("The app's own", "Uygulamanın kendi"), "mono" to tr("Text colour", "Yazı rengi"), "accent" to tr("Accent", "Vurgu rengi")), s.iconTint) { v -> edit { it.copy(iconTint = v) } }
    }
    Grp(tr("Progress bar", "İlerleme çubuğu"), "performance") {
        IsPick("performance", tr("Style", "Stil"), listOf("line" to tr("Thin line", "İnce çizgi"), "thick" to tr("Thick", "Kalın"), "wavy" to tr("Wavy", "Dalgalı"), "blocks" to tr("Blocks", "Bloklar")), s.bar) { v -> edit { it.copy(bar = v) } }
    }
}

@Composable
internal fun MotionPage(look: String) {
    val s = styleOf(look); val edit = editor(look)
    Grp(tr("Motion", "Hareket"), "speed") {
        IsPick("speed", tr("Kind", "Tür"), listOf("spring" to tr("Springs (Material Expressive)", "Yaylar (Material Expressive)"), "ease" to tr("Smooth", "Yumuşak"), "classic" to tr("Classic", "Klasik")), s.motion) { v -> edit { it.copy(motion = v) } }
        if (s.motion != "classic") IsPick("timer", tr("Speed", "Hız"), listOf("slow" to tr("Slow", "Yavaş"), "default" to tr("Normal", "Normal"), "fast" to tr("Fast", "Hızlı")), s.speed) { v -> edit { it.copy(speed = v) } }
        if (s.motion == "spring") IsPick("bolt", tr("Bounce", "Sekme"), listOf("big" to tr("Big", "Büyük"), "normal" to tr("Normal", "Normal"), "small" to tr("Small", "Az")), s.bounce) { v -> edit { it.copy(bounce = v) } }
        if (s.motion == "ease") IsSlide(tr("Length", "Süre"), s.durMs.toFloat(), 100f..600f, { "${it.roundToInt()} ms" }, 10f) { v -> edit { it.copy(durMs = v.roundToInt()) } }
    }
}

// ---- Pulse-wide settings ----------------------------------------------------------------------------------------------------------------------------

@Composable
private fun saver(): () -> Unit { val ctx = LocalContext.current; return { IslandPrefs.save(ctx); IslandService.restyle() } }

@Composable
internal fun PlacePage() {
    val ctx = LocalContext.current; val save = saver()
    var calibrating by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { IslandService.calibrate(false) } }
    fun moved() { save(); IslandService.calibrate(calibrating) }
    Grp(tr("Over the camera", "Kameranın üstünde"), "resize") {
        IsNote(tr("Turn on the outline, then move the sliders until it sits on the camera.", "Çerçeveyi açın, sonra kameranın üstüne oturana kadar çubukları oynatın."))
        BoSwitchRow(tr("Show the outline", "Çerçeveyi göster"), "", calibrating, IslandPrefs.on) { v ->
            calibrating = v
            if (v && IslandService.live == null) IslandService.start(ctx)
            IslandService.calibrate(v)
        }
        IsSlide(tr("From the top", "Üstten uzaklık"), IslandPrefs.top, -20f..120f) { IslandPrefs.top = it; moved() }
        IsSlide(tr("Sideways", "Yana kayma"), IslandPrefs.x, -160f..160f) { IslandPrefs.x = it; moved() }
        IsSlide(tr("Width", "Genişlik"), IslandPrefs.w, 50f..260f) { IslandPrefs.w = it; moved() }
        IsSlide(tr("Height", "Yükseklik"), IslandPrefs.h, 18f..64f) { IslandPrefs.h = it; moved() }
        BoButtons { BoBtn(tr("Reset", "Sıfırla")) { IslandPrefs.top = 6f; IslandPrefs.x = 0f; IslandPrefs.w = 126f; IslandPrefs.h = 36f; moved() } }
    }
    Grp(tr("When it shows", "Ne zaman görünür"), "view") {
        BoSwitchRow(tr("Resting pill", "Boş hap"), tr("Drawn even when nothing happens (hides behind the camera)", "Bir şey olmasa da çizilir (kameranın arkasında gizlenir)"), IslandPrefs.rest) { IslandPrefs.rest = it; moved() }
        BoSwitchRow(tr("Away in landscape", "Yatayda gizle"), "", IslandPrefs.hideWide) { IslandPrefs.hideWide = it; save() }
        BoSwitchRow(tr("Away on the lock screen", "Kilit ekranında gizle"), "", IslandPrefs.hideLock) { IslandPrefs.hideLock = it; save() }
    }
}

/** The events, their switches, and a colour and a time of their own. */
private class Ev(val kind: String, val icon: String, val name: () -> String, val usual: Int, val get: () -> Boolean, val set: (Boolean) -> Unit)

private val EVENTS = listOf(
    Ev("music", "music", { tr("Music", "Müzik") }, 0, { IslandPrefs.music }, { IslandPrefs.music = it }),
    Ev("notif", "bell", { tr("Notifications", "Bildirimler") }, 6, { IslandPrefs.notif }, { IslandPrefs.notif = it }),
    Ev("call", "call", { tr("Calls", "Aramalar") }, 0, { IslandPrefs.call }, { IslandPrefs.call = it }),
    Ev("charge", "battery", { tr("Charging", "Şarj") }, 5, { IslandPrefs.charge }, { IslandPrefs.charge = it }),
    Ev("unplug", "battery", { tr("Charger taken off", "Şarjdan çıkarma") }, 3, { IslandPrefs.unplug }, { IslandPrefs.unplug = it }),
    Ev("headset", "volume", { tr("Headphones and Bluetooth", "Kulaklık ve Bluetooth") }, 4, { IslandPrefs.headset }, { IslandPrefs.headset = it }),
    Ev("usb", "disk", { tr("USB", "USB") }, 3, { IslandPrefs.usb }, { IslandPrefs.usb = it }),
    Ev("unlock", "lock", { tr("Unlocked", "Kilit açılması") }, 2, { IslandPrefs.unlock }, { IslandPrefs.unlock = it }),
    Ev("volume", "volume", { tr("Volume", "Ses") }, 2, { IslandPrefs.volume }, { IslandPrefs.volume = it }),
    Ev("torch", "flash", { tr("Torch", "Fener") }, 0, { IslandPrefs.torch }, { IslandPrefs.torch = it }),
    Ev("uninstall", "delete", { tr("Removed apps", "Kaldırılan uygulamalar") }, 5, { IslandPrefs.uninstall }, { IslandPrefs.uninstall = it }),
    Ev("shot", "screenshot", { tr("Screenshots", "Ekran görüntüleri") }, 7, { IslandPrefs.shot }, { IslandPrefs.shot = it }),
    Ev("otp", "key", { tr("One-time codes", "Tek kullanımlık kodlar") }, 30, { IslandPrefs.otp }, { IslandPrefs.otp = it }),
    Ev("progress", "download", { tr("Progress", "İlerleme") }, 0, { IslandPrefs.progress }, { IslandPrefs.progress = it }),
    Ev("timer", "timer", { tr("Timers and alarms", "Zamanlayıcı ve alarmlar") }, 0, { IslandPrefs.timer }, { IslandPrefs.timer = it }),
    Ev("nav", "compass", { tr("Navigation", "Navigasyon") }, 0, { IslandPrefs.nav }, { IslandPrefs.nav = it }),
    Ev("system", "settings", { tr("Phone state", "Telefon durumu") }, 2, { IslandPrefs.system }, { IslandPrefs.system = it }),
)

@Composable
internal fun EventsPage() {
    val save = saver()
    var edit by remember { mutableStateOf<Ev?>(null) }
    Grp(tr("What it shows", "Ne gösterir"), "notifications") {
        EVENTS.forEach { e -> BoSwitchRow(e.name(), "", e.get()) { e.set(it); save() } }
    }
    Grp(tr("Colours and times", "Renk ve süreler"), "palette") {
        IsNote(tr("Each event can have its own colour and stay on the island for its own time.", "Her olayın kendi rengi ve adada kalma süresi olabilir."))
        EVENTS.filter { it.get() }.forEach { e ->
            val c = IslandPrefs.evColor[e.kind] ?: 0
            val secs = IslandPrefs.evSecs[e.kind] ?: 0
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { edit = e }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon(e.icon, readable(T.text), 20.dp)
                Spacer(Modifier.width(12.dp))
                Text(e.name(), color = readable(T.text), fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text(if (secs > 0) "$secs s" else if (e.usual > 0) tr("Usual", "Olağan") else "", color = readable(T.sub), fontSize = 13.sp, modifier = Modifier.padding(end = 8.dp))
                Box(Modifier.size(20.dp).clip(CircleShape).background(if (c != 0) Color(c) else Color.Transparent).border(1.dp, T.sub.copy(alpha = .5f), CircleShape))
            }
        }
    }
    edit?.let { e -> EvDialog(e, { edit = null }) { c, s ->
        if (c == 0) IslandPrefs.evColor.remove(e.kind) else IslandPrefs.evColor[e.kind] = c
        if (s == 0) IslandPrefs.evSecs.remove(e.kind) else IslandPrefs.evSecs[e.kind] = s
        save(); edit = null
    } }
}

@Composable
private fun EvDialog(e: Ev, onDismiss: () -> Unit, onOk: (Int, Int) -> Unit) {
    val w = LocalWindowLook.current
    var c by remember { mutableStateOf(IslandPrefs.evColor[e.kind] ?: 0) }
    var s by remember { mutableStateOf(IslandPrefs.evSecs[e.kind] ?: 0) }
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(e.name(), color = w.text) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Colour", "Renk"), color = w.text, fontSize = 14.sp)
                Row(Modifier.fillMaxWidth().clickable { c = 0 }, verticalAlignment = Alignment.CenterVertically) {
                    PRadio(c == 0) { c = 0 }; Spacer(Modifier.width(8.dp)); Text(tr("Its own", "Kendi rengi"), color = w.text, fontSize = 14.sp)
                }
                SWATCHES.drop(8).chunked(8).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        row.forEach { k -> Box(Modifier.size(26.dp).clip(CircleShape).background(Color(k)).border(if (c == k) 3.dp else 1.dp, if (c == k) T.accent else T.sub.copy(alpha = .5f), CircleShape).clickable { c = k }) }
                    }
                }
                if (e.usual > 0) {
                    Text(tr("Stays for", "Kalma süresi"), color = w.text, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
                    listOf(0, 2, 3, 5, 8, 12, 20, 30, 60).forEach { v ->
                        Row(Modifier.fillMaxWidth().clickable { s = v }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            PRadio(s == v) { s = v }; Spacer(Modifier.width(8.dp))
                            Text(if (v == 0) tr("Usual (${e.usual} s)", "Olağan (${e.usual} sn)") else "$v s", color = w.text, fontSize = 14.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { PButton(tr("OK", "Tamam")) { onOk(c, s) } },
        dismissButton = { PButton(tr("Cancel", "İptal"), onClick = onDismiss) },
    )
}

@Composable
internal fun NotifPage() {
    val save = saver()
    Grp(tr("A new notification", "Yeni bildirim"), "bell") {
        BoSwitchRow(tr("Open the card at once", "Kartı hemen aç"), "", IslandPrefs.autoExpand) { IslandPrefs.autoExpand = it; save() }
        BoSwitchRow(tr("Peek line first", "Önce önizleme satırı"), "", IslandPrefs.peek) { IslandPrefs.peek = it; save() }
        BoSwitchRow(tr("Skip silent ones", "Sessizleri atla"), "", IslandPrefs.ignoreSilent) { IslandPrefs.ignoreSilent = it; save() }
        BoSwitchRow(tr("Vibrate", "Titreşim"), "", IslandPrefs.haptic) { IslandPrefs.haptic = it; save() }
        IsPick("timer", tr("Closes by itself", "Kendiliğinden kapanır"), listOf("3" to "3 s", "6" to "6 s", "10" to "10 s", "0" to tr("Never", "Hiç")), IslandPrefs.collapse.toString()) { IslandPrefs.collapse = it.toInt(); save() }
    }
    Grp(tr("On the card", "Kartta"), "document") {
        BoSwitchRow(tr("App name", "Uygulama adı"), "", IslandPrefs.showApp) { IslandPrefs.showApp = it; save() }
        BoSwitchRow(tr("Time", "Saat"), "", IslandPrefs.showTime) { IslandPrefs.showTime = it; save() }
        BoSwitchRow(tr("The notification's buttons", "Bildirimin düğmeleri"), tr("Reply opens a small box to type in", "Yanıtla, yazmak için küçük bir kutu açar"), IslandPrefs.showActs) { IslandPrefs.showActs = it; save() }
        BoSwitchRow(tr("Sliding away clears it", "Kaydırınca bildirimden de sil"), "", IslandPrefs.dismissClears) { IslandPrefs.dismissClears = it; save() }
    }
}

private class AppRow(val pkg: String, val label: String)

@Composable
internal fun AppsPage() {
    val ctx = LocalContext.current; val save = saver()
    var q by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf<AppRow?>(null) }
    val apps by produceState(emptyList<AppRow>()) {
        value = withContext(Dispatchers.IO) {
            val pm = ctx.packageManager
            runCatching {
                pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                    .map { it.activityInfo.packageName }.distinct().filter { it != ctx.packageName }
                    .map { p -> AppRow(p, runCatching { pm.getApplicationLabel(pm.getApplicationInfo(p, 0)).toString() }.getOrDefault(p)) }
                    .sortedBy { fold(it.label) }
            }.getOrDefault(emptyList())
        }
    }
    fun state(p: String) = if (p in IslandPrefs.blockApps) "block" else if (p in IslandPrefs.quietApps) "quiet" else "show"
    val names = mapOf("show" to tr("Shown", "Gösterilir"), "quiet" to tr("Small pill only", "Yalnız küçük hap"), "block" to tr("Never", "Hiç"))
    val f = fold(q.trim())
    val shown = apps.filter { f.isEmpty() || fold(it.label).contains(f) || it.pkg.contains(f) }
        .sortedBy { if (state(it.pkg) == "show") 1 else 0 }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        item { BoCard { IsNote(tr("Which apps may show their notifications on the island.", "Hangi uygulamalar bildirimlerini adada gösterebilir.")); PField(q, { q = it }, tr("Search apps", "Uygulama ara"), Modifier.fillMaxWidth().padding(top = 6.dp)) } }
        items(shown, key = { it.pkg }) { a ->
            val icon: ImageBitmap? = remember(a.pkg) { runCatching { ctx.packageManager.getApplicationIcon(a.pkg).toBitmap(72, 72).asImageBitmap() }.getOrNull() }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { pick = a }.padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) Image(icon, null, Modifier.size(32.dp)) else PIcon("apps", T.text, 28.dp)
                Spacer(Modifier.width(12.dp))
                Text(a.label, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(names[state(a.pkg)].orEmpty(), color = if (state(a.pkg) == "show") T.sub else T.accent, fontSize = 13.sp)
            }
        }
    }
    pick?.let { a ->
        val opts = listOf("show", "quiet", "block")
        IsPickDialog(a.label, opts.map { names[it].orEmpty() to (state(a.pkg) == it) }, { pick = null }) { i ->
            val v = opts[i]
            IslandPrefs.blockApps = if (v == "block") IslandPrefs.blockApps + a.pkg else IslandPrefs.blockApps - a.pkg
            IslandPrefs.quietApps = if (v == "quiet") IslandPrefs.quietApps + a.pkg else IslandPrefs.quietApps - a.pkg
            save(); pick = null
        }
    }
}

@Composable
internal fun GesturesPage() {
    val save = saver()
    val acts = listOf("none" to tr("Nothing", "Hiçbir şey"), "expand" to tr("Open the card", "Kartı aç"), "shrink" to tr("Close the card", "Kartı kapat"),
        "open" to tr("Open the app", "Uygulamayı aç"), "dismiss" to tr("Away", "Kaldır"), "skip" to tr("Next song / away", "Sonraki şarkı / kaldır"), "settings" to tr("These settings", "Bu ayarlar"))
    Grp(tr("Gestures", "Hareketler"), "touch") {
        IsPick("touch", tr("Tap", "Dokunma"), acts, IslandPrefs.gTap) { IslandPrefs.gTap = it; save() }
        IsPick("fullscreen", tr("Tap on the open card", "Açık karta dokunma"), acts, IslandPrefs.gTapOpen) { IslandPrefs.gTapOpen = it; save() }
        IsPick("up", tr("Swipe up", "Yukarı kaydırma"), acts, IslandPrefs.gUp) { IslandPrefs.gUp = it; save() }
        IsPick("down", tr("Swipe down", "Aşağı kaydırma"), acts, IslandPrefs.gDown) { IslandPrefs.gDown = it; save() }
        IsPick("back", tr("Swipe left", "Sola kaydırma"), acts, IslandPrefs.gLeft) { IslandPrefs.gLeft = it; save() }
        IsPick("forward", tr("Swipe right", "Sağa kaydırma"), acts, IslandPrefs.gRight) { IslandPrefs.gRight = it; save() }
        IsPick("timer", tr("Long press", "Uzun basma"), acts, IslandPrefs.gLong) { IslandPrefs.gLong = it; save() }
    }
}

@Composable
internal fun EmptyPage() {
    val save = saver()
    val w = listOf("none" to tr("Nothing", "Hiçbir şey"), "clock" to tr("Clock", "Saat"), "date" to tr("Date", "Tarih"), "battery" to tr("Battery", "Pil"),
        "network" to tr("Network", "Ağ"), "unread" to tr("Unread count", "Okunmamış sayısı"), "text" to tr("My text", "Kendi yazım"))
    Grp(tr("Beside the camera", "Kameranın yanında"), "clock") {
        IsPick("back", tr("Left", "Sol"), w, IslandPrefs.emptyLeft) { IslandPrefs.emptyLeft = it; save() }
        IsPick("forward", tr("Right", "Sağ"), w, IslandPrefs.emptyRight) { IslandPrefs.emptyRight = it; save() }
        if (IslandPrefs.emptyLeft == "text" || IslandPrefs.emptyRight == "text") PField(IslandPrefs.emptyText, { IslandPrefs.emptyText = it.take(12); save() }, tr("Text", "Yazı"), Modifier.fillMaxWidth().padding(top = 6.dp), icon = "edit")
    }
    if (IslandPrefs.emptyLeft == "battery" || IslandPrefs.emptyRight == "battery") Grp(tr("Battery", "Pil"), "battery") {
        IsPick("battery", tr("Shape", "Şekil"), listOf("ring" to tr("Ring", "Halka"), "pill" to tr("Pill", "Hap")), IslandPrefs.batLook) { IslandPrefs.batLook = it; save() }
        IsPick("info", tr("Percent", "Yüzde"), listOf("inside" to tr("Inside", "İçinde"), "next" to tr("Beside", "Yanında"), "none" to tr("Hidden", "Gizli")), IslandPrefs.batPct) { IslandPrefs.batPct = it; save() }
    }
}

@Composable
internal fun MusicPage() {
    val save = saver()
    Grp(tr("Song card", "Şarkı kartı"), "music") {
        BoSwitchRow(tr("Music", "Müzik"), "", IslandPrefs.music) { IslandPrefs.music = it; save() }
        BoSwitchRow(tr("Cover behind the card", "Kartın arkasında kapak"), "", IslandPrefs.artBack) { IslandPrefs.artBack = it; save() }
        BoSwitchRow(tr("Spinning cover", "Dönen kapak"), "", IslandPrefs.spinArt) { IslandPrefs.spinArt = it; save() }
        BoSwitchRow(tr("Time played and left", "Geçen ve kalan süre"), "", IslandPrefs.appTime) { IslandPrefs.appTime = it; save() }
    }
    Grp(tr("Lyrics", "Şarkı sözleri"), "note") {
        BoSwitchRow(tr("Song lyrics", "Şarkı sözleri"), "", IslandPrefs.lyrics) { IslandPrefs.lyrics = it; save() }
        if (IslandPrefs.lyrics) BoSwitchRow(tr("Word-synced only", "Yalnız kelime senkronlu"), "", IslandPrefs.lyricsWords) { IslandPrefs.lyricsWords = it; save() }
    }
}

@Composable
internal fun LightPage() {
    val ctx = LocalContext.current; val save = saver()
    val access = android.provider.Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners").orEmpty().contains("IslandListenerService")
    Grp(tr("Notification light", "Bildirim ışığı"), "light") {
        BoSwitchRow(tr("Light around the camera", "Kamera çevresinde ışık"), tr("While a notification waits, for phones without a light", "Bildirim beklerken, ışığı olmayan telefonlar için"), IslandPrefs.led && access, bold = true) {
            if (it && !access) com.umutk.pulse.ListenerAccess.open(ctx)
            IslandPrefs.led = it; save()
            if (it && IslandService.live == null) { IslandPrefs.on = true; save(); IslandService.start(ctx) }
        }
        BoStatus(access, tr("Notification access is on", "Bildirim erişimi açık"), tr("Needs notification access", "Bildirim erişimi gerekir"), Modifier.padding(top = 4.dp))
        IsPick("light", tr("Style", "Biçim"), listOf("ring" to tr("Ring", "Halka"), "dot" to tr("Dot", "Nokta"), "glow" to tr("Glow", "Parıltı")), IslandPrefs.ledStyle) { IslandPrefs.ledStyle = it; save(); IslandService.relayoutLight() }
        IsPick("speed", tr("Motion", "Hareket"), listOf("pulse" to tr("Pulse", "Nabız"), "swirl" to tr("Swirl", "Dönüş"), "still" to tr("Still", "Sabit")), IslandPrefs.ledAnim) { IslandPrefs.ledAnim = it; save(); IslandService.relayoutLight() }
        IsColor("palette", tr("Colour", "Renk"), if (IslandPrefs.ledAuto) 0 else IslandPrefs.ledColor, tr("Of the app", "Uygulamanın")) { c ->
            IslandPrefs.ledAuto = c == 0; if (c != 0) IslandPrefs.ledColor = c; save()
        }
        IsSlide(tr("Thickness", "Kalınlık"), IslandPrefs.ledWidth, 1f..8f) { IslandPrefs.ledWidth = it; save(); IslandService.relayoutLight() }
        BoSwitchRow(tr("Silent notifications too", "Sessiz bildirimler de"), "", IslandPrefs.ledSilent) { IslandPrefs.ledSilent = it; save() }
        BoButtons { BoBtn(tr("Test the light", "Işığı dene"), IslandPrefs.led && IslandPrefs.on) { IslandService.testLight() } }
    }
}

@Composable
internal fun RootPage() {
    val save = saver()
    var via by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(IslandPrefs.priv) { via = null; IslandPriv.check { via = it } }
    val ok = !via.isNullOrEmpty()
    val okText = when (via) { "root" -> tr("Root works", "Root çalışıyor"); "shizuku" -> tr("Shizuku works", "Shizuku çalışıyor"); else -> "" }
    Grp(tr("Access", "Erişim"), "key") {
        if (!BuildConfig.ROOT_ALLOWED) IsNote(tr("This build has no root or Shizuku features.", "Bu sürümde root ve Shizuku özellikleri yok."))
        else {
            BoStatus(ok, okText, if (via == null) tr("Checking…", "Bakılıyor…") else tr("No root or Shizuku yet", "Henüz root ya da Shizuku yok"))
            IsPick("key", tr("Use", "Kullan"), listOf("auto" to tr("Shizuku, else root", "Shizuku, yoksa root"), "root" to tr("Root", "Root"), "shizuku" to tr("Shizuku", "Shizuku")), IslandPrefs.priv) { IslandPrefs.priv = it; save() }
            BoButtons { BoBtn(tr("Check again", "Yeniden dene")) { via = null; IslandPriv.check { via = it } } }
        }
    }
    Grp(tr("Privacy dots", "Gizlilik noktaları"), "sensors") {
        BoSwitchRow(tr("Privacy dots", "Gizlilik noktaları"), tr("A dot on the island while the camera, microphone or location is in use. Location needs root or Shizuku.", "Kamera, mikrofon ya da konum kullanılırken adada nokta. Konum için root ya da Shizuku gerekir."), IslandPrefs.dots, bold = true) { IslandPrefs.dots = it; save() }
        if (IslandPrefs.dots) {
            BoSwitchRow(tr("Camera", "Kamera"), "", IslandPrefs.dotCam) { IslandPrefs.dotCam = it; save() }
            IsColor("photos", tr("Camera colour", "Kamera rengi"), IslandPrefs.dotCamColor) { IslandPrefs.dotCamColor = it; save() }
            BoSwitchRow(tr("Microphone", "Mikrofon"), "", IslandPrefs.dotMic) { IslandPrefs.dotMic = it; save() }
            IsColor("volume", tr("Microphone colour", "Mikrofon rengi"), IslandPrefs.dotMicColor) { IslandPrefs.dotMicColor = it; save() }
            BoSwitchRow(tr("Location", "Konum"), "", IslandPrefs.dotLoc, enabled = ok, blocked = tr("Needs root or Shizuku", "Root ya da Shizuku gerekir")) { IslandPrefs.dotLoc = it; save() }
            IsColor("compass", tr("Location colour", "Konum rengi"), IslandPrefs.dotLocColor) { IslandPrefs.dotLocColor = it; save() }
            IsPick("sort", tr("Side", "Taraf"), listOf("left" to tr("Left", "Sol"), "right" to tr("Right", "Sağ")), IslandPrefs.dotSide) { IslandPrefs.dotSide = it; save() }
            IsPick("view", tr("Order", "Diziliş"), listOf("row" to tr("In a row", "Yan yana"), "column" to tr("Stacked", "Üst üste")), IslandPrefs.dotStack) { IslandPrefs.dotStack = it; save() }
        }
    }
    Grp(tr("Status bar", "Durum çubuğu"), "notifications") {
        val can = Build.VERSION.SDK_INT >= 29 && ok
        BoSwitchRow(tr("Hide parts of the status bar", "Durum çubuğunun parçalarını gizle"), tr("The island shows them instead", "Onların yerine ada gösterir"), IslandPrefs.sb && can, enabled = can, bold = true,
            blocked = if (Build.VERSION.SDK_INT < 29) tr("Needs Android 10", "Android 10 gerekir") else tr("Needs root or Shizuku", "Root ya da Shizuku gerekir")) { IslandPrefs.sb = it; save() }
        if (IslandPrefs.sb && can) {
            BoSwitchRow(tr("Notification icons", "Bildirim simgeleri"), "", IslandPrefs.sbIcons) { IslandPrefs.sbIcons = it; save() }
            BoSwitchRow(tr("System icons", "Sistem simgeleri"), tr("Wi-Fi, signal, battery", "Wi-Fi, sinyal, pil"), IslandPrefs.sbInfo) { IslandPrefs.sbInfo = it; save() }
            BoSwitchRow(tr("Clock", "Saat"), "", IslandPrefs.sbClock) { IslandPrefs.sbClock = it; save() }
            BoSwitchRow(tr("Pop-up notifications", "Açılır bildirimler"), "", IslandPrefs.sbAlerts) { IslandPrefs.sbAlerts = it; save() }
            IsPick("view", tr("When", "Ne zaman"), listOf("always" to tr("Always", "Her zaman"), "busy" to tr("While the island shows something", "Ada bir şey gösterirken")), IslandPrefs.sbMode) { IslandPrefs.sbMode = it; save() }
            BoSwitchRow(tr("Whole on the lock screen", "Kilit ekranında tam"), "", IslandPrefs.sbLock) { IslandPrefs.sbLock = it; save() }
        }
    }
}
