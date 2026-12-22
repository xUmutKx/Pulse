package com.umutk.pulse.extras.aone

import android.content.SharedPreferences
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

/** OneUIX modülünde açık olan bir ayar ve A'daki karşılığı. */
data class UixItem(val title: String, val key: String?, val values: Map<String, String> = emptyMap())

/** OneUIX yolu → A hook anahtarı. def = OneUIX'te varsayılanı açık olanlar (dosyaya yazılmaz). */
private class Map1(val path: String, val key: String, val def: Boolean = false, val values: List<Triple<String, String, Float>> = emptyList())

private val UIX = listOf(
    Map1("android.disablePinVerifyPer72h", "no_72h_pin"),
    Map1("android.modifyMaxNeverKilledAppNum", "keep_open_max", values = listOf(Triple("android.maxNeverKilledAppNum", "keep_open_num", 0f))),
    Map1("android.setBlockableNotificationChannel", "notif_blockable"),
    Map1("android.supportAppJumpBlock", "app_jump_block"),
    Map1("android.allowAllRotation", "rotation_all"),
    Map1("android.liftFcmNetworkLimit", "fcm_unlimit"),
    Map1("android.disableScreenWakeOnPowerUnplugged", "no_wake_unplug"),
    Map1("android.disableFlagSecure", "flag_secure"),
    Map1("systemUI.statusBar.modifyStatusBarLeftPadding", "sui_sb_pad", values = listOf(Triple("systemUI.statusBar.statusBarLeftPaddingDp", "sb_pad_l", 1f))),
    Map1("systemUI.statusBar.modifyStatusBarRightPadding", "sui_sb_pad", values = listOf(Triple("systemUI.statusBar.statusBarRightPaddingDp", "sb_pad_r", 1f))),
    Map1("systemUI.statusBar.alignStatusBarContentToTop", "sui_sb_top"),
    Map1("systemUI.statusBar.setBatteryIconWidthScale", "sui_batt_scale", values = listOf(Triple("systemUI.statusBar.batteryIconWidthScale", "batt_sx", 100f))),
    Map1("systemUI.statusBar.setBatteryIconHeightScale", "sui_batt_scale", values = listOf(Triple("systemUI.statusBar.batteryIconHeightScale", "batt_sy", 100f))),
    Map1("systemUI.statusBar.hideBatteryPercentageSign", "sui_batt_nosign"),
    Map1("systemUI.statusBar.addBatteryLevelText", "sui_batt_text"),
    Map1("systemUI.statusBar.hideBatteryLevelTextPercentageSign", "sui_batt_text_nosign"),
    Map1("systemUI.statusBar.setStatusBarClockFormat", "sui_clock_fmt", values = listOf(Triple("systemUI.statusBar.statusBarClockFormat", "clock_fmt", 0f))),
    Map1("systemUI.statusBar.setStatusBarClockTextScale", "sui_clock_scale", values = listOf(Triple("systemUI.statusBar.statusBarClockTextScale", "clock_scale", 100f))),
    Map1("systemUI.statusBar.updateStatusBarClockEverySecond", "sui_clock_sec"),
    Map1("systemUI.statusBar.hideSecureFolderStatusBarIcon", "sui_hide_secfolder"),
    Map1("systemUI.statusBar.doubleTapStatusBarToSleep", "sui_dt2s"),
    Map1("systemUI.statusBar.modifyStatusBarMaxNotificationIcons", "sui_notif_max", values = listOf(Triple("systemUI.statusBar.statusBarMaxNotificationIcons", "notif_max", 0f))),
    Map1("systemUI.statusBar.showColoredNotificationIcons", "sui_notif_color"),
    Map1("systemUI.statusBar.setCustomCarrierName", "sui_carrier", values = listOf(Triple("systemUI.statusBar.customCarrierName", "carrier_name", 0f))),
    Map1("systemUI.statusBar.hideLockscreenStatusBar", "sui_hide_lock_sb"),
    Map1("systemUI.statusBar.restoreBluetoothStatusBarIcon", "sui_bt_icon"),
    Map1("systemUI.qs.hideDeviceControlQsTile", "sui_hide_devctl"),
    Map1("systemUI.qs.hideSmartViewQsTile", "sui_hide_smartview"),
    Map1("systemUI.qs.hideAudioEraserBanner", "sui_qs_eraser"),
    Map1("systemUI.qs.turnOn5gQsTile", "sui_qs_5g"),
    Map1("systemUI.qs.hideQsBarDataUsage", "sui_hide_datausage"),
    Map1("systemUI.qs.alwaysExpandQsTileChunk", "sui_qs_chunk"),
    Map1("systemUI.qs.disableHighBrightnessDialog", "sui_no_hbm_dialog"),
    Map1("systemUI.aod.wallpaperOnly", "sui_aod_wall"),
    Map1("systemUI.aod.hideAODStatusBar", "sui_aod_no_sb"),
    Map1("systemUI.aod.hideAODChargingInfo", "sui_aod_charge"),
    Map1("systemUI.aod.aodLockSupportLunar", "sui_aod_lunar"),
    Map1("systemUI.aod.removeAODBrightnessLimit", "sui_aod_bright"),
    Map1("systemUI.notification.hideOngoingActivityMedia", "sui_ongoing_media", values = listOf(Triple("systemUI.notification.hideOngoingActivityMediaPackages", "ongoing_pkgs", 0f))),
    Map1("systemUI.notification.autoExpandNotifications", "sui_expand_notif"),
    Map1("systemUI.other.hideLockscreenEmergencyButton", "sui_no_emergency"),
    Map1("systemUI.other.disableScreenshotCaptureSound", "sui_no_shot_sound"),
    Map1("systemUI.other.allowLowBatteryFlashlight", "sui_flashlight_low"),
    Map1("settings.showForcePeakRefreshRatePreference", "set_peak_refresh", true),
    Map1("settings.supportOutdoorMode", "set_outdoor"),
    Map1("settings.showMoreBatteryInfo", "set_battery_info", true),
    Map1("settings.showWiFiLinkSpeed", "set_wifi_speed"),
    Map1("settings.supportAnyFont", "set_any_font", true),
    Map1("settings.spoofPhoneStatusAsOfficial", "set_official"),
    Map1("camera.supportAllCameraMenu", "dex_cam_menus", true),
    Map1("camera.disableCameraTemperatureCheck", "dex_cam_temp"),
    Map1("other.makeAllUserAppsAvailable", "app_dual_all", true),
    Map1("other.setWeatherProviderCN", "app_weather_cn"),
    Map1("other.hideRecentsCloseAllButton", "lau_closeall"),
    Map1("other.showMorePlaybackSpeeds", "app_br_speed"),
    Map1("other.redirectCustomTab", "app_br_customtab"),
    Map1("other.supportAllGallerySettings", "app_gallery_all", true),
    Map1("other.hideVideoEditorStudio", "app_gallery_nostudio"),
    Map1("other.supportAllNotesFeatures", "app_notes_all", true),
    Map1("other.enableChineseHolidayDisplay", "app_calendar_holiday"),
    Map1("other.supportBlockMessage", "app_msg_spam", true),
    Map1("other.unlockRcs", "app_msg_rcs"),
    Map1("other.setThemeTrialNeverExpired", "app_theme_trial", true),
    Map1("other.spoofBrowserCountryCodeToUS", "app_br_country"),
    Map1("other.noAIWatermark", "dex_retouch_wm", true),
    Map1("other.noAIWatermark", "app_sketch_wm", true),
    Map1("other.hideSamsungHealthDiscover", "dex_shealth_discover"),
    Map1("other.bypassHealthMonitorCountryCheck", "dex_healthmon"),
    Map1("other.useSPenGoogleTranslate", "app_spen_google"),
    Map1("other.hideAppsSearchBar", "lau_search"),
    Map1("other.removeShortcutBadge", "lau_badge"),
    Map1("other.modifyDockBottomPadding", "lau_dock", values = listOf(Triple("other.dockBottomPaddingDp", "lau_dock_dp", 1f))),
    Map1("call.isOpStyleCHN", "call_cn_style"),
    Map1("call.showGeocodedLocationInRecentCall", "dex_call_geo"),
    Map1("other.blockGalaxyStoreAds", "dex_store_ads"),
    Map1("other.hideGalaxyStoreDiscover", "dex_store_tabs"),
    Map1("other.supportBixbyCustomWakeup", "dex_bixby_wake"),
    Map1("other.bypassBixbyWakeWordRestrictions", "dex_bixby_bypass"),
    Map1("other.unlockBixbyOfflineProcessing", "bixby_offline"),
    Map1("other.showMorePlaybackSpeeds", "dex_video_speed"),
    Map1("call.supportVoiceCallRecording", "call_rec", true),
    Map1("other.bypassWatchPairingRegionCheck", "app_watch_region"),
    Map1("other.supplementChinaWearOsGms", "app_watch_gms"),
)

