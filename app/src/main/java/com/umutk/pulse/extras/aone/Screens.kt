@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.umutk.pulse.extras.aone

import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.audiofx.Equalizer
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.roundToInt

private fun f2(v: Float) = "%.2f".format(Locale.US, v)

// ───────────────────────── DISPLAY ASSISTANT ─────────────────────────
@Composable
fun DisplayScreen() {
    val ctx = LocalContext.current
    val su = rememberSu()
    val risky = rememberRisky()
    val modes = remember {
        val d = runCatching { (ctx.getSystemService(Context.DISPLAY_SERVICE) as android.hardware.display.DisplayManager).getDisplay(android.view.Display.DEFAULT_DISPLAY) }.getOrNull()
        val rates = if (Build.VERSION.SDK_INT >= 23) d?.supportedModes?.map { it.refreshRate.roundToInt() } else null
        rates?.distinct()?.sorted()?.takeIf { it.isNotEmpty() } ?: listOf(60, 90, 120)
    }
    var peak by remember { mutableStateOf(ctx.readSetting(Ns.SYSTEM, "peak_refresh_rate")?.toFloatOrNull()?.roundToInt()) }

    Sec(tl("Yenileme hızı")) {
        ChoiceRow(tl("Yenileme hızı"), modes.map { it to "$it Hz" } + (-1 to "Adaptif"), peak, "Speed") { hz ->
            peak = hz
            su(if (hz == -1) "${put(Ns.SYSTEM, "peak_refresh_rate", "${modes.maxOrNull() ?: 120}.0")}; ${put(Ns.SYSTEM, "min_refresh_rate", "0.0")}; ${put(Ns.SECURE, "refresh_rate_mode", "1")}"
            else "${put(Ns.SYSTEM, "peak_refresh_rate", "$hz.0")}; ${put(Ns.SYSTEM, "min_refresh_rate", "$hz.0")}; ${put(Ns.SECURE, "refresh_rate_mode", if (hz > 60) "2" else "0")}")
        }
    }

    Sec(tl("Ekran zaman aşımı")) {
        val to = ctx.readSetting(Ns.SYSTEM, "screen_off_timeout")?.toIntOrNull() ?: 30000
        var sel by remember { mutableIntStateOf(to) }
        ChoiceRow(tl("Ekran zaman aşımı"), listOf(15 to "15 sn", 30 to "30 sn", 60 to "1 dk", 120 to "2 dk", 300 to "5 dk", 600 to "10 dk", 1800 to "30 dk", 86400 to "∞").map { (s, l) -> s * 1000 to l }, sel, "Timer") {
            sel = it; su(put(Ns.SYSTEM, "screen_off_timeout", "$it"))
        }
        FlagSwitch("Ekranı açık tut", "keep_on_global", tl("Erişilebilirlik servisiyle, her uygulamada"), "WbSunny") { AOneService.instance?.keepOn(it) }
        var cur by remember { mutableStateOf(false) }
        SwitchRow(tl("Ekran perdesi"), tl("Ekran kararır, dokunmatik çalışmaya devam eder"), cur, "Contrast") { cur = it; AOneService.setCurtain(it) }
    }

    Sec(tl("Parlaklık")) {
        SettingSwitch(tl("Uyarlanabilir parlaklık"), Ns.SYSTEM, "screen_brightness_mode", icon = "BrightnessAuto")
        var spd by remember { mutableStateOf(ctx.readSetting(Ns.GLOBAL, "darkening_rate_ratio") ?: "1") }
        ChoiceRow(tl("Parlaklık değişim hızı (Samsung)"), listOf("1" to "1x", "2" to "2x", "4" to "4x"), spd, "Speed") { spd = it; su(put(Ns.GLOBAL, "darkening_rate_ratio", it)) }
        SettingSwitch(tl("Ekstra karartma"), Ns.SECURE, "reduce_bright_colors_activated", "Android 12+", icon = "BrightnessLow")
        val lvl = ctx.readSetting(Ns.SECURE, "reduce_bright_colors_level")?.toFloatOrNull() ?: 30f
        ValueSlider(tl("Karartma yoğunluğu"), lvl, 0f..100f, fmt = { "${it.roundToInt()}%" }, onChange = {}) { su(put(Ns.SECURE, "reduce_bright_colors_level", "${it.roundToInt()}")) }
        val br = ctx.readSetting(Ns.SYSTEM, "screen_brightness")?.toFloatOrNull() ?: 128f
        ValueSlider(tl("Parlaklık (ham)"), br, 1f..255f, fmt = { "${it.roundToInt()}" }, onChange = {}) { su(put(Ns.SYSTEM, "screen_brightness", "${it.roundToInt()}")) }
    }

    Label("Çözünürlük · DPI")
    var info by remember { mutableStateOf("") }
    var phys by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val suInfo = rememberSu(quiet = true) { r ->
        info = r.out
        Regex("Physical size: (\\d+)x(\\d+)").find(r.out)?.let { phys = it.groupValues[1].toInt() to it.groupValues[2].toInt() }
    }
    LaunchedEffect(Unit) { suInfo("wm size; wm density") }
    var w by remember { mutableStateOf("") }
    var h by remember { mutableStateOf("") }
    var dpi by remember { mutableStateOf("") }
    NCard {
        if (info.isNotBlank()) Text(info, style = MonoStyle, color = Cs.onSurfaceVariant)
        phys?.let { (pw, ph) ->
            Spacer(Modifier.height(8.dp))
            ActRow {
                listOf(1f to tl("Tam"), 0.75f to "%75", 2f / 3 to "%66", 0.5f to "%50").forEach { (k, l) ->
                    ActBtn(l) { if (k == 1f) su("wm size reset") else risky("wm size ${(pw * k).roundToInt()}x${(ph * k).roundToInt()}", "wm size reset") }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Genişlik", w, Modifier.weight(1f)) { w = it }
            NumField(tl("Yükseklik"), h, Modifier.weight(1f)) { h = it }
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NButton(tl("Uygula"), Modifier.weight(1f)) { if (w.isNotBlank() && h.isNotBlank()) risky("wm size ${w}x$h", "wm size reset") }
            NOutlined(tl("Sıfırla"), Modifier.weight(1f)) { su("wm size reset") }
        }
        Spacer(Modifier.height(12.dp))
        NumField("DPI", dpi, Modifier.fillMaxWidth()) { dpi = it }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NButton(tl("Uygula"), Modifier.weight(1f)) { if (dpi.isNotBlank()) risky("wm density $dpi", "wm density reset") }
            NOutlined(tl("Sıfırla"), Modifier.weight(1f)) { su("wm density reset") }
        }
    }

    Sec("Animasyon") {
        listOf("window_animation_scale" to tl("Pencere"), "transition_animation_scale" to tl("Geçiş"), "animator_duration_scale" to tl("Animatör")).forEach { (k, n) ->
            val cur = ctx.readSetting(Ns.GLOBAL, k)?.toFloatOrNull() ?: 1f
            ValueSlider(n, cur, 0f..2f, steps = 7, fmt = { "${f2(it)}x" }, onChange = {}) { su(put(Ns.GLOBAL, k, f2(it))) }
        }
        SettingSwitch(tl("Animasyonları kaldır"), Ns.SECURE, "accessibility_disable_animations", icon = "Animation")
    }

    Sec(tl("Diğer")) {
        SettingSwitch(tl("Always On Display (Samsung)"), Ns.SYSTEM, "aod_mode", icon = "AccessTime")
        SettingSwitch(tl("Dokunma hassasiyeti (Samsung)"), Ns.SYSTEM, "auto_adjust_touch", icon = "PanTool")
        SettingSwitch(tl("Tek el modu (Samsung)"), Ns.SYSTEM, "any_screen_enabled", icon = "BackHand")
        SettingSwitch(tl("Dokunuşları göster"), Ns.SYSTEM, "show_touches", icon = "Fingerprint")
        SettingSwitch(tl("İşaretçi konumu"), Ns.SYSTEM, "pointer_location", icon = "MyLocation")
        SettingSwitch(tl("Şarjda uyanık kal"), Ns.GLOBAL, "stay_on_while_plugged_in", on = "7", icon = "Power")
        SettingSwitch(tl("Otomatik döndürme"), Ns.SYSTEM, "accelerometer_rotation", icon = "ScreenRotation")
    }
}

@Composable
fun NumField(label: String, v: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    AField(v, { s -> onChange(s.filter { it.isDigit() }) }, modifier, hint = tl(label), singleLine = true, number = true, mono = true)
}

// ───────────────────────── SOUND ASSISTANT ─────────────────────────
/** The boot script of the volume steps; removed by "restore default volume steps". */
private const val VOL_SCRIPT = "/data/adb/service.d/aone_volsteps.sh"

@Composable
fun SoundScreen() {
    val ctx = LocalContext.current
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val su = rememberSu()
    Sec(tl("Ses seviyeleri")) {
        listOf(
            AudioManager.STREAM_MUSIC to tl("Medya"), AudioManager.STREAM_RING to tl("Zil"),
            AudioManager.STREAM_NOTIFICATION to tl("Bildirim"), AudioManager.STREAM_ALARM to tl("Alarm"),
            AudioManager.STREAM_VOICE_CALL to tl("Arama"), AudioManager.STREAM_SYSTEM to tl("Sistem"),
        ).forEach { (s, name) ->
            val max = am.getStreamMaxVolume(s)
            ValueSlider(name, am.getStreamVolume(s).toFloat(), 0f..max.toFloat(), steps = (max - 1).coerceAtLeast(0),
                fmt = { "${it.roundToInt()}/$max" }, onChange = { runCatching { am.setStreamVolume(s, it.roundToInt(), 0) } }, onDone = {})
        }
    }

    SoundAssistantSection()

    Label(tl("Ekolayzır"))
    EqCard()

    Sec(tl("Ses tuşları")) {
        SettingSwitch(tl("Ses tuşları yalnızca medyayı ayarlasın (Samsung)"), Ns.SYSTEM, "adjust_media_volume_only", icon = "VolumeUp")
        FlagSwitch(tl("Uzun bas: sonraki / önceki parça"), "vol_music", tl("Ekran açıkken. Servis gerekir."), "SkipNext")
        FlagSwitch(tl("Sadece müzik çalarken"), "vol_music_only_playing", null, "MusicNote")
    }

    Label(tl("Gelişmiş ses adımı"))
    var steps by remember { mutableStateOf("") }
    val ask = rememberAsk()
    NCard {
        Hint(tl("Medya ses adım sayısı (varsayılan 15). resetprop ile uygulanır, yeniden başlatma gerekir."))
        ChoiceRow(tl("Medya ses adımı"), listOf("15", "25", "30", "50", "75", "100", "150").map { it to it }, steps.ifBlank { null }, "VolumeUp") { steps = it }
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NButton(tl("Uygula"), Modifier.weight(1f)) {
                if (steps.isNotBlank()) ask("Medya ses adımı", "resetprop ile bir sistem özelliği değiştirilir. Geri almak için “Varsayılan ses adımına dön” yeter.") { su(Root.prop("ro.config.media_vol_steps", steps)) }
            }
            NOutlined(tl("Açılışta uygula"), Modifier.weight(1f)) {
                val n = steps.toIntOrNull()
                if (n != null) ask("Açılışta uygula", "Her açılışta çalışan bir betik yazılır: /data/adb/service.d/aone_volsteps.sh. “Varsayılan ses adımına dön” betiği siler.") {
                    su("mkdir -p /data/adb/service.d && printf '#!/system/bin/sh\\nresetprop ro.config.media_vol_steps $n\\n' > $VOL_SCRIPT && chmod 755 $VOL_SCRIPT")
                }
            }
        }
        NOutlined("Varsayılan ses adımına dön", Modifier.fillMaxWidth()) {
            steps = ""; su("rm -f $VOL_SCRIPT; command -v resetprop >/dev/null 2>&1 && resetprop --delete ro.config.media_vol_steps; true")
        }
    }

    Sec(tl("Erişilebilirlik · efektler")) {
        SettingSwitch(tl("Mono ses"), Ns.SYSTEM, "master_mono", icon = "SpatialAudioOff")
        val bal = ctx.readSetting(Ns.SYSTEM, "master_balance")?.toFloatOrNull() ?: 0f
        ValueSlider(tl("Sol / Sağ denge"), bal, -1f..1f, steps = 19, fmt = { "%+.1f".format(it) }, onChange = {}) { su(put(Ns.SYSTEM, "master_balance", f2(it))) }
        SettingSwitch(tl("Dokunma sesleri"), Ns.SYSTEM, "sound_effects_enabled", icon = "TouchApp")
        SettingSwitch(tl("Dokunmatik titreşim"), Ns.SYSTEM, "haptic_feedback_enabled", icon = "Vibration")
        SettingSwitch(tl("Tuş takımı sesleri"), Ns.SYSTEM, "dtmf_tone", icon = "Dialpad")
        SettingSwitch(tl("Şarj sesi"), Ns.GLOBAL, "charging_sounds_enabled", icon = "BatteryChargingFull")
        SettingSwitch(tl("Şarj titreşimi"), Ns.SECURE, "charging_vibration_enabled", icon = "Vibration")
        SettingSwitch(tl("Ekran kilidi sesi"), Ns.SYSTEM, "lockscreen_sounds_enabled", icon = "Lock")
    }
}

