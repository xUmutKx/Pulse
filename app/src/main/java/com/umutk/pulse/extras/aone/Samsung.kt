package com.umutk.pulse.extras.aone

import androidx.compose.foundation.border
import com.umutk.pulse.PSlider
import com.umutk.pulse.T
import androidx.compose.material3.Text
import com.umutk.pulse.PProgress
import android.app.Service
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.IBinder
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.concurrent.thread
import kotlin.math.roundToInt

// ───────────────────────── CAMERA ASSISTANT (Samsung Kamera sağlayıcısı) ─────────────────────────

/** Camera Assistant'ın Samsung Kamera'ya gönderdiği 73 ayarın başlıkları. */
val CAM_TITLES = linkedMapOf(
    "auto_hdr" to "Auto HDR", "fast_shutter" to "Capture speed", "fast_shutter_option" to "Capture speed option",
    "high_resolution_fast_shutter" to "High resolution capture speed", "capture_when_pressed" to "Quick tap shutter",
    "inactivity_timer" to "Camera timeout", "recording_inactivity_timer" to "Dim screen while recording",
    "auto_lens_switching" to "Auto lens switching", "auto_zoom_style" to "Auto zoom style", "centered_zoom" to "Centered zoom",
    "ai_zoom_x2" to "2x zoom shortcut", "crop_zoom_x2" to "2x crop zoom shortcut", "crop_zoom_x10" to "10x crop zoom shortcut",
    "zoom_x2" to "2x zoom", "zoom_x100" to "100x zoom", "digital_zoom_upscale" to "Upscale digital zoom",
    "adaptive_pixel" to "Adaptive pixel", "picture_resolution_24mp" to "24 MP in Photo mode", "keep_24mp_resolution" to "Keep 24 MP settings",
    "soften_picture" to "Soften picture", "soften_picture_v2" to "Soften picture", "video_softening" to "Video softening",
    "distortion_correction" to "Distortion correction", "anamorphic_lens_type" to "Anamorphic lens correction", "dof_adapter" to "DOF adapter correction",
    "optical_image_stabilization" to "Optical image stabilization", "hdr10_plus" to "HDR10+ video", "night_mode" to "Night mode",
    "night_video_menu" to "Night video", "quick_take" to "Video recording in Photo mode", "single_take_mode" to "Single take",
    "directors_view_mode" to "Director's view", "dual_recording_mode" to "Dual recording", "stereo_capture" to "Stereo capture",
    "focus_priority_mode" to "Prioritize focus over speed", "focus_peaking_always_on" to "Focus peaking in Pro modes",
    "focus_peaking_intensity" to "Focus peaking intensity", "focus_peaking_color" to "Focus peaking color",
    "af_transition_speed_photo" to "AF speed (photo)", "af_transition_speed_video" to "AF speed (video)",
    "af_shift_sensitivity_photo" to "AF sensitivity (photo)", "af_shift_sensitivity_video" to "AF sensitivity (video)",
    "touch_af_ae_in_pro_video_mode" to "Touch AF/AE in Pro video", "minimum_shutter_speed" to "Minimum shutter speed", "maximum_iso" to "Maximum ISO",
    "motion_photo_shutter_sound_type" to "Motion photo shutter sound", "motion_photo_shutter_sound_timing" to "Motion photo sound timing",
    "timer_interval" to "Timer interval", "timer_shot_count" to "Timer shot count", "timer_shot_interval" to "Timer shot interval",
    "swipe_shutter_button_to" to "Swipe shutter button to edge", "clean_hdmi" to "Clean preview on HDMI", "usb_storage" to "Save videos to USB storage",
    "recording_8k_when_mirroring" to "8K recording when mirroring", "recording_audio_monitoring" to "Audio monitoring",
    "tilta_wireless_lens_controller" to "Tilta wireless lens controller", "customize_indicators" to "Customize indicators",
    "customize_indicators_photo_flash" to "Indicator · photo flash", "customize_indicators_photo_timer" to "Indicator · photo timer",
    "customize_indicators_photo_ratio" to "Indicator · photo ratio", "customize_indicators_photo_resolution" to "Indicator · photo resolution",
    "customize_indicators_photo_motion_photo" to "Indicator · motion photo", "customize_indicators_photo_exposure_value" to "Indicator · photo EV",
    "customize_indicators_photo_filter" to "Indicator · photo filter", "customize_indicators_photo_face" to "Indicator · face",
    "customize_indicators_photo_white_balance" to "Indicator · white balance", "customize_indicators_video_flash" to "Indicator · video flash",
    "customize_indicators_video_super_steady" to "Indicator · super steady", "customize_indicators_video_ratio" to "Indicator · video ratio",
    "customize_indicators_video_resolution" to "Indicator · video resolution", "customize_indicators_video_exposure_value" to "Indicator · video EV",
    "customize_indicators_video_filter" to "Indicator · video filter", "customize_indicators_video_auto_framing" to "Indicator · auto framing",
    "auto_lens_switching_temp" to "Auto lens switching (temp)", "pro_mode_presets" to "Pro mode presets", "reset_camera_assistant_settings" to "Reset",
)