private fun at(root: JSONObject, path: String): Any? {
    var o: Any? = root
    for (p in path.split('.')) o = (o as? JSONObject)?.opt(p) ?: return null
    return o
}

/** OneUIX'in ayar dosyasında açık olan her şey. */
fun parseOneUix(json: String): List<UixItem> {
    val root = JSONObject(json)
    fun title(key: String) = HOOK_GROUPS.flatMap { it.second }.firstOrNull { it.key == key }?.title ?: key
    val out = mutableListOf<UixItem>()
    UIX.forEach { m ->
        if ((at(root, m.path) as? Boolean ?: m.def)) {
            val values = m.values.mapNotNull { (path, key, scale) ->
                at(root, path)?.let { v -> key to if (scale == 0f) "$v" else "${((v as? Number)?.toFloat() ?: return@let null) .times(scale).toInt()}" }
            }.toMap()
            out += UixItem(title(m.key), m.key, values)
        }
    }
    if (at(root, "systemUI.notification.disableNotificationGrouping") == true)
        out += UixItem("Bildirim gruplamayı kapat", null)
    if (at(root, "systemUI.other.customPowerMenu") == true) {
        val a = (at(root, "systemUI.other.powerMenuActions") as? org.json.JSONArray)
        val names = (0 until (a?.length() ?: 0)).map { a!!.getJSONObject(it) }.filter { it.optBoolean("visible", true) }.map { it.getString("name") }
        out += UixItem("Güç menüsünü değiştir", "pm_custom", if (names.isEmpty()) emptyMap() else mapOf("pm_order" to names.joinToString(",")))
    }
    val nfc = at(root, "other.nfcFilterMode") as? Int ?: 0
    if (nfc > 0) out += UixItem(title("app_nfc_filter"), "app_nfc_filter", mapOf("nfc_mode" to "$nfc",
        "nfc_cards" to ((at(root, "other.nfcCards") as? JSONObject)?.keys()?.asSequence()?.joinToString(",") ?: "")))
    return out
}