@Composable
fun EqCard() {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(Rules.flag(ctx, "eq_on")) }
    var rev by remember { mutableIntStateOf(0) }
    val info = remember {
        runCatching {
            val e = Equalizer(0, 0)
            val r = e.bandLevelRange
            val bands = (0 until e.numberOfBands).map { b -> e.getCenterFreq(b.toShort()) / 1000 }
            e.release(); Triple(r[0].toInt(), r[1].toInt(), bands)
        }.getOrNull()
    }
    NCard {
        SwitchRow(tl("Global ekolayzır"), tl("Tüm uygulamalara uygulanır"), on, "GraphicEq") {
            on = it; Rules.setFlag(ctx, "eq_on", it); AOneCoreService.sync(ctx); AOneCoreService.applyEq(ctx)
        }
        if (info == null) { Hint(tl("Bu cihaz global ekolayzırı desteklemiyor.")); return@NCard }
        val (lo, hi, bands) = info
        ActRow {
            listOf(tl("Düz") to List(10) { 0 }, tl("Bas") to listOf(600, 400, 0, 0, 0), tl("Vokal") to listOf(-200, 0, 400, 300, 0), tl("Tiz") to listOf(0, 0, 0, 400, 600)).forEach { (n, vals) ->
                ActBtn(n) {
                    bands.indices.forEach { b -> Rules.setStr(ctx, "eq_b$b", "${vals.getOrElse(b) { 0 }.coerceIn(lo, hi)}") }
                    AOneCoreService.applyEq(ctx); rev++
                }
            }
        }
        key(rev) {
            bands.forEachIndexed { b, hz ->
                val cur = Rules.str(ctx, "eq_b$b", "0").toFloat()
                ValueSlider(if (hz >= 1000) "${hz / 1000} kHz" else "$hz Hz", cur, lo.toFloat()..hi.toFloat(), fmt = { "%+.1f dB".format(it / 100) }, onChange = {}) {
                    Rules.setStr(ctx, "eq_b$b", "${it.roundToInt()}"); AOneCoreService.applyEq(ctx)
                }
            }
        }
        ValueSlider("Bas güçlendirici", Rules.str(ctx, "eq_bass", "0").toFloat(), 0f..1000f, fmt = { "${(it / 10).roundToInt()}%" }, onChange = {}) {
            Rules.setStr(ctx, "eq_bass", "${it.roundToInt()}"); AOneCoreService.applyEq(ctx)
        }
        ValueSlider("Surround (virtualizer)", Rules.str(ctx, "eq_virt", "0").toFloat(), 0f..1000f, fmt = { "${(it / 10).roundToInt()}%" }, onChange = {}) {
            Rules.setStr(ctx, "eq_virt", "${it.roundToInt()}"); AOneCoreService.applyEq(ctx)
        }
        ValueSlider("Ses yükseltici", Rules.str(ctx, "eq_loud", "0").toFloat(), 0f..2000f, fmt = { "+%.1f dB".format(it / 100) }, onChange = {}) {
            Rules.setStr(ctx, "eq_loud", "${it.roundToInt()}"); AOneCoreService.applyEq(ctx)
        }
    }
}