/** Çok değerli ayarlar (anahtar yerine adım kontrolü). */
val CAM_MULTI = setOf(
    "auto_zoom_style", "inactivity_timer", "recording_inactivity_timer", "maximum_iso", "minimum_shutter_speed", "timer_interval",
    "timer_shot_count", "timer_shot_interval", "motion_photo_shutter_sound_type", "motion_photo_shutter_sound_timing", "swipe_shutter_button_to",
    "focus_peaking_intensity", "focus_peaking_color", "af_transition_speed_photo", "af_transition_speed_video", "af_shift_sensitivity_photo",
    "af_shift_sensitivity_video", "anamorphic_lens_type", "soften_picture", "soften_picture_v2", "video_softening", "fast_shutter_option",
)
private val CAM_SKIP = setOf("SettingKeys", "camera_features", "result", "pro_mode_presets", "reset_camera_assistant_settings", "auto_lens_switching_temp")

@Composable
fun CameraAssistantSection() {
    val scope = rememberCoroutineScope()
    var vals by remember { mutableStateOf<Map<String, String>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }

    fun load() = scope.launch {
        err = null
        val r = Bridge.run("call", Bridge.CAM, "get", "450020000", "as=${Bridge.CAM_ASSIST}")
        err = r["ERR"]
        val keys = r["SettingKeys"]?.split(',')?.filter { it.isNotBlank() }.orEmpty()
        vals = (if (keys.isNotEmpty()) keys.associateWith { r[it] ?: "" } else r.filterKeys { it !in CAM_SKIP && it != "ERR" })
            .filterKeys { it !in CAM_SKIP }
    }
    LaunchedEffect(Unit) { load() }

    fun set(k: String, v: Int) {
        vals = vals?.plus(k to "$v")
        scope.launch {
            val r = Bridge.run("call", Bridge.CAM, "set", "-", "as=${Bridge.CAM_ASSIST}", "SettingKeys:sl:$k", "$k:i:$v")
            Root.exec("am broadcast -a com.samsung.android.app.cameraassistant.REQUEST_NOTICE -p com.sec.android.app.camera >/dev/null 2>&1")
            r["ERR"]?.let { err = it }
        }
    }

    Sec("Camera Assistant") {
        when {
            vals == null -> PProgress(null)
            vals!!.isEmpty() -> {
                Hint(tl("Samsung Kamera ayarları okunamadı. Samsung Kamera yüklü ve root izni verilmiş olmalı."))
                err?.let { Text(it, style = MonoStyle, color = BadText) }
                NOutlined("Tekrar dene", Modifier.fillMaxWidth()) { vals = null; load() }
            }
            else -> {
                Hint(tl("Değerler doğrudan Samsung Kamera'dan okunur ve ona yazılır. Değişiklik kamera bir sonraki açılışta uygulanır."))
                err?.let { Text(it, style = MonoStyle, color = BadText) }
                val order = CAM_TITLES.keys.toList()
                vals!!.entries.sortedBy { order.indexOf(it.key).let { i -> if (i < 0) 999 else i } }.forEach { (k, v) ->
                    val iv = v.toIntOrNull() ?: 0
                    val title = CAM_TITLES[k] ?: k.replace('_', ' ').replaceFirstChar { it.uppercase() }
                    if (k in CAM_MULTI || iv > 1 || iv < 0) {
                        SettingRow(title, k, "Tune") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StepBtn("−") { set(k, iv - 1) }
                                Text("$iv", modifier = Modifier.width(36.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                StepBtn("+") { set(k, iv + 1) }
                            }
                        }
                    } else {
                        SwitchRow(title, k, iv == 1, "PhotoCamera") { set(k, if (it) 1 else 0) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                NOutlined("Yenile", Modifier.fillMaxWidth()) { vals = null; load() }
            }
        }
    }
}

@Composable
fun StepBtn(t: String, onClick: () -> Unit) {
    Box(Modifier.size(36.dp).clip(if (T.tabs) boxShape() else CircleShape).background(Cs.surfaceContainerHighest).border(1.dp, Cs.outline, if (T.tabs) boxShape() else CircleShape)
        .clickable(onClick = onClick), contentAlignment = Alignment.Center) { Text(t, color = Cs.onSurface) }
}

// ───────────────────────── SOUND ASSISTANT (SemSoundAssistantManager) ─────────────────────────

@Composable
fun SoundAssistantSection() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var interval by remember { mutableStateOf<Int?>(null) }
    var multi by remember { mutableStateOf<Boolean?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val a = Bridge.run("sem", Bridge.SOUND, "ctx", "getMediaVolumeInterval")
        interval = a["result"]?.toIntOrNull(); err = a["ERR"]
        multi = Bridge.run("sem", Bridge.SOUND, "ctx", "isMultiSoundOn")["result"]?.toBooleanStrictOrNull()
    }
    fun sem(vararg a: String) = scope.launch { Bridge.run("sem", Bridge.SOUND, "ctx", *a)["ERR"]?.let { err = it } }

    Sec("Sound Assistant") {
        if (err != null && interval == null) {
            Hint(tl("Bu cihazda Samsung ses yöneticisi bulunamadı (yalnızca One UI)."))
            Text(err!!, style = MonoStyle, color = BadText)
            return@Sec
        }
        ChoiceRow("Ses adımı aralığı", listOf(1, 2, 3, 5, 10).map { it to "$it" }, interval, "VolumeUp") { n ->
            interval = n; sem("setMediaVolumeInterval", "i:$n")
            scope.launch { Root.exec(put(Ns.SYSTEM, "advanced_volume_step_enabled", if (n == 10) "0" else "1")) }
        }
        Spacer(Modifier.height(6.dp))
        SwitchRow("Multi sound", tl("Bir uygulamanın sesini ayrı bir cihazdan çal"), multi == true, "SpeakerGroup") {
            multi = it; sem("setMultiSoundOn", "b:$it")
            scope.launch { Root.exec(put(Ns.SYSTEM, "multi_audio_focus_enabled", if (it) "1" else "0")) }
        }
        FlagSwitch("Navigasyonda medya sesini kısma", "ignore_ducking", null, "Navigation") {
            sem("setSoundAssistantProperty", "s:ignore_ducking=${if (it) 1 else 0}")
        }
        FlagSwitch("Volume Star paneli", "volumestar", null, "Tune") {
            sem("setSoundAssistantProperty", "s:volumestar_enable=${if (it) 1 else 0}")
        }
        SettingSwitch("Titreşimi zil sesiyle eşle", Ns.SYSTEM, "sync_vibration_with_ringtone", icon = "Vibration")
        SettingSwitch("Titreşimi bildirim sesiyle eşle", Ns.SYSTEM, "sync_vibration_with_notification", icon = "Vibration")
    }
}

/** Uygulama başına gerçek ses seviyesi + Dual app sound. */
@Composable
fun AppVolumeScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var apps by remember { mutableStateOf<List<Pair<AppRow, Int>>?>(null) }
    var q by remember { mutableStateOf("") }
    val vols = remember { mutableStateMapOf<Int, Int>() }
    var err by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = ctx.packageManager
            val launch = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0).map { it.activityInfo.packageName }.toSet()
            pm.getInstalledApplications(0).filter { it.packageName in launch }.map {
                AppRow(it.loadLabel(pm).toString(), it.packageName, (it.flags and ApplicationInfo.FLAG_SYSTEM) != 0, it.enabled) to it.uid
            }.sortedBy { it.first.label.lowercase() }
        }
    }
    val list = remember(apps, q) { apps.orEmpty().filter { q.isBlank() || it.first.label.contains(q, true) } }

    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptList("appvol"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp)) {
        item {
            Hint(tl("Samsung'un kendi uygulama ses motoru kullanılır: her uygulamanın sesi diğerlerinden bağımsızdır. Yalnızca One UI."))
            err?.let { Text(it, style = MonoStyle, color = BadText) }
            AField(q, { q = it }, Modifier.fillMaxWidth().padding(vertical = 8.dp), hint = tl("Uygulama ara…"), singleLine = true, search = true, mono = true)
            if (apps == null) PProgress(null)
        }
        items(list, key = { it.first.pkg }) { (a, uid) ->
            LaunchedEffect(uid) {
                if (uid !in vols) Bridge.run("sem", Bridge.SOUND, "ctx", "getApplicationVolume", "i:$uid").let { r ->
                    r["result"]?.toIntOrNull()?.let { vols[uid] = it }; r["ERR"]?.let { err = it }
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(boxShape(16.dp))
                    .background(Cs.surfaceContainer).padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(a.pkg, 30); Spacer(Modifier.width(10.dp))
                    Text(a.label, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${vols[uid] ?: 100}%", fontSize = 12.sp, color = Cs.onSurfaceVariant)
                }
                PSlider((vols[uid] ?: 100).toFloat(), { vols[uid] = it.roundToInt() }, 0f..100f,
                    onDone = { scope.launch { Bridge.run("sem", Bridge.SOUND, "ctx", "setApplicationVolume", "i:$uid", "i:${vols[uid] ?: 100}")["ERR"]?.let { err = it } } })
            }
        }
    }
}