/** A yalnızca açık olanları ekler; kapalı olanlara dokunmaz. */
fun applyOneUix(prefs: SharedPreferences, items: List<UixItem>) {
    val e = prefs.edit()
    items.forEach { i ->
        if (i.key != null) e.putBoolean(i.key, true)
        i.values.forEach { (k, v) -> e.putString(k, v) }
    }
    e.apply()
}

/** LSPosed uzak dosyası ya da uygulamanın kendi klasörü. */
private const val ONEUIX_PATH = "f=\$(find /data/adb /data/misc /data/data/io.github.soclear.oneuix -type f -name preference.json 2>/dev/null | grep -i oneuix | head -1)"
const val ONEUIX_FIND = "$ONEUIX_PATH; [ -n \"\$f\" ] && cat \"\$f\""

suspend fun readOneUix(): String? = Root.exec(Root.global(ONEUIX_FIND)).out.takeIf { it.trimStart().startsWith("{") }

private val uixLock = Mutex()

/**
 * A'da açılan özelliğin OneUIX'teki karşılığını kapatır (ikisi aynı yere hook atmasın).
 * Dosya yerinde yazılır (sahibi ve SELinux etiketi korunur), ilk hali yedeklenir. Kapatılan sayısını döndürür.
 */
suspend fun turnOffInOneUix(keys: Set<String>): Int = uixLock.withLock {
    // A'nın modülü LSPosed'da kapalıyken OneUIX'i kapatırsak özellik tamamen kaybolur
    if (!HookState.active()) return 0
    val json = readOneUix() ?: return 0
    val root = runCatching { JSONObject(json) }.getOrNull() ?: return 0
    var n = 0
    fun set(path: String, value: Any) {
        var o = root
        val parts = path.split('.')
        parts.dropLast(1).forEach { p -> o = o.optJSONObject(p) ?: JSONObject().also { o.put(p, it) } }
        o.put(parts.last(), value)
        n++
    }
    UIX.filter { it.key in keys && (at(root, it.path) as? Boolean ?: it.def) }.forEach { set(it.path, false) }
    if ("sui_no_grouping" in keys && at(root, "systemUI.notification.disableNotificationGrouping") == true) set("systemUI.notification.disableNotificationGrouping", false)
    if ("pm_custom" in keys && at(root, "systemUI.other.customPowerMenu") == true) set("systemUI.other.customPowerMenu", false)
    if ("app_nfc_filter" in keys && (at(root, "other.nfcFilterMode") as? Int ?: 0) > 0) set("other.nfcFilterMode", 0)
    if (n == 0) return 0
    val b64 = android.util.Base64.encodeToString(root.toString().toByteArray(), android.util.Base64.NO_WRAP)
    val r = Root.exec(Root.global("$ONEUIX_PATH; [ -n \"\$f\" ] || exit 1; mkdir -p /data/media/0/A; " +
        "[ -f /data/media/0/A/oneuix-preference.bak.json ] || cp \"\$f\" /data/media/0/A/oneuix-preference.bak.json; " +
        "echo $b64 | base64 -d > \"\$f\" && am force-stop io.github.soclear.oneuix"))
    if (r.ok) n else 0
}

/** Anahtar açıldığında OneUIX'tekini de kapatan yardımcı. */
@Composable
fun rememberUixOff(): (String) -> Unit {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember {
        { key: String ->
            scope.launch { if (turnOffInOneUix(setOf(key)) > 0) Toast.makeText(ctx, tl("OneUIX'te de kapatıldı"), Toast.LENGTH_SHORT).show() }
            Unit
        }
    }
}