// ───────────────────────── CAMERA ASSISTANT ─────────────────────────
private const val PROP_NOTE = "Sistem özellikleri değiştirilir (resetprop). “Varsayılana dön” hepsini siler; kalıcı olanlar yeniden başlatınca da kalkar."
private val HAL_PROPS = listOf("persist.camera.HAL3.enabled", "persist.vendor.camera.HAL3.enabled", "persist.camera.eis.enable")

/** Deletes the properties again (resetprop --delete, with -p for the persistent copy); without resetprop a persistent one is emptied. */
private fun unprop(keys: List<String>) = "if command -v resetprop >/dev/null 2>&1; then " + keys.joinToString("; ") { "resetprop -p --delete $it; resetprop --delete $it" } +
    "; else " + keys.joinToString("; ") { "setprop $it ''" } + "; fi; true"

@Composable
fun CameraScreen() {
    val ctx = LocalContext.current
    val su = rememberSu()
    val ask = rememberAsk()
    CameraAssistantSection()
    Sec("Deklanşör") {
        SettingSwitch(tl("Deklanşör sesini zorla (Samsung)"), Ns.SYSTEM, "csc_pref_camera_forced_shuttersound_key", tl("Kapalı = sessiz çekim"), icon = "CameraAlt")
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NButton(tl("Sessiz yap"), Modifier.weight(1f)) {
                ask("Sessiz yap", PROP_NOTE) { su(put(Ns.SYSTEM, "csc_pref_camera_forced_shuttersound_key", "0") + "; " + Root.prop("ro.camera.sound.forced", "0") + "; " + Root.prop("audio.camerasound.force", "false")) }
            }
            NOutlined(tl("Sesli yap"), Modifier.weight(1f)) {
                ask("Sesli yap", PROP_NOTE) { su(put(Ns.SYSTEM, "csc_pref_camera_forced_shuttersound_key", "1") + "; " + Root.prop("ro.camera.sound.forced", "1")) }
            }
        }
    }
    Sec("Camera2 / HAL3") {
        Hint(tl("GCam vb. için HAL3 bayraklarını açar (cihaza göre etkisi değişir)."))
        NButton(tl("HAL3 aç"), Modifier.fillMaxWidth()) { ask("HAL3 aç", PROP_NOTE) { su(HAL_PROPS.joinToString("; ") { Root.prop(it, "1") }) } }
        NOutlined("HAL3 kapat", Modifier.fillMaxWidth()) { ask("HAL3 kapat", PROP_NOTE) { su(HAL_PROPS.joinToString("; ") { Root.prop(it, "0") }) } }
        NOutlined("Varsayılana dön", Modifier.fillMaxWidth()) { su(unprop(HAL_PROPS + listOf("ro.camera.sound.forced", "audio.camerasound.force"))) }
        Spacer(Modifier.height(6.dp))
        NOutlined(tl("Kamera servisini yeniden başlat"), Modifier.fillMaxWidth()) { su("pkill -f cameraserver; true") }
        Spacer(Modifier.height(6.dp))
        NOutlined(tl("Samsung Kamera'yı zorla durdur"), Modifier.fillMaxWidth()) { su("am force-stop com.sec.android.app.camera") }
    }
    Label(tl("Kameralar"))
    val cams = remember {
        try {
            val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cm.cameraIdList.map { id ->
                val c = cm.getCameraCharacteristics(id)
                val face = when (c.get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_FRONT -> tl("ÖN"); CameraCharacteristics.LENS_FACING_BACK -> tl("ARKA"); else -> tl("HARİCİ")
                }
                val lvl = when (c.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)) {
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "LEGACY"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "LIMITED"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "FULL"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "LEVEL_3"
                    else -> "EXTERNAL"
                }
                val px = c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
                val mp = if (px != null) "%.1f MP".format(px.width * px.height / 1_000_000f) else "?"
                val f = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.firstOrNull()?.let { "%.1fmm".format(it) } ?: ""
                val ois = if ((c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)?.size ?: 0) > 1) "OIS" else ""
                Triple(id, "$face · $lvl", "$mp  $f  $ois")
            }
        } catch (e: Exception) { listOf(Triple("?", tl("Okunamadı"), e.message ?: "")) }
    }
    NCard { cams.forEach { (id, a, b) -> SettingRow("#$id  $a", b, "Camera") } }
}