// ───────────────────────── YAN TUŞ (SemWindowManager) ─────────────────────────

/** Yan tuş uzun bas (4) / çift bas (8) → A'nın seçilen aksiyonu. */
@Composable
fun SideKeySection() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var err by remember { mutableStateOf<String?>(null) }
    Sec("Yan tuş") {
        Hint(tl("Samsung'un tuş özelleştirme API'si ile. Seçilen aksiyon güç/yan tuşa atanır."))
        listOf(8 to "Çift basma", 4 to "Uzun basma").forEach { (press, label) ->
            var cur by remember { mutableStateOf(Rules.str(ctx, "sidekey_$press", "")) }
            ChoiceRow(label, listOf("" to "Varsayılan") + ACTIONS.filter { !it.danger }.map { it.cmd to it.name }, cur, iconOf = { cmdIcon(it) }) { cmd ->
                cur = cmd; Rules.setStr(ctx, "sidekey_$press", cmd)
                scope.launch { Bridge.run("key", if (cmd.isBlank()) "del" else "set", "$press", "26")["ERR"]?.let { err = it } }
            }
        }
        err?.let { Spacer(Modifier.height(6.dp)); Text(it, style = MonoStyle, color = BadText) }
    }
}

/** Sistem yan tuşa basıldığında bu servisi başlatır. */
class AOneKeyService : Service() {
    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        val press = i?.getIntExtra("press", 0) ?: 0
        val cmd = Rules.str(this, "sidekey_$press", "")
        if (cmd.isNotBlank()) thread { Root.execBlocking(cmd) }
        stopSelf(id)
        return START_NOT_STICKY
    }
}