// ───────────────────────── QUICKSTAR ─────────────────────────
val SB_ICONS = listOf(
    "wifi" to "Wi‑Fi", "mobile" to "Mobil", "airplane" to "Uçak", "bluetooth" to "Bluetooth",
    "alarm_clock" to "Alarm", "volume" to "Ses", "zen" to "Rahatsız etme", "nfc" to "NFC",
    "rotate" to "Döndürme", "headset" to "Kulaklık", "location" to "Konum", "hotspot" to "Hotspot",
    "vpn" to "VPN", "cast" to "Yayın", "data_saver" to "Veri tasarrufu", "ethernet" to "Ethernet",
    "managed_profile" to "İş profili", "screen_record" to "Ekran kaydı", "mute" to "Sessiz",
    "speakerphone" to "Hoparlör", "power_saver" to "Güç tasarrufu", "battery" to "Pil", "clock" to "Saat",
)

@Composable
fun QuickScreen() {
    val ctx = LocalContext.current
    val su = rememberSu()
    val hidden = remember {
        mutableStateListOf<String>().apply { addAll((ctx.readSetting(Ns.SECURE, "icon_blacklist") ?: "").split(",").filter { it.isNotBlank() }) }
    }
    Sec(tl("Simple Indicator")) {
        Hint(tl("Seçili ikonlar durum çubuğundan gizlenir."))
        SB_ICONS.forEach { (k, n) ->
            Row(Modifier.fillMaxWidth().clip(boxShape()).clickable { if (k in hidden) hidden.remove(k) else hidden.add(k) }.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                AIcon(iconFor(k), null, tint = if (k in hidden) Cs.onSurfaceVariant else Cs.onSurface, size = 20.dp); Spacer(Modifier.width(12.dp))
                Text(tl(n), Modifier.weight(1f), style = Ty.bodyLarge, color = Cs.onSurface)
                PCheck(k in hidden, { if (it) hidden.add(k) else hidden.remove(k) })
            }
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NButton(tl("Uygula"), Modifier.weight(1f)) {
                su(if (hidden.isEmpty()) del(Ns.SECURE, "icon_blacklist") else put(Ns.SECURE, "icon_blacklist", hidden.joinToString(",")))
            }
            NOutlined(tl("Hepsini göster"), Modifier.weight(1f)) { hidden.clear(); su(del(Ns.SECURE, "icon_blacklist")) }
        }
    }
    Sec(tl("Saat · Pil")) {
        SettingSwitch(tl("Saniyeyi göster"), Ns.SECURE, "clock_seconds", icon = "Timer")
        var iconOnly by remember {
            mutableStateOf((ctx.readSetting(Ns.SYSTEM, "display_battery_percentage") ?: ctx.readSetting(Ns.SYSTEM, "status_bar_show_battery_percent")) != "1")
        }
        SwitchRow("Yalnızca pil simgesi", null, iconOnly, "BatteryFull") {
            iconOnly = it
            val v = if (it) "0" else "1"
            su(put(Ns.SYSTEM, "status_bar_show_battery_percent", v) + "; " + put(Ns.SYSTEM, "display_battery_percentage", v))
        }
        val prefs = remember { ctx.hookPrefs() }
        HOOK_GROUPS.flatMap { it.second }.firstOrNull { it.key == "sui_batt_nobolt" }?.let { HookRow(it, prefs) }
        SettingSwitch(tl("Ağ hızı (Samsung)"), Ns.SYSTEM, "show_network_speed", icon = "Speed")
        SettingSwitch(tl("Bildirim ikonları (Samsung)"), Ns.SYSTEM, "status_bar_show_notification_icon", icon = "Notifications")
    }
    QsIconSection()
    Label("Panel renkleri (Hex)")
    HexScreen(standalone = false)
    NotifTest()
    Sec(tl("Bildirimler")) {
        SettingSwitch(tl("Açılır bildirimler"), Ns.GLOBAL, "heads_up_notifications_enabled", icon = "NotificationsActive")
        SettingSwitch(tl("Bildirim ertele"), Ns.SECURE, "show_notification_snooze", icon = "Snooze")
        SettingSwitch(tl("Bildirim geçmişi"), Ns.SECURE, "notification_history_enabled", icon = "History")
        SettingSwitch(tl("Kilit ekranında bildirimler"), Ns.SECURE, "lock_screen_show_notifications", icon = "Lock")
        SettingSwitch(tl("Bildirim noktaları"), Ns.SECURE, "notification_badging", icon = "Circle")
    }
    Sec("QuickStar") {
        SettingSwitch("Notification Multi-Window", Ns.GLOBAL, "notification_freeform_menuitem", tl("Bildirim menüsünde açılır pencere butonu"), icon = "OpenInNew")
        SettingSwitch(tl("Panel renklendirme"), Ns.GLOBAL, "peace_coloring_enabled", tl("QuickStar renk profilini aç/kapat"), icon = "Palette")
        SettingSwitch(tl("24 saat biçimi"), Ns.SYSTEM, "time_12_24", on = "24", off = "12", icon = "Schedule")
    }
    Sec(tl("Paneller")) {
        ActRow {
            ActBtn(tl("Bildirimler")) { su("cmd statusbar expand-notifications") }
            ActBtn(tl("Hızlı ayarlar")) { su("cmd statusbar expand-settings") }
            ActBtn(tl("Kapat")) { su("cmd statusbar collapse") }
            ActBtn("SystemUI yenile") { su("pkill -f com.android.systemui") }
        }
    }
}

// ───────────────────────── REGISTAR ─────────────────────────
data class Act(val name: String, val cmd: String, val danger: Boolean = false)

val ACTIONS = listOf(
    Act("Yeniden başlat", "svc power reboot || reboot", true),
    Act("Hızlı yeniden başlat", "setprop ctl.restart zygote", true),
    Act("Recovery", "reboot recovery", true),
    Act("Bootloader", "reboot bootloader", true),
    Act("Download modu (Samsung)", "reboot download", true),
    Act("Kapat", "reboot -p", true),
    Act("SystemUI yenile", "pkill -f com.android.systemui"),
    Act("Ekranı kilitle", "input keyevent 223"),
    Act("Ekran görüntüsü", "input keyevent 120"),
    Act("Son uygulamalar", "input keyevent 187"),
    Act("Ana ekran", "input keyevent 3"),
    Act("Geri", "input keyevent 4"),
    Act("Asistan", "input keyevent 219"),
    Act("Bildirim paneli", "cmd statusbar expand-notifications"),
    Act("Hızlı ayarlar", "cmd statusbar expand-settings"),
    Act("Oynat / duraklat", "input keyevent 85"),
    Act("Sonraki parça", "input keyevent 87"),
    Act("Kamera", "am start -a android.media.action.STILL_IMAGE_CAMERA"),
    Act("Wi‑Fi aç/kapa", "if [ \"\$(settings get global wifi_on)\" = 1 ]; then svc wifi disable; else svc wifi enable; fi"),
)

@Composable
fun RegiScreen() {
    val ctx = LocalContext.current
    val su = rememberSu()

    Sec("Back‑Tap") {
        FlagSwitch(tl("Arkaya dokunma"), "backtap", tl("Telefonun arkasına 2 veya 3 kez vur"), "TouchApp") { AOneCoreService.sync(ctx) }
        var sens by remember { mutableStateOf(Rules.str(ctx, "backtap_sens", "2")) }
        ChoiceRow(tl("Hassasiyet"), listOf("1" to tl("Düşük"), "2" to tl("Orta"), "3" to tl("Yüksek")), sens, "Tune") { sens = it; Rules.setStr(ctx, "backtap_sens", it) }
        listOf("backtap_double" to tl("Çift dokunma"), "backtap_triple" to tl("Üçlü dokunma")).forEach { (key, label) ->
            var cur by remember { mutableStateOf(Rules.str(ctx, key, "")) }
            ChoiceRow(label, listOf("" to tl("Kapalı")) + ACTIONS.filter { !it.danger }.map { it.cmd to it.name }, cur, iconOf = { if (it.isBlank()) "Block" else cmdIcon(it) }) { cur = it; Rules.setStr(ctx, key, it) }
        }
    }

    SideKeySection()

    Sec(tl("Hareketler · tuşlar")) {
        SettingSwitch(tl("Çift dokunarak uyandır"), Ns.SECURE, "double_tap_to_wake", icon = "TouchApp")
        SettingSwitch(tl("Çift dokunarak kapat (Samsung)"), Ns.SYSTEM, "double_tab_to_sleep", icon = "Bedtime")
        SettingSwitch(tl("Kaldırınca uyandır"), Ns.SECURE, "wake_gesture_enabled", icon = "PhoneAndroid")
        SettingSwitch(tl("Güç tuşuna 2 kez: kamera"), Ns.SECURE, "camera_double_tap_power_gesture_disabled", on = "0", off = "1", icon = "PhotoCamera")
        SettingSwitch(tl("Ters çevirince sessize al"), Ns.SYSTEM, "flip_to_mute_enabled", icon = "VolumeOff")
        SettingSwitch(tl("Güç tuşu aramayı bitirsin"), Ns.SECURE, "incall_power_button_behavior", on = "2", off = "1", icon = "CallEnd")
    }
}

// ───────────────────────── BATTERY ─────────────────────────
@Composable
fun BatteryScreen() {
    val su = rememberSu()
    var info by remember { mutableStateOf("") }
    val q = rememberSu(quiet = true) { info = it.out }
    LaunchedEffect(Unit) { q("dumpsys battery | grep -E 'level|temperature|voltage|status|health'") }
    Sec(tl("Durum")) {
        val lines = info.trim().lines()
        val head = lines.takeWhile { "ACTION_BATTERY_CHANGED" !in it }
        val log = lines.drop(head.size)
        Text(head.joinToString("\n") { it.trim() }.ifBlank { "…" }, style = MonoStyle, color = Cs.onSurfaceVariant)
        if (log.isNotEmpty()) {
            var open by remember { mutableStateOf(false) }
            Spacer(Modifier.height(8.dp))
            Text(log.asReversed().joinToString("\n") { it.trim() }, maxLines = if (open) Int.MAX_VALUE else 5,
                overflow = TextOverflow.Ellipsis, style = MonoStyle, color = Cs.onSurfaceVariant)
            Pill(tl(if (open) "Daralt" else "Günlüğün tamamı"), open) { open = !open }
        }
    }
    Sec(tl("Şarj (Samsung)")) {
        SettingSwitch(tl("Pili koru (%85 sınırı)"), Ns.GLOBAL, "protect_battery", icon = "BatterySaver")
        SettingSwitch(tl("Hızlı şarj"), Ns.SYSTEM, "adaptive_fast_charging", icon = "Bolt")
        SettingSwitch(tl("Süper hızlı şarj"), Ns.SYSTEM, "super_fast_charging", icon = "ElectricBolt")
        SettingSwitch(tl("Hızlı kablosuz şarj"), Ns.SYSTEM, "wireless_fast_charging", icon = "Wifi")
    }
    Sec(tl("Güç")) {
        SettingSwitch(tl("Güç tasarrufu"), Ns.GLOBAL, "low_power", icon = "EnergySavingsLeaf")
        SettingSwitch(tl("Uyarlanabilir pil"), Ns.GLOBAL, "adaptive_battery_management_enabled", icon = "AutoMode")
        Spacer(Modifier.height(6.dp))
        ActRow {
            ActBtn(tl("Pil istatistiğini sıfırla")) { su("dumpsys batterystats --reset") }
            ActBtn(tl("Doze'a zorla")) { su("dumpsys deviceidle force-idle") }
            ActBtn(tl("Doze'dan çık")) { su("dumpsys deviceidle unforce") }
        }
    }
}
