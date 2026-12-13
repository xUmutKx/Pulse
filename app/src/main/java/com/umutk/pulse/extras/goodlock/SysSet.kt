package com.umutk.pulse.extras.goodlock

import android.content.Context
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.umutk.pulse.PButton
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PRadio
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.extras.blackout.Privilege
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * A SetEdit-like editor inside Pulse (not in the launcher): the phone's own settings (System, Global, Secure) with plain names, a line
 * that says what each known one does, and a search over names, keys, values and descriptions. On top, the tweaks worth having by hand:
 * display size, animation speed, developer options, status bar icons, the battery icon (Samsung's "percentage only" among them).
 *
 * Every change is reversible: the first time Pulse changes a key its old value is kept, and "Undo all" puts every one back
 * (a key that did not exist is deleted again). Writes go through Pulse when the phone allows it (Write settings for System,
 * WRITE_SECURE_SETTINGS for the others), else through root or Shizuku.
 *
 * Works on any Android (Pixel, Samsung, others): these are AOSP keys. A few are read only by some systems (marked "some phones").
 */
object SysSet {
    enum class Kind { Toggle, Choice, Number, Text }

    class Key(
        val hive: String, val key: String, val en: String, val trn: String, val descEn: String, val descTr: String,
        val kind: Kind, val group: String, val choices: List<Pair<String, String>> = emptyList(), val off: String = "0", val on: String = "1",
    ) { val name get() = tr(en, trn); val desc get() = tr(descEn, descTr) }

    private val SCALES = listOf("0" to "Off", "0.25" to "0.25×", "0.5" to "0.5×", "0.75" to "0.75×", "1.0" to "1×", "1.5" to "1.5×", "2.0" to "2×", "5.0" to "5×")
    private val TIMEOUTS = listOf("15000" to "15 s", "30000" to "30 s", "60000" to "1 min", "120000" to "2 min", "300000" to "5 min", "600000" to "10 min", "1800000" to "30 min")

    const val G_DISPLAY = "display"; const val G_ANIM = "anim"; const val G_DEV = "dev"; const val G_BAR = "bar"; const val G_SOUND = "sound"; const val G_LOCK = "lock"; const val G_NET = "net"; const val G_NOTIF = "notif"; const val G_TROUBLE = "trouble"; const val G_A11Y = "a11y"; const val G_BATTERY = "battery"; const val G_WIFI = "wifi"; const val G_MOBILE = "mobile"; const val G_SIM = "sim"; const val G_GESTURE = "gesture"

    val CATALOG: List<Key> = listOf(
        // display
        Key("system", "font_scale", "Font size", "Yazı boyutu", "How big the letters are everywhere (1 is normal).", "Her yerdeki harflerin büyüklüğü (1 normal).", Kind.Choice, G_DISPLAY,
            listOf("0.85" to "0.85×", "1.0" to "1×", "1.1" to "1.1×", "1.15" to "1.15×", "1.3" to "1.3×", "1.5" to "1.5×")),
        Key("system", "screen_off_timeout", "Screen timeout", "Ekran zaman aşımı", "How long the screen stays on without a touch.", "Dokunulmazsa ekranın ne kadar açık kalacağı.", Kind.Choice, G_DISPLAY, TIMEOUTS),
        Key("system", "peak_refresh_rate", "Highest refresh rate", "En yüksek yenileme hızı", "The most frames a second the screen may use (some phones).", "Ekranın kullanabileceği en yüksek kare hızı (bazı telefonlar).", Kind.Choice, G_DISPLAY,
            listOf("60.0" to "60 Hz", "90.0" to "90 Hz", "120.0" to "120 Hz", "144.0" to "144 Hz")),
        Key("system", "min_refresh_rate", "Lowest refresh rate", "En düşük yenileme hızı", "Keeps the screen at least this smooth (some phones).", "Ekranı en az bu akıcılıkta tutar (bazı telefonlar).", Kind.Choice, G_DISPLAY,
            listOf("0.0" to tr("System", "Sistem"), "60.0" to "60 Hz", "90.0" to "90 Hz", "120.0" to "120 Hz")),
        Key("system", "accelerometer_rotation", "Auto-rotate", "Otomatik döndür", "The screen turns with the phone.", "Ekran telefonla birlikte döner.", Kind.Toggle, G_DISPLAY),
        Key("secure", "ui_night_mode", "Dark theme", "Koyu tema", "The system's dark theme (2 on, 1 off).", "Sistemin koyu teması (2 açık, 1 kapalı).", Kind.Toggle, G_DISPLAY, off = "1", on = "2"),
        // animation
        Key("global", "window_animation_scale", "Window animations", "Pencere animasyonları", "Speed of windows opening and closing.", "Pencerelerin açılma ve kapanma hızı.", Kind.Choice, G_ANIM, SCALES),
        Key("global", "transition_animation_scale", "Transition animations", "Geçiş animasyonları", "Speed of moving between screens.", "Ekranlar arası geçişin hızı.", Kind.Choice, G_ANIM, SCALES),
        Key("global", "animator_duration_scale", "Animator length", "Animasyon süresi", "Length of the animations inside apps.", "Uygulama içi animasyonların süresi.", Kind.Choice, G_ANIM, SCALES),
        // developer options
        Key("global", "development_settings_enabled", "Developer options", "Geliştirici seçenekleri", "Shows the Developer options page in Settings.", "Ayarlar'da Geliştirici seçenekleri sayfasını gösterir.", Kind.Toggle, G_DEV),
        Key("global", "adb_enabled", "USB debugging", "USB hata ayıklama", "A computer can run commands over USB.", "Bilgisayar USB üzerinden komut çalıştırabilir.", Kind.Toggle, G_DEV),
        Key("global", "stay_on_while_plugged_in", "Stay awake while charging", "Şarjdayken uyanık kal", "The screen does not turn off while charging.", "Şarj olurken ekran kapanmaz.", Kind.Toggle, G_DEV, off = "0", on = "7"),
        Key("system", "show_touches", "Show touches", "Dokunmaları göster", "A dot under every touch.", "Her dokunmanın altında bir nokta.", Kind.Toggle, G_TROUBLE),
        Key("system", "pointer_location", "Pointer location", "İşaretçi konumu", "Touch coordinates and paths on top of the screen.", "Dokunma koordinatları ve izleri ekranın üstünde.", Kind.Toggle, G_TROUBLE),
        Key("secure", "anr_show_background", "Background ANRs", "Arka plan ANR'leri", "A dialog when an app in the background stops answering.", "Arka plandaki uygulama yanıt vermeyince pencere gösterir.", Kind.Toggle, G_TROUBLE),
        Key("secure", "show_first_crash_dialog_dev_option", "Always show crash dialog", "Çökme penceresini hep göster", "Every crash shows its dialog, not only the first.", "Her çökmede pencere çıkar, yalnız ilkinde değil.", Kind.Toggle, G_TROUBLE),
        Key("global", "debug_view_attributes", "View attribute inspection", "Görünüm özelliği denetimi", "Layout tools can read every view's attributes.", "Düzen araçları her görünümün özelliklerini okuyabilir.", Kind.Toggle, G_TROUBLE),
        Key("global", "always_finish_activities", "Don't keep activities", "Etkinlikleri tutma", "Every screen is closed as soon as you leave it.", "Her ekran çıkıldığı anda kapanır.", Kind.Toggle, G_DEV),
        Key("global", "force_resizable_activities", "Resizable apps", "Yeniden boyutlanan uygulamalar", "Every app may go into split screen and windows.", "Her uygulama bölünmüş ekrana ve pencereye girebilir.", Kind.Toggle, G_DEV),
        Key("global", "enable_freeform_support", "Free windows", "Serbest pencereler", "Apps can open as floating windows (after a restart).", "Uygulamalar yüzen pencere olarak açılabilir (yeniden başlatınca).", Kind.Toggle, G_DEV),
        Key("global", "mobile_data_always_on", "Mobile data always on", "Mobil veri hep açık", "Mobile data stays on beside Wi-Fi (faster switch, more battery).", "Mobil veri Wi-Fi yanında açık kalır (hızlı geçiş, daha çok pil).", Kind.Toggle, G_MOBILE),
        Key("global", "wifi_scan_throttle_enabled", "Wi-Fi scan limit", "Wi-Fi tarama sınırı", "Apps may scan for Wi-Fi only a few times.", "Uygulamalar Wi-Fi'yi az sayıda tarayabilir.", Kind.Toggle, G_WIFI),
        // status bar
        Key("secure", "clock_seconds", "Seconds in the clock", "Saatte saniye", "The status bar clock shows seconds (some phones).", "Durum çubuğu saati saniyeyi gösterir (bazı telefonlar).", Kind.Toggle, G_BAR),
        Key("system", "status_bar_show_battery_percent", "Battery percentage", "Pil yüzdesi", "The battery level as a number beside its icon.", "Pil seviyesi simgesinin yanında sayı olarak.", Kind.Toggle, G_BAR),
        Key("system", "display_battery_percentage", "Battery percentage (Samsung)", "Pil yüzdesi (Samsung)", "Samsung's own switch for the number.", "Samsung'un sayı için kendi anahtarı.", Kind.Toggle, G_BAR),
        // sound
        Key("system", "haptic_feedback_enabled", "Touch vibration", "Dokunma titreşimi", "A short buzz on key presses and holds.", "Tuşlarda ve basılı tutmada kısa titreşim.", Kind.Toggle, G_SOUND),
        Key("system", "sound_effects_enabled", "Touch sounds", "Dokunma sesleri", "A click on taps.", "Dokunmalarda tık sesi.", Kind.Toggle, G_SOUND),
        Key("system", "dtmf_tone", "Dial pad tones", "Tuş takımı sesleri", "Tones while dialling.", "Numara çevirirken sesler.", Kind.Toggle, G_SOUND),
        Key("secure", "charging_sounds_enabled", "Charging sound", "Şarj sesi", "A sound when the charger is plugged in.", "Şarj takılınca ses.", Kind.Toggle, G_SOUND),
        Key("global", "charging_vibration_enabled", "Charging vibration", "Şarj titreşimi", "A buzz when the charger is plugged in.", "Şarj takılınca titreşim.", Kind.Toggle, G_SOUND),
        // lock screen and waking (the Tweaker set)
        Key("secure", "doze_always_on", "Always-on display", "Her zaman açık ekran", "The clock and icons stay on a dark screen.", "Kapalı ekranda saat ve simgeler kalır.", Kind.Toggle, G_LOCK),
        Key("secure", "doze_pulse_on_double_tap", "Double tap to wake", "Uyandırmak için iki dokun", "Two taps on the off screen wake it.", "Kapalı ekrana iki dokunuş uyandırır.", Kind.Toggle, G_LOCK),
        Key("secure", "wake_gesture_enabled", "Lift to wake", "Kaldırınca uyan", "Picking the phone up wakes the screen.", "Telefonu kaldırınca ekran uyanır.", Kind.Toggle, G_LOCK),
        Key("secure", "doze_pulse_on_pick_up", "Lift to check", "Kaldırınca bak", "Picking it up shows the clock on the dark screen.", "Kaldırınca karanlık ekranda saat görünür.", Kind.Toggle, G_LOCK),
        Key("secure", "camera_double_tap_power_gesture_disabled", "Power twice: camera off", "Güç iki kez: kamera kapalı", "Two presses of power no longer open the camera.", "Güce iki kez basınca kamera açılmaz.", Kind.Toggle, G_LOCK),
        Key("secure", "lock_screen_show_notifications", "Notifications on lock screen", "Kilit ekranında bildirimler", "Notifications appear on the lock screen.", "Bildirimler kilit ekranında görünür.", Kind.Toggle, G_LOCK),
        Key("secure", "lock_screen_allow_private_notifications", "Private content on lock screen", "Kilit ekranında özel içerik", "Message text is shown on the lock screen.", "Mesaj metni kilit ekranında görünür.", Kind.Toggle, G_LOCK),
        Key("secure", "lockdown_in_power_menu", "Lockdown in power menu", "Güç menüsünde kilitleme", "A power menu button that locks out fingerprint and face.", "Parmak izi ve yüzü kapatan güç menüsü düğmesi.", Kind.Toggle, G_LOCK),
        Key("secure", "lockscreen.power_button_instantly_locks", "Power button locks at once", "Güç düğmesi hemen kilitler", "The phone locks as soon as power is pressed.", "Güce basınca telefon hemen kilitlenir.", Kind.Toggle, G_LOCK),
        Key("system", "screen_brightness_mode", "Adaptive brightness", "Uyarlanır parlaklık", "Brightness follows the light around.", "Parlaklık ortam ışığını izler.", Kind.Toggle, G_DISPLAY),
        Key("secure", "night_display_activated", "Night light", "Gece ışığı", "Warmer colours for the evening.", "Akşam için daha sıcak renkler.", Kind.Toggle, G_DISPLAY),
        Key("secure", "font_weight_adjustment", "Bold text", "Kalın yazı", "Every text a step heavier (Android 12+).", "Tüm yazılar bir kademe kalın (Android 12+).", Kind.Toggle, G_A11Y, off = "0", on = "300"),
        Key("secure", "high_text_contrast_enabled", "High contrast text", "Yüksek karşıtlıklı yazı", "Text gets a dark or light outline.", "Yazılar koyu ya da açık kenarlık alır.", Kind.Toggle, G_A11Y),
        Key("secure", "accessibility_display_inversion_enabled", "Colour inversion", "Renkleri ters çevir", "Every colour on the screen is inverted.", "Ekrandaki tüm renkler ters çevrilir.", Kind.Toggle, G_A11Y),
        Key("secure", "reduce_bright_colors_activated", "Extra dim", "Ekstra karartma", "The screen goes dimmer than the lowest brightness (Android 12+).", "Ekran en düşük parlaklıktan da kararır (Android 12+).", Kind.Toggle, G_A11Y),
        Key("global", "low_power", "Battery saver", "Pil tasarrufu", "The system's battery saver.", "Sistemin pil tasarrufu.", Kind.Toggle, G_BATTERY),
        // notifications
        Key("global", "heads_up_notifications_enabled", "Pop-up notifications", "Açılır bildirimler", "New notifications float over the screen.", "Yeni bildirimler ekranın üstünde belirir.", Kind.Toggle, G_NOTIF),
        Key("global", "notification_bubbles", "Bubbles", "Baloncuklar", "Chats can float as bubbles.", "Sohbetler baloncuk olarak yüzebilir.", Kind.Toggle, G_NOTIF),
        Key("secure", "show_notification_snooze", "Snooze button", "Erteleme düğmesi", "Notifications can be snoozed.", "Bildirimler ertelenebilir.", Kind.Toggle, G_NOTIF),
        Key("secure", "notification_history_enabled", "Notification history", "Bildirim geçmişi", "Dismissed notifications are kept for 24 hours.", "Kapatılan bildirimler 24 saat tutulur.", Kind.Toggle, G_NOTIF),
        Key("global", "sms_outgoing_check_max_count", "SMS limit", "SMS sınırı", "How many texts an app may send in 30 minutes before Android asks.", "Bir uygulamanın Android sormadan 30 dakikada gönderebileceği SMS sayısı.", Kind.Choice, G_NOTIF,
            listOf("30" to "30", "100" to "100", "1000" to "1000", "99999" to "∞")),
        // network
        Key("global", "private_dns_mode", "Private DNS", "Özel DNS", "Encrypted DNS: off, automatic, or the host below.", "Şifreli DNS: kapalı, otomatik ya da aşağıdaki sunucu.", Kind.Choice, G_NET,
            listOf("off" to tr("Off", "Kapalı"), "opportunistic" to tr("Automatic", "Otomatik"), "hostname" to tr("Host", "Sunucu"))),
        Key("global", "private_dns_specifier", "Private DNS host", "Özel DNS sunucusu", "For example dns.adguard.com or one.one.one.one.", "Örneğin dns.adguard.com ya da one.one.one.one.", Kind.Text, G_NET),
        Key("global", "captive_portal_mode", "Captive portal check", "Giriş sayfası denetimi", "Android tests each Wi-Fi for a sign-in page (0 off).", "Android her Wi-Fi'de giriş sayfası arar (0 kapalı).", Kind.Toggle, G_WIFI),
        Key("global", "data_roaming", "Data roaming", "Veri dolaşımı", "Mobile data abroad.", "Yurt dışında mobil veri.", Kind.Toggle, G_MOBILE),
        Key("global", "adb_wifi_enabled", "Wireless debugging", "Kablosuz hata ayıklama", "ADB over Wi-Fi (Android 11+).", "Wi-Fi üzerinden ADB (Android 11+).", Kind.Toggle, G_NET),
        Key("global", "ble_scan_always_enabled", "Bluetooth scanning", "Bluetooth taraması", "Apps may find nearby devices with Bluetooth off.", "Bluetooth kapalıyken de yakın cihazlar bulunur.", Kind.Toggle, G_NET),
        Key("global", "wifi_scan_always_enabled", "Wi-Fi scanning", "Wi-Fi taraması", "Location may use Wi-Fi with Wi-Fi off.", "Wi-Fi kapalıyken de konum Wi-Fi kullanır.", Kind.Toggle, G_WIFI),
        // added from AOSP and One UI
        Key("global", "wifi_networks_available_notification_on", "Open network alert", "Açık ağ bildirimi", "Tells you when a public Wi-Fi is near.", "Yakında herkese açık Wi-Fi varsa bildirir.", Kind.Toggle, G_WIFI),
        Key("global", "network_recommendations_enabled", "Network suggestions", "Ağ önerileri", "Android may connect to good public networks by itself.", "Android iyi açık ağlara kendisi bağlanabilir.", Kind.Toggle, G_WIFI),
        Key("global", "wifi_sleep_policy", "Wi-Fi while asleep", "Uykuda Wi-Fi", "Keep Wi-Fi on when the screen is off.", "Ekran kapalıyken Wi-Fi açık kalsın.", Kind.Choice, G_WIFI,
            listOf("2" to tr("Always", "Her zaman"), "1" to tr("Only while charging", "Yalnız şarjda"), "0" to tr("Never", "Hiçbir zaman"))),
        Key("global", "tether_dun_required", "Tethering APN check", "Paylaşım APN denetimi", "0 lets tethering use the normal data APN (some carriers block tethering this way).", "0, paylaşımın normal APN'i kullanmasını sağlar (bazı operatörler böyle engeller).", Kind.Toggle, G_MOBILE),
        Key("global", "preferred_network_mode", "Preferred network", "Tercih edilen ağ", "Which mobile network type the phone looks for first.", "Telefonun önce aradığı mobil ağ türü.", Kind.Choice, G_MOBILE,
            listOf("33" to "5G/4G/3G/2G", "9" to "4G/3G/2G", "11" to tr("4G only", "Yalnız 4G"), "0" to "3G/2G", "1" to tr("2G only", "Yalnız 2G"))),
        // SIMs (shown as a pick of the phone's SIMs when Pulse can read them, else the subscription number)
        Key("global", "multi_sim_data_call", "Mobile data SIM", "Mobil veri SIM'i", "Which SIM carries mobile data.", "Mobil veriyi hangi SIM'in taşıdığı.", Kind.Text, G_SIM),
        Key("global", "multi_sim_voice_call", "Calls SIM", "Arama SIM'i", "Which SIM makes calls (-1 asks every time).", "Aramaların hangi SIM'den yapılacağı (-1 her seferinde sorar).", Kind.Text, G_SIM),
        Key("global", "multi_sim_sms", "SMS SIM", "SMS SIM'i", "Which SIM sends texts (-1 asks every time).", "SMS'lerin hangi SIM'den gideceği (-1 her seferinde sorar).", Kind.Text, G_SIM),
        Key("global", "multi_sim_sms_prompt", "Ask SIM for each text", "Her SMS'te SIM sor", "A SIM picker before every text (some phones).", "Her SMS'ten önce SIM seçimi (bazı telefonlar).", Kind.Toggle, G_SIM),
        Key("global", "multi_sim_voice_prompt", "Ask SIM for each call", "Her aramada SIM sor", "A SIM picker before every call (some phones).", "Her aramadan önce SIM seçimi (bazı telefonlar).", Kind.Toggle, G_SIM),
        Key("global", "zen_mode", "Do not disturb", "Rahatsız etmeyin", "Off, priority only, alarms only or total silence.", "Kapalı, yalnız öncelikli, yalnız alarm ya da tam sessiz.", Kind.Choice, G_NOTIF,
            listOf("0" to tr("Off", "Kapalı"), "1" to tr("Priority only", "Yalnız öncelikli"), "3" to tr("Alarms only", "Yalnız alarm"), "2" to tr("Total silence", "Tam sessiz"))),
        Key("secure", "notification_badging", "App icon badges", "Uygulama simgesi rozetleri", "A dot or number on icons with notifications.", "Bildirimli simgelerde nokta ya da sayı.", Kind.Toggle, G_NOTIF),
        Key("system", "vibrate_when_ringing", "Vibrate while ringing", "Çalarken titret", "Calls ring and vibrate together.", "Aramalar hem çalar hem titrer.", Kind.Toggle, G_SOUND),
        Key("system", "lockscreen_sounds_enabled", "Lock sounds", "Kilit sesleri", "A sound when the screen locks and unlocks.", "Ekran kilitlenip açılınca ses.", Kind.Toggle, G_SOUND),
        Key("global", "adaptive_battery_management_enabled", "Adaptive battery", "Uyarlanabilir pil", "Limits apps you rarely use.", "Az kullandığınız uygulamaları kısıtlar.", Kind.Toggle, G_BATTERY),
        Key("global", "app_standby_enabled", "App standby", "Uygulama bekletme", "Idle apps are put to sleep.", "Boşta kalan uygulamalar uyutulur.", Kind.Toggle, G_BATTERY),
        Key("global", "low_power_trigger_level", "Battery saver at", "Pil tasarrufu şu seviyede", "Turns the saver on by itself at this level (0 never).", "Tasarrufu bu seviyede kendisi açar (0 hiç).", Kind.Choice, G_BATTERY,
            listOf("0" to tr("Never", "Hiç"), "5" to "5%", "10" to "10%", "15" to "15%", "20" to "20%", "30" to "30%")),
        Key("global", "low_power_sticky", "Saver stays on after charging", "Şarjdan sonra tasarruf açık kalsın", "Battery saver does not turn off when you plug in.", "Şarja takınca pil tasarrufu kapanmaz.", Kind.Toggle, G_BATTERY),
        Key("secure", "accessibility_display_daltonizer_enabled", "Colour correction", "Renk düzeltme", "Adjusts colours for colour blindness.", "Renkleri renk körlüğüne göre ayarlar.", Kind.Toggle, G_A11Y),
        Key("secure", "accessibility_captioning_enabled", "Captions", "Altyazılar", "Apps show captions when they can.", "Uygulamalar yapabildiğinde altyazı gösterir.", Kind.Toggle, G_A11Y),
        Key("secure", "accessibility_large_pointer_icon", "Large mouse pointer", "Büyük fare imleci", "A bigger pointer with a mouse.", "Fareyle daha büyük imleç.", Kind.Toggle, G_A11Y),
        Key("secure", "long_press_timeout", "Touch and hold delay", "Basılı tutma gecikmesi", "How long a press must last to count as a hold.", "Basmanın basılı tutma sayılması için süre.", Kind.Choice, G_A11Y,
            listOf("400" to tr("Short", "Kısa"), "1000" to tr("Medium", "Orta"), "1500" to tr("Long", "Uzun"))),
        Key("global", "verifier_verify_adb_installs", "Check apps from USB", "USB'den gelen uygulamaları denetle", "Play Protect scans apps installed over ADB.", "Play Protect ADB ile kurulan uygulamaları tarar.", Kind.Toggle, G_DEV),
        Key("global", "package_verifier_user_consent", "Play Protect scanning", "Play Protect taraması", "Apps are sent to Google to be checked (-1 off).", "Uygulamalar denetim için Google'a gönderilir (-1 kapalı).", Kind.Toggle, G_DEV, off = "-1", on = "1"),
        Key("global", "wait_for_debugger", "Wait for debugger", "Hata ayıklayıcıyı bekle", "The chosen debug app waits for a debugger to attach.", "Seçilen uygulama hata ayıklayıcıyı bekler.", Kind.Toggle, G_DEV),
        Key("global", "hidden_api_policy", "Hidden API access", "Gizli API erişimi", "1 lets apps use Android's hidden APIs (used by some mods).", "1, uygulamaların gizli API'leri kullanmasına izin verir (bazı modlar kullanır).", Kind.Choice, G_DEV,
            listOf("0" to tr("Default", "Varsayılan"), "1" to tr("Allow", "İzin ver"), "3" to tr("Block", "Engelle"))),
        // more from AOSP (Settings, SystemUI and the framework read these on most phones)
        Key("system", "display_color_mode", "Colour mode", "Renk modu", "Natural, boosted, saturated or adaptive colours (some phones).", "Doğal, canlı, doygun ya da uyarlanır renkler (bazı telefonlar).", Kind.Choice, G_DISPLAY,
            listOf("0" to tr("Natural", "Doğal"), "1" to tr("Boosted", "Canlı"), "2" to tr("Saturated", "Doygun"), "3" to tr("Adaptive", "Uyarlanır"))),
        Key("secure", "night_display_auto_mode", "Night light schedule", "Gece ışığı zamanı", "Off, at set times, or sunset to sunrise.", "Kapalı, belirli saatlerde ya da gün batımından doğuşa.", Kind.Choice, G_DISPLAY,
            listOf("0" to tr("None", "Yok"), "1" to tr("Custom times", "Özel saatler"), "2" to tr("Sunset to sunrise", "Gün batımından doğuşa"))),
        Key("secure", "adaptive_sleep", "Screen attention", "Ekran dikkati", "The screen stays on while you look at it (some phones).", "Ekrana bakarken ekran kapanmaz (bazı telefonlar).", Kind.Toggle, G_DISPLAY),
        Key("secure", "display_white_balance_enabled", "White balance", "Beyaz dengesi", "Adjusts the white to the light around (some phones).", "Beyazı ortam ışığına göre ayarlar (bazı telefonlar).", Kind.Toggle, G_DISPLAY),
        Key("secure", "screensaver_enabled", "Screen saver", "Ekran koruyucu", "A clock or photos while charging or docked.", "Şarjda ya da yuvadayken saat veya fotoğraflar.", Kind.Toggle, G_DISPLAY),
        Key("secure", "screensaver_activate_on_sleep", "Screen saver while charging", "Şarjdayken ekran koruyucu", "Starts the screen saver when the screen would turn off on the charger.", "Şarjdayken ekran kapanacağı zaman ekran koruyucu başlar.", Kind.Toggle, G_DISPLAY),
        Key("secure", "status_bar_show_vibrate_icon", "Vibrate icon", "Titreşim simgesi", "The vibrate mode icon in the status bar.", "Durum çubuğunda titreşim modu simgesi.", Kind.Toggle, G_BAR),
        Key("secure", "lock_screen_show_silent_notifications", "Silent notifications on lock screen", "Kilit ekranında sessiz bildirimler", "Silent notifications show on the lock screen too.", "Sessiz bildirimler de kilit ekranında görünür.", Kind.Toggle, G_LOCK),
        Key("secure", "lockscreen_use_double_line_clock", "Big lock screen clock", "Büyük kilit saati", "The two-line clock when there are no notifications (Android 12+).", "Bildirim yokken iki satırlık saat (Android 12+).", Kind.Toggle, G_LOCK),
        Key("secure", "lockscreen_show_wallet", "Wallet on lock screen", "Kilit ekranında cüzdan", "The wallet button on the lock screen (Android 13+).", "Kilit ekranında cüzdan düğmesi (Android 13+).", Kind.Toggle, G_LOCK),
        Key("secure", "lock_screen_show_qr_code_scanner", "QR scanner on lock screen", "Kilit ekranında QR tarayıcı", "The QR scanner button on the lock screen (Android 13+).", "Kilit ekranında QR tarayıcı düğmesi (Android 13+).", Kind.Toggle, G_LOCK),
        Key("secure", "lockscreen_show_controls", "Device controls on lock screen", "Kilit ekranında cihaz kontrolleri", "Smart home controls without unlocking (Android 12+).", "Kilidi açmadan akıllı ev kontrolleri (Android 12+).", Kind.Toggle, G_LOCK),
        Key("secure", "doze_tap_gesture", "Tap to check", "Bakmak için dokun", "One tap on the dark screen shows the clock (some phones).", "Karanlık ekrana bir dokunuş saati gösterir (bazı telefonlar).", Kind.Toggle, G_LOCK),
        Key("secure", "zen_duration", "Do not disturb length", "Rahatsız etmeyin süresi", "How long a quick Do not disturb lasts (-1 asks).", "Hızlı Rahatsız etmeyin ne kadar sürer (-1 sorar).", Kind.Choice, G_NOTIF,
            listOf("0" to tr("Until turned off", "Kapatılana kadar"), "-1" to tr("Ask every time", "Her seferinde sor"), "60" to "1 h", "120" to "2 h", "240" to "4 h")),
        Key("secure", "qs_media_resumption", "Media in quick settings", "Hızlı ayarlarda medya", "The last player stays in quick settings after it stops.", "Son çalar durduktan sonra da hızlı ayarlarda kalır.", Kind.Toggle, G_NOTIF),
        Key("global", "show_notification_channel_warnings", "Channel warnings", "Kanal uyarıları", "A warning when an app posts without a channel.", "Bir uygulama kanalsız bildirim gönderince uyarı.", Kind.Toggle, G_DEV),
        Key("system", "master_mono", "Mono audio", "Mono ses", "Both ears get the same sound.", "İki kulağa da aynı ses gelir.", Kind.Toggle, G_SOUND),
        Key("secure", "volume_hush_gesture", "Power and volume up", "Güç ve sesi aç", "What pressing both does: nothing, vibrate or mute.", "İkisine birden basınca: hiçbir şey, titreşim ya da sessiz.", Kind.Choice, G_SOUND,
            listOf("0" to tr("Nothing", "Hiçbir şey"), "1" to tr("Vibrate", "Titreşim"), "2" to tr("Mute", "Sessiz"))),
        Key("system", "haptic_feedback_intensity", "Touch vibration strength", "Dokunma titreşimi gücü", "How strong touch vibration is (some phones).", "Dokunma titreşiminin gücü (bazı telefonlar).", Kind.Choice, G_SOUND,
            listOf("0" to tr("Off", "Kapalı"), "1" to tr("Low", "Düşük"), "2" to tr("Medium", "Orta"), "3" to tr("High", "Yüksek"))),
        Key("system", "ring_vibration_intensity", "Ring vibration strength", "Zil titreşimi gücü", "How strong the vibration of calls is (some phones).", "Arama titreşiminin gücü (bazı telefonlar).", Kind.Choice, G_SOUND,
            listOf("0" to tr("Off", "Kapalı"), "1" to tr("Low", "Düşük"), "2" to tr("Medium", "Orta"), "3" to tr("High", "Yüksek"))),
        Key("system", "notification_vibration_intensity", "Notification vibration strength", "Bildirim titreşimi gücü", "How strong notification vibration is (some phones).", "Bildirim titreşiminin gücü (bazı telefonlar).", Kind.Choice, G_SOUND,
            listOf("0" to tr("Off", "Kapalı"), "1" to tr("Low", "Düşük"), "2" to tr("Medium", "Orta"), "3" to tr("High", "Yüksek"))),
        // gestures and buttons
        Key("secure", "camera_gesture_disabled", "Lift camera gesture off", "Kamera hareketi kapalı", "Turning the wrist no longer opens the camera (some phones).", "Bileği çevirmek kamerayı açmaz (bazı telefonlar).", Kind.Toggle, G_GESTURE),
        Key("secure", "system_navigation_keys_enabled", "Swipe fingerprint for notifications", "Bildirimler için parmak izi kaydır", "A swipe on the fingerprint sensor opens notifications (some phones).", "Parmak izi okuyucuda kaydırma bildirimleri açar (bazı telefonlar).", Kind.Toggle, G_GESTURE),
        Key("secure", "one_handed_mode_enabled", "One-handed mode", "Tek el modu", "Swipe down on the bottom edge to bring the screen down (Android 12+).", "Alt kenarda aşağı kaydırınca ekran iner (Android 12+).", Kind.Toggle, G_GESTURE),
        Key("secure", "swipe_bottom_to_notification_enabled", "Swipe down for notifications", "Bildirimler için aşağı kaydır", "The bottom-edge swipe opens notifications instead (Android 12+).", "Alt kenar kaydırması yerine bildirimleri açar (Android 12+).", Kind.Toggle, G_GESTURE),
        Key("secure", "assist_long_press_home_enabled", "Hold home for assistant", "Asistan için ana tuşu basılı tut", "Holding home or the gesture bar starts the assistant.", "Ana tuşu ya da hareket çubuğunu basılı tutmak asistanı açar.", Kind.Toggle, G_GESTURE),
        Key("secure", "search_press_hold_nav_handle_enabled", "Hold the bar for Circle to Search", "Daire çiz ve ara için çubuğu tut", "Holding the gesture bar starts the search (Android 14+).", "Hareket çubuğunu tutmak aramayı açar (Android 14+).", Kind.Toggle, G_GESTURE),
        Key("global", "power_button_long_press", "Hold power", "Gücü basılı tut", "What holding the power key does (Android 12+).", "Güç tuşunu basılı tutmanın yaptığı (Android 12+).", Kind.Choice, G_GESTURE,
            listOf("1" to tr("Power menu", "Güç menüsü"), "5" to tr("Assistant", "Asistan"), "0" to tr("Nothing", "Hiçbir şey"))),
        Key("secure", "emergency_gesture_enabled", "Emergency SOS", "Acil SOS", "Pressing power five times calls for help (Android 12+).", "Güce beş kez basmak yardım çağırır (Android 12+).", Kind.Toggle, G_GESTURE),
        Key("secure", "silence_gesture", "Reach to silence", "Uzanınca sustur", "Reaching for the phone quiets a call or alarm (Pixel).", "Telefona uzanınca arama ya da alarm susar (Pixel).", Kind.Toggle, G_GESTURE),
        // battery
        Key("secure", "adaptive_charging_enabled", "Adaptive charging", "Uyarlanır şarj", "Charges slowly to 100% just before you get up (Pixel).", "Kalkmadan hemen önce %100'e yavaş şarj eder (Pixel).", Kind.Toggle, G_BATTERY),
        Key("global", "app_auto_restriction_enabled", "Auto restrict apps", "Uygulamaları kendiliğinden kısıtla", "Apps that drain the battery are limited by themselves.", "Pili hızlı tüketen uygulamalar kendiliğinden kısıtlanır.", Kind.Toggle, G_BATTERY),
        Key("global", "settings_enable_monitor_phantom_procs", "Phantom process killer", "Hayalet işlem öldürücü", "Android 12+ kills child processes of apps (Termux and the like); off keeps them.", "Android 12+ uygulamaların alt işlemlerini öldürür (Termux gibi); kapalı tutar.", Kind.Toggle, G_DEV, off = "false", on = "true"),
        Key("global", "cached_apps_freezer", "Freeze cached apps", "Önbellekteki uygulamaları dondur", "Apps in the background are frozen until used (after a restart).", "Arka plandaki uygulamalar kullanılana kadar dondurulur (yeniden başlatınca).", Kind.Choice, G_DEV,
            listOf("device_default" to tr("Default", "Varsayılan"), "enabled" to tr("On", "Açık"), "disabled" to tr("Off", "Kapalı"))),
        // developer
        Key("global", "disable_window_blurs", "Window blurs off", "Pencere bulanıklığı kapalı", "No blurred backgrounds behind windows (Android 12+).", "Pencerelerin arkasında bulanık arka plan olmaz (Android 12+).", Kind.Toggle, G_DEV),
        Key("global", "force_allow_on_external", "Apps on external storage", "Harici depolamada uygulamalar", "Any app may be moved to an SD card.", "Her uygulama SD karta taşınabilir.", Kind.Toggle, G_DEV),
        Key("global", "enable_non_resizable_multi_window", "Split screen for every app", "Her uygulamaya bölünmüş ekran", "Apps that refuse split screen are put in it anyway (Android 12+).", "Bölünmüş ekranı reddedenler de girer (Android 12+).", Kind.Toggle, G_DEV),
        Key("global", "force_desktop_mode_on_external_displays", "Desktop mode on screens", "Ekranlarda masaüstü modu", "A desktop on a connected screen (after a restart).", "Bağlı ekranda masaüstü (yeniden başlatınca).", Kind.Toggle, G_DEV),
        Key("global", "debug.force_rtl", "Right-to-left layout", "Sağdan sola düzen", "Every screen is laid out right to left.", "Her ekran sağdan sola dizilir.", Kind.Toggle, G_TROUBLE),
        Key("global", "tether_offload_disabled", "Tethering offload off", "Paylaşım hızlandırma kapalı", "Hotspot traffic goes through the processor, not the modem's shortcut.", "Erişim noktası trafiği modemin kısa yolu yerine işlemciden geçer.", Kind.Toggle, G_DEV),
        // Wi-Fi and connections
        Key("global", "wifi_wakeup_enabled", "Turn Wi-Fi on by itself", "Wi-Fi'yi kendiliğinden aç", "Wi-Fi comes back near saved networks, like home.", "Ev gibi kayıtlı ağların yakınında Wi-Fi açılır.", Kind.Toggle, G_WIFI),
        Key("global", "wifi_connected_mac_randomization_enabled", "Random MAC address", "Rastgele MAC adresi", "Each network sees a made-up address.", "Her ağ uydurma bir adres görür.", Kind.Toggle, G_WIFI),
        Key("global", "captive_portal_use_https", "Sign-in check over HTTPS", "Giriş denetimi HTTPS ile", "The sign-in page check uses a secure address.", "Giriş sayfası denetimi güvenli adres kullanır.", Kind.Toggle, G_WIFI),
        Key("global", "captive_portal_http_url", "Sign-in check address", "Giriş denetimi adresi", "The page Android loads to find sign-in pages (empty: Google's).", "Android'in giriş sayfasını bulmak için açtığı sayfa (boş: Google'ınki).", Kind.Text, G_WIFI),
        Key("global", "network_avoid_bad_wifi", "Avoid poor Wi-Fi", "Zayıf Wi-Fi'den kaçın", "Uses mobile data when Wi-Fi has no internet (1 on).", "Wi-Fi'de internet yoksa mobil veriyi kullanır (1 açık).", Kind.Toggle, G_WIFI),
        Key("global", "airplane_mode_radios", "Airplane mode turns off", "Uçak modu kapatır", "Which radios airplane mode turns off (cell, bluetooth, wifi, nfc).", "Uçak modunun kapattığı radyolar (cell, bluetooth, wifi, nfc).", Kind.Text, G_NET),
        Key("global", "airplane_mode_toggleable_radios", "Allowed in airplane mode", "Uçak modunda açılabilir", "Radios you may turn back on in airplane mode.", "Uçak modunda yeniden açılabilen radyolar.", Kind.Text, G_NET),
        Key("global", "wfc_ims_enabled", "Wi-Fi calling", "Wi-Fi araması", "Calls go over Wi-Fi when the carrier allows it.", "Operatör izin verirse aramalar Wi-Fi'den gider.", Kind.Toggle, G_MOBILE),
        Key("global", "volte_vt_enabled", "Video calling (VoLTE)", "Görüntülü arama (VoLTE)", "Video calls over 4G when the carrier allows it.", "Operatör izin verirse 4G üzerinden görüntülü arama.", Kind.Toggle, G_MOBILE),
        // accessibility
        Key("secure", "accessibility_display_magnification_enabled", "Triple tap to zoom", "Yakınlaştırmak için üç dokun", "Three taps zoom the screen in.", "Üç dokunuş ekranı yakınlaştırır.", Kind.Toggle, G_A11Y),
        Key("secure", "accessibility_autoclick_enabled", "Auto click", "Otomatik tıklama", "With a mouse, a click when the pointer stops.", "Fareyle imleç durunca tıklar.", Kind.Toggle, G_A11Y),
        Key("secure", "accessibility_shortcut_on_lock_screen", "Shortcut on lock screen", "Kilit ekranında kısayol", "Both volume keys start the accessibility shortcut when locked.", "Kilitliyken iki ses tuşu erişilebilirlik kısayolunu açar.", Kind.Toggle, G_A11Y),
        Key("secure", "accessibility_display_daltonizer", "Colour correction mode", "Renk düzeltme türü", "Which colour blindness the correction is for.", "Düzeltmenin hangi renk körlüğü için olduğu.", Kind.Choice, G_A11Y,
            listOf("11" to tr("Red-green (deuteranomaly)", "Kırmızı-yeşil (döteranomali)"), "12" to tr("Red-green (protanomaly)", "Kırmızı-yeşil (protanomali)"), "13" to tr("Blue-yellow", "Mavi-sarı"), "0" to tr("Greyscale", "Gri tonlama"))),
        Key("secure", "accessibility_interactive_ui_timeout_ms", "Time to take action", "İşlem yapma süresi", "How long messages that ask you to act stay up.", "Bir şey yapmanızı isteyen mesajların ne kadar kalacağı.", Kind.Choice, G_A11Y,
            listOf("0" to tr("Default", "Varsayılan"), "10000" to "10 s", "30000" to "30 s", "60000" to "1 min", "120000" to "2 min")),
        Key("global", "activity_starts_logging_enabled", "Log app starts", "Uygulama açılışlarını kaydet", "The system logs which app started which screen.", "Sistem hangi uygulamanın hangi ekranı açtığını kaydeder.", Kind.Toggle, G_TROUBLE),
    )

    /** The status bar icons that can be hidden (the "icon_blacklist" key of AOSP; Pixel, LineageOS and most phones read it, Samsung in part). */
    val ICONS = listOf(
        "rotate" to tr("Rotation", "Döndürme"), "headset" to tr("Headset", "Kulaklık"), "volume" to tr("Volume / silent", "Ses / sessiz"),
        "zen" to tr("Do not disturb", "Rahatsız etmeyin"), "alarm_clock" to tr("Alarm", "Alarm"), "bluetooth" to "Bluetooth", "nfc" to "NFC",
        "hotspot" to tr("Hotspot", "Erişim noktası"), "location" to tr("Location", "Konum"), "cast" to tr("Cast", "Yansıtma"), "vpn" to "VPN",
        "wifi" to "Wi-Fi", "mobile" to tr("Mobile signal", "Mobil sinyal"), "airplane" to tr("Airplane", "Uçak modu"), "ethernet" to "Ethernet",
        "battery" to tr("Battery", "Pil"), "clock" to tr("Clock", "Saat"), "data_saver" to tr("Data saver", "Veri tasarrufu"), "managed_profile" to tr("Work profile", "İş profili"),
    )

    // ---- who may write what ----
    private val PUBLIC_SYSTEM = setOf("font_scale", "screen_off_timeout", "accelerometer_rotation", "user_rotation", "screen_brightness", "screen_brightness_mode",
        "haptic_feedback_enabled", "sound_effects_enabled", "dtmf_tone", "vibrate_when_ringing")
    fun canSystem(c: Context) = runCatching { Settings.System.canWrite(c) }.getOrDefault(false)
    fun canSecure(c: Context) = c.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == android.content.pm.PackageManager.PERMISSION_GRANTED
    fun privileged() = Privilege.mode != Privilege.Mode.None
    /** True when this key can really be written now (else the row is shown off, with what it needs). */
    fun canWrite(c: Context, h: String, k: String) = canSecure(c) || privileged() || (h == "system" && k in PUBLIC_SYSTEM && canSystem(c))
    /** With root or Shizuku, Pulse gives itself the secure settings permission, so later writes need neither. */
    fun grantSecure(c: Context): Boolean {
        if (!privileged()) runCatching { Privilege.detect() }
        if (privileged()) Privilege.run("pm grant ${c.packageName} android.permission.WRITE_SECURE_SETTINGS")
        return canSecure(c)
    }
    fun adbGrant(c: Context) = "adb shell pm grant ${c.packageName} android.permission.WRITE_SECURE_SETTINGS"
    /** Display keys that can leave the phone hard to use: their change goes back by itself after 15 s unless kept. */
    val CRITICAL = setOf("font_scale", "peak_refresh_rate", "min_refresh_rate", "font_weight_adjustment", "accessibility_display_inversion_enabled", "wm/density")

    // ---- the old values, kept the first time Pulse changes a key ----
    private const val NONE = "\u0000none"
    private fun keep(c: Context) = c.getSharedPreferences("sysset_orig", Context.MODE_PRIVATE)
    fun changedCount(c: Context) = keep(c).all.size

    private fun uriOf(h: String) = when (h) { "system" -> Settings.System.CONTENT_URI; "global" -> Settings.Global.CONTENT_URI; else -> Settings.Secure.CONTENT_URI }

    fun read(c: Context, h: String, k: String): String? = runCatching {
        when (h) { "system" -> Settings.System.getString(c.contentResolver, k); "global" -> Settings.Global.getString(c.contentResolver, k); else -> Settings.Secure.getString(c.contentResolver, k) }
    }.getOrNull()

    fun readHive(c: Context, h: String): List<Pair<String, String>> = runCatching {
        val out = ArrayList<Pair<String, String>>()
        c.contentResolver.query(uriOf(h), arrayOf("name", "value"), null, null, "name ASC")?.use { cur -> while (cur.moveToNext()) out += (cur.getString(0).orEmpty() to cur.getString(1).orEmpty()) }
        out
    }.getOrDefault(emptyList())

    private fun rawWrite(c: Context, h: String, k: String, v: String?): Boolean {
        val own = runCatching {
            if (v == null) false else when (h) {
                "system" -> Settings.System.canWrite(c) && Settings.System.putString(c.contentResolver, k, v)
                "global" -> Settings.Global.putString(c.contentResolver, k, v)
                else -> Settings.Secure.putString(c.contentResolver, k, v)
            }
        }.getOrDefault(false)
        if (own) return true
        if (Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() }
        val q = { x: String -> "'" + x.replace("'", "'\\''") + "'" }
        val cmd = if (v == null) "settings delete $h ${q(k)}" else "settings put $h ${q(k)} ${q(v)}"
        if (Privilege.run(cmd).code != 0) return false
        return read(c, h, k) == v
    }

    /** Writes [v] (null deletes); the value before Pulse's first change is kept for Undo. False when the phone did not allow it. */
    fun write(c: Context, h: String, k: String, v: String?): Boolean {
        val id = "$h/$k"
        val before = read(c, h, k)
        if (!keep(c).contains(id)) keep(c).edit().putString(id, before ?: NONE).apply()
        val ok = rawWrite(c, h, k, v)
        if (ok && (v ?: NONE) == keep(c).getString(id, null)) keep(c).edit().remove(id).apply()
        return ok
    }

    /** Puts every key Pulse changed back as it was (and the display size). Returns how many came back. */
    fun undoAll(c: Context): Int {
        var n = 0
        keep(c).all.forEach { (id, old) ->
            if (id == "wm/density") { if (setDensityRaw((old as? String)?.toIntOrNull())) n++; return@forEach }
            val h = id.substringBefore('/'); val k = id.substringAfter('/')
            val v = (old as? String).takeIf { it != NONE }
            if (rawWrite(c, h, k, v)) n++
        }
        keep(c).edit().clear().apply()
        return n
    }

    // ---- display size (wm density) ----
    fun densityNow(c: Context): Int = c.resources.configuration.densityDpi
    fun densityStock(): Int? = runCatching {
        Privilege.run("wm density").text.lines().firstOrNull { it.contains("Physical") }?.substringAfter(':')?.trim()?.toIntOrNull()
    }.getOrNull()
    private fun setDensityRaw(dpi: Int?): Boolean {
        if (Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() }
        return Privilege.run(if (dpi == null) "wm density reset" else "wm density $dpi").code == 0
    }
    fun setDensity(c: Context, dpi: Int?): Boolean {
        if (!keep(c).contains("wm/density")) keep(c).edit().putString("wm/density", densityNow(c).toString()).apply()
        return setDensityRaw(dpi)
    }

    // ---- status bar icons ----
    fun hiddenIcons(c: Context): Set<String> = read(c, "secure", "icon_blacklist").orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    fun setIconHidden(c: Context, slot: String, hide: Boolean): Boolean {
        val now = hiddenIcons(c)
        val next = if (hide) now + slot else now - slot
        return write(c, "secure", "icon_blacklist", next.joinToString(",").ifEmpty { null } ?: "")
    }

    /** The battery in the status bar: 0 icon, 1 icon and %, 2 % only (Samsung's "percentage only"), 3 hidden. */
    fun batteryMode(c: Context): Int {
        val pct = read(c, "system", "status_bar_show_battery_percent") == "1" || read(c, "system", "display_battery_percentage") == "1"
        val hidden = "battery" in hiddenIcons(c)
        return when { hidden && pct -> 2; hidden -> 3; pct -> 1; else -> 0 }
    }
    fun setBatteryMode(c: Context, m: Int): Boolean {
        val pct = if (m == 1 || m == 2) "1" else "0"
        val a = write(c, "system", "status_bar_show_battery_percent", pct)
        if (android.os.Build.MANUFACTURER.equals("samsung", true)) write(c, "system", "display_battery_percentage", pct)
        val b = setIconHidden(c, "battery", m >= 2)
        return a || b
    }

    /** A key's name as people read it: the known name, else the key with its words split and common shortenings written out. */
    fun prettyName(k: String): String {
        CATALOG.firstOrNull { it.key == k }?.let { return it.name }
        val words = k.replace('.', '_').replace('-', '_').split('_').filter { it.isNotEmpty() }.map { w ->
            when (w.lowercase()) {
                "btn" -> "button"; "cfg", "conf" -> "config"; "num" -> "number"; "max" -> "maximum"; "min" -> "minimum"; "ms" -> "(ms)"; "pct", "percent" -> "percent"
                "en", "enabled" -> "on"; "dis", "disabled" -> "off"; "bt" -> "Bluetooth"; "wifi" -> "Wi-Fi"; "nfc" -> "NFC"; "adb" -> "ADB"; "ui" -> "UI"; "sim" -> "SIM"
                "db" -> "database"; "tts" -> "text to speech"; "dnd", "zen" -> "do not disturb"; "aod" -> "always on display"; "hdr" -> "HDR"; "gps" -> "GPS"; "id" -> "ID"
                else -> w.lowercase()
            }
        }
        // camelCase keys (Samsung's) are split too
        return words.joinToString(" ").replace(Regex("(?<=[a-z])(?=[A-Z])"), " ").lowercase().replaceFirstChar { it.uppercase() }
    }
    fun describe(h: String, k: String): String? = CATALOG.firstOrNull { it.key == k && it.hive == h }?.desc
}

/** Pages inside Connections: Wi-Fi, the mobile network and the SIMs, as on Samsung. */
private val SUBS = mapOf(SysSet.G_NET to listOf(SysSet.G_WIFI, SysSet.G_MOBILE, SysSet.G_SIM))
private fun parentOf(g: String?) = SUBS.entries.firstOrNull { g in it.value }?.key
private val SUB_NAMES = listOf(SysSet.G_WIFI to ("Wi-Fi" to "Wi-Fi"), SysSet.G_MOBILE to ("Mobile networks" to "Mobil ağlar"), SysSet.G_SIM to ("SIM manager" to "SIM yöneticisi"))
/** The top-level pages, Samsung's order. */
private val GROUPS = listOf(
    SysSet.G_NET to ("Connections" to "Bağlantılar"), SysSet.G_NOTIF to ("Notifications" to "Bildirimler"), SysSet.G_SOUND to ("Sounds and vibration" to "Sesler ve titreşim"),
    SysSet.G_DISPLAY to ("Display" to "Ekran"), SysSet.G_LOCK to ("Lock screen" to "Kilit ekranı"), SysSet.G_BAR to ("Status bar" to "Durum çubuğu"), SysSet.G_BATTERY to ("Battery" to "Pil"),
    SysSet.G_GESTURE to ("Gestures and buttons" to "Hareketler ve tuşlar"), SysSet.G_A11Y to ("Accessibility" to "Erişilebilirlik"), SysSet.G_ANIM to ("Animation speed" to "Animasyon hızı"),
    SysSet.G_DEV to ("Developer options" to "Geliştirici seçenekleri"), SysSet.G_TROUBLE to ("Troubleshooting" to "Sorun giderme"),
)
/** Every page, the ones inside Connections too (search and titles). */
private val ALL_GROUPS = GROUPS + SUB_NAMES
private fun groupIcon(g: String) = when (g) { SysSet.G_SIM -> "call"; SysSet.G_GESTURE -> "motion"; SysSet.G_DISPLAY -> "phone"; SysSet.G_ANIM -> "speed"; SysSet.G_DEV -> "terminal"; SysSet.G_BAR -> "fullscreen"; SysSet.G_LOCK -> "lock"; SysSet.G_NOTIF -> "bell"; SysSet.G_NET -> "wifi"; SysSet.G_TROUBLE -> "touch"; SysSet.G_A11Y -> "scale"; SysSet.G_BATTERY -> "battery"; SysSet.G_WIFI -> "wifi"; SysSet.G_MOBILE -> "globe"; else -> "volume" }

private fun groupDesc(g: String) = when (g) {
    SysSet.G_NET -> tr("Wi-Fi, mobile networks, SIMs, private DNS and airplane mode.", "Wi-Fi, mobil ağlar, SIM'ler, özel DNS ve uçak modu.")
    SysSet.G_SIM -> tr("Which SIM is used for data, calls and texts.", "Veri, arama ve SMS için hangi SIM'in kullanılacağı.")
    SysSet.G_GESTURE -> tr("Power key, one-handed mode, fingerprint swipe and assistant.", "Güç tuşu, tek el modu, parmak izi kaydırma ve asistan.")
    SysSet.G_WIFI -> tr("Scanning, sign-in page check, open network alerts.", "Tarama, giriş sayfası denetimi, açık ağ bildirimleri.")
    SysSet.G_MOBILE -> tr("Network type, roaming, Wi-Fi calling and tethering.", "Ağ türü, dolaşım, Wi-Fi araması ve paylaşım.")
    SysSet.G_NOTIF -> tr("Heads-up pop-ups, badges, Do not disturb.", "Açılır bildirimler, rozetler, Rahatsız etmeyin.")
    SysSet.G_SOUND -> tr("Touch sounds, vibration, charging and lock sounds.", "Dokunma sesleri, titreşim, şarj ve kilit sesleri.")
    SysSet.G_DISPLAY -> tr("Size, font, refresh rate and screen timeout.", "Boyut, yazı tipi, yenileme hızı ve ekran zaman aşımı.")
    SysSet.G_LOCK -> tr("What shows on the lock screen and its widgets.", "Kilit ekranında ne görüneceği ve widget'lar.")
    SysSet.G_BAR -> tr("Battery icon, clock seconds and which icons show.", "Pil simgesi, saniyeli saat ve hangi simgelerin görüneceği.")
    SysSet.G_BATTERY -> tr("Power saving, adaptive battery and app standby.", "Güç tasarrufu, uyarlanabilir pil ve uygulama bekletme.")
    SysSet.G_A11Y -> tr("Bold text, contrast, colours and bigger pointer.", "Kalın yazı, kontrast, renkler ve büyük imleç.")
    SysSet.G_ANIM -> tr("How fast windows and transitions move.", "Pencere ve geçişlerin ne hızlı oynadığı.")
    SysSet.G_DEV -> tr("USB debugging, app checks and other developer switches.", "USB hata ayıklama, uygulama denetimi ve diğer geliştirici ayarları.")
    SysSet.G_TROUBLE -> tr("Show touches, pointer location and crash dialogs.", "Dokunmaları göster, işaretçi konumu ve çökme pencereleri.")
    else -> ""
}

/** The page: the tweaks grouped into category pages, then every key of the three hives with plain names, a search over all of it, and Undo all. */
@Composable
fun SysSetPage(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // kept through a restart of the screen (from the recent apps), so it opens where it was left
    var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    var page by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    // back goes one page up: a page inside Connections back to Connections, a page to the list, the list out
    fun up() { if (page != null && tab == 0) page = parentOf(page) else onBack() }
    BackHandler { up() }
    var q by remember { mutableStateOf("") }
    var rev by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf("") }
    var choose by remember { mutableStateOf<SysSet.Key?>(null) }
    var edit by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var askDensity by remember { mutableStateOf(false) }
    var askBattery by remember { mutableStateOf(false) }
    var hive by remember { mutableStateOf("global") }
    // the phone's SIMs (slot, name, subscription number), read when the SIM page or a search needs them
    var sims by remember { mutableStateOf(emptyList<Sim>()) }
    LaunchedEffect(page, rev) { if (page == SysSet.G_SIM || page == SysSet.G_NET) sims = withContext(Dispatchers.IO) { readSims(ctx) } }
    var rows by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    LaunchedEffect(hive, rev, tab) { if (tab == 1) rows = withContext(Dispatchers.IO) { SysSet.readHive(ctx, hive) } }
    fun done(ok: Boolean) { note = if (ok) "" else tr("Not changed: the phone did not allow it. Give the access below.", "Değişmedi: telefon izin vermedi. Aşağıdaki izni verin."); rev++ }
    var pending by remember { mutableStateOf<Triple<String, String, String?>?>(null) }
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { if (!SysSet.privileged()) runCatching { Privilege.detect() } }; rev++ }
    fun set(k: SysSet.Key, v: String?) {
        if (!SysSet.canWrite(ctx, k.hive, k.key)) { note = tr("${k.name}: needs root, Shizuku or the ADB permission below.", "${k.name}: root, Shizuku ya da aşağıdaki ADB izni gerekir."); return }
        val old = SysSet.read(ctx, k.hive, k.key)
        scope.launch {
            val ok = withContext(Dispatchers.IO) { SysSet.write(ctx, k.hive, k.key, v) }
            done(ok)
            if (ok && k.key in SysSet.CRITICAL) pending = Triple(k.hive, k.key, old)
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable { up() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
            Text(ALL_GROUPS.firstOrNull { it.first == page && tab == 0 }?.second?.let { tr(it.first, it.second) } ?: tr("System settings", "Sistem ayarları"), color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            val n = remember(rev) { SysSet.changedCount(ctx) }
            if (n > 0) Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable { scope.launch { val k = withContext(Dispatchers.IO) { SysSet.undoAll(ctx) }; note = tr("$k restored", "$k geri alındı"); rev++ } }.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                PIcon("undo", T.accent, 20.dp); Spacer(Modifier.width(4.dp)); Text("$n", color = T.accent, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(tr("Tweaks", "Ayarlar"), tr("All keys", "Tüm anahtarlar")).forEachIndexed { i, t ->
                Text(t, color = if (tab == i) T.accent else T.text, fontSize = 14.sp, fontWeight = if (tab == i) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (tab == i) T.accent.copy(alpha = .14f) else T.panel).clickable { tab = i }.padding(horizontal = 12.dp, vertical = 7.dp))
            }
        }
        PField(q, { q = it }, tr("Search", "Ara"), Modifier.fillMaxWidth())
        if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp))
        val needle = q.trim()
        fun hit(vararg s: String?) = needle.isEmpty() || s.any { it != null && it.contains(needle, true) }

        // one list per page (a page opens at its top, and the list of pages keeps its own place)
        val catState = androidx.compose.runtime.key(page) { androidx.compose.foundation.lazy.rememberLazyListState() }
        if (tab == 0) LazyColumn(Modifier.weight(1f).fillMaxWidth().scrollBar(catState, T.accent), state = catState) {
            if (page == null) item(key = "access") { AccessCard(rev) { rev++ } }
            // the pages as rows (each opens on its own, nothing folds open in place): the top level, or the pages inside this one (Connections)
            val rowsHere = if (needle.isNotEmpty()) emptyList() else if (page == null) GROUPS else SUB_NAMES.filter { it.first in SUBS[page].orEmpty() }
            items(rowsHere, key = { "cat_" + it.first }) { (g, names) -> PageRow(g, tr(names.first, names.second), pageCount(g)) { page = g } }
            if (page == SysSet.G_SIM && needle.isEmpty()) item(key = "sims") { SimCards(sims) }
            ALL_GROUPS.filter { needle.isNotEmpty() || it.first == page }.forEach { (g, names) ->
                val keys = SysSet.CATALOG.filter { it.group == g && hit(it.name, it.key, it.desc) }
                val extraDensity = g == SysSet.G_DISPLAY && hit(tr("Display size", "Ekran boyutu"), "density", "dpi")
                val extraBar = g == SysSet.G_BAR && hit(tr("Battery icon", "Pil simgesi"), tr("Status bar icons", "Durum çubuğu simgeleri"), "icon_blacklist")
                if (keys.isEmpty() && !extraDensity && !extraBar) return@forEach
                if (needle.isNotEmpty()) item(key = "h_$g") {
                    Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon(groupIcon(g), T.accent, 18.dp); Spacer(Modifier.width(8.dp))
                        Text(tr(names.first, names.second), color = T.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else item(key = "d_$g") { Text(groupDesc(g), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp)) }
                if (g == SysSet.G_LOCK && hit(tr("Lock screen widgets", "Kilit ekranı widget'ları"), "widget")) item(key = "lockwidgets") { LockWidgetRows() }
                if (extraDensity) item(key = "density") {
                    val now = remember(rev) { SysSet.densityNow(ctx) }
                    SetLine("scale", tr("Display size", "Ekran boyutu"), tr("How big everything is drawn (dpi).", "Her şeyin ne büyüklükte çizildiği (dpi)."), "$now dpi", { askDensity = true })
                }
                items(keys.map { simPick(it, sims) }, key = { "k_" + it.hive + it.key }) { k ->
                    val v = remember(rev, k.key) { SysSet.read(ctx, k.hive, k.key) }
                    val can = remember(rev, k.key) { SysSet.canWrite(ctx, k.hive, k.key) }
                    Box(Modifier.graphicsLayer { alpha = if (can) 1f else .45f }) { when (k.kind) {
                        SysSet.Kind.Toggle -> SetLine(null, k.name, k.desc, null, { set(k, if (v == k.on) k.off else k.on) }) { PSwitch(v == k.on, { set(k, if (it) k.on else k.off) }, enabled = can) }
                        SysSet.Kind.Choice -> SetLine(null, k.name, k.desc, k.choices.firstOrNull { c -> v?.toFloatOrNull()?.let { it == c.first.toFloatOrNull() } ?: (v == c.first) }?.second ?: (v ?: "—"), { choose = k })
                        else -> SetLine(null, k.name, k.desc, v ?: "—", { edit = Triple(k.hive, k.key, v.orEmpty()) })
                    } }
                }
                if (extraBar) {
                    item(key = "battery") {
                        val m = remember(rev) { SysSet.batteryMode(ctx) }
                        SetLine("battery", tr("Battery icon", "Pil simgesi"), tr("Icon, number, or the number only.", "Simge, sayı ya da yalnız sayı."), batteryNames()[m], { askBattery = true })
                    }
                    items(SysSet.ICONS.filter { it.first != "battery" && hit(it.second, it.first) }, key = { "ic_" + it.first }) { (slot, name) ->
                        val shown = remember(rev, slot) { slot !in SysSet.hiddenIcons(ctx) }
                        SetLine(null, name, null, null, { scope.launch { done(withContext(Dispatchers.IO) { SysSet.setIconHidden(ctx, slot, shown) }) } }) {
                            PSwitch(shown, { on -> scope.launch { done(withContext(Dispatchers.IO) { SysSet.setIconHidden(ctx, slot, !on) }) } })
                        }
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("system" to "System", "global" to "Global", "secure" to "Secure").forEach { (id, name) ->
                    Text(name, color = if (hive == id) T.accent else T.text, fontSize = 13.sp, fontWeight = if (hive == id) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (hive == id) T.accent.copy(alpha = .14f) else T.panel).clickable { hive = id }.padding(horizontal = 12.dp, vertical = 6.dp))
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).clickable { edit = Triple(hive, "", "") }, contentAlignment = Alignment.Center) { PIcon("add", T.accent, 20.dp) }
            }
            val shown = remember(rows, needle) { rows.filter { (k, v) -> hit(k, v, SysSet.prettyName(k), SysSet.describe(hive, k)) } }
            val rawState = androidx.compose.foundation.lazy.rememberLazyListState()
            LazyColumn(Modifier.weight(1f).fillMaxWidth().scrollBar(rawState, T.accent), state = rawState) {
                items(shown, key = { it.first }) { (k, v) ->
                    Column(Modifier.fillMaxWidth().clickable { edit = Triple(hive, k, v) }.padding(vertical = 9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(SysSet.prettyName(k), color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(v, color = T.accent, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp).widthIn(max = 140.dp))
                        }
                        Text(k, color = T.sub, fontSize = 11.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        SysSet.describe(hive, k)?.let { Text(it, color = T.sub, fontSize = 12.sp) }
                    }
                }
            }
        }
    }

    choose?.let { k ->
        val v = SysSet.read(ctx, k.hive, k.key)
        ChoiceDialog(k.name, k.choices.map { it.second }, k.choices.indexOfFirst { c -> v?.toFloatOrNull()?.let { it == c.first.toFloatOrNull() } ?: (v == c.first) }, { i -> set(k, k.choices[i].first) }) { choose = null }
    }
    if (askBattery) ChoiceDialog(tr("Battery icon", "Pil simgesi"), batteryNames(), SysSet.batteryMode(ctx), { i -> scope.launch { done(withContext(Dispatchers.IO) { SysSet.setBatteryMode(ctx, i) }) } }) { askBattery = false }
    if (askDensity) {
        val now = SysSet.densityNow(ctx)
        val opts = listOf(null) + listOf(-80, -60, -40, -20, 20, 40, 60).map { (now + it).coerceAtLeast(200) }.distinct()
        ChoiceDialog(tr("Display size", "Ekran boyutu"), opts.map { it?.let { d -> "$d dpi" } ?: tr("Phone's own", "Telefonun kendi") }, -1, { i ->
            val was = SysSet.densityNow(ctx)
            scope.launch { val ok = withContext(Dispatchers.IO) { SysSet.setDensity(ctx, opts[i]) }; done(ok); if (ok) pending = Triple("wm", "density", was.toString()) }
        }) { askDensity = false }
    }
    pending?.let { (h, k, old) ->
        var left by remember(pending) { mutableIntStateOf(15) }
        fun revert() {
            pending = null
            scope.launch { done(withContext(Dispatchers.IO) { if (h == "wm") SysSet.setDensity(ctx, old?.toIntOrNull()) else SysSet.write(ctx, h, k, old) }) }
        }
        LaunchedEffect(pending) { while (left > 0) { kotlinx.coroutines.delay(1000); left-- }; revert() }
        Dialog(onDismissRequest = {}) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(T.radius)).background(T.panel).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("Keep this change?", "Bu değişiklik kalsın mı?"), color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(tr("It goes back by itself in $left s.", "$left sn sonra kendiliğinden geri alınır."), color = T.sub, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PButton(tr("Undo", "Geri al"), compact = true) { revert() }
                    Spacer(Modifier.weight(1f))
                    PButton(tr("Keep", "Koru"), compact = true) { pending = null }
                }
            }
        }
    }
    edit?.let { (h, k0, v0) ->
        var k by remember(edit) { mutableStateOf(k0) }
        var v by remember(edit) { mutableStateOf(v0) }
        Dialog(onDismissRequest = { edit = null }) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(T.radius)).background(T.panel).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (k0.isEmpty()) tr("New key", "Yeni anahtar") else SysSet.prettyName(k0), color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                if (k0.isEmpty()) PField(k, { k = it }, tr("Key", "Anahtar"), Modifier.fillMaxWidth()) else Text("$h / $k0", color = T.sub, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                SysSet.describe(h, k0)?.let { Text(it, color = T.sub, fontSize = 13.sp) }
                PField(v, { v = it }, tr("Value", "Değer"), Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (k0.isNotEmpty()) PButton(tr("Delete", "Sil"), danger = true, compact = true) { scope.launch { done(withContext(Dispatchers.IO) { SysSet.write(ctx, h, k0, null) }) }; edit = null }
                    Spacer(Modifier.weight(1f))
                    PButton(tr("Save", "Kaydet"), compact = true) { val key = k.trim(); if (key.isNotEmpty()) scope.launch { done(withContext(Dispatchers.IO) { SysSet.write(ctx, h, key, v) }) }; edit = null }
                }
            }
        }
    }
}

/** What Pulse may change now, and the one step that gives the rest: Write settings, root or Shizuku, or one ADB command. */
@Composable
private fun AccessCard(rev: Int, changed: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val sys = remember(rev) { SysSet.canSystem(ctx) }
    val sec = remember(rev) { SysSet.canSecure(ctx) || SysSet.privileged() }
    if (sys && sec) return
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(T.radius)).background(T.accent.copy(alpha = .1f)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("Some settings are off until you give access", "Bazı ayarlar izin verilene kadar kapalı"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        if (!sys) {
            Text(tr("Basic ones (font size, timeout, rotation, sounds) need Modify system settings.", "Temel olanlar (yazı boyutu, zaman aşımı, döndürme, sesler) için Sistem ayarlarını değiştirme izni gerekir."), color = T.sub, fontSize = 13.sp)
            PButton(tr("Allow", "İzin ver"), compact = true) {
                runCatching { ctx.startActivity(android.content.Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:" + ctx.packageName)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
        }
        if (!sec) {
            Text(tr("The rest (dimmed below) need root, Shizuku, or this command once from a computer:", "Geri kalanlar (aşağıda soluk) için root, Shizuku ya da bilgisayardan bir kez bu komut gerekir:"), color = T.sub, fontSize = 13.sp)
            val cmd = SysSet.adbGrant(ctx)
            Text(cmd, color = T.text, fontSize = 12.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(T.panel).clickable {
                ctx.getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(android.content.ClipData.newPlainText("adb", cmd))
            }.padding(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PButton(tr("Use root or Shizuku", "Root ya da Shizuku kullan"), compact = true) {
                    if (Privilege.shizukuRunning()) Privilege.requestShizuku()
                    scope.launch { withContext(Dispatchers.IO) { SysSet.grantSecure(ctx) }; changed() }
                }
                PButton(tr("Check again", "Yeniden bak"), compact = true) { changed() }
            }
        }
    }
}

private fun batteryNames() = listOf(tr("Icon", "Simge"), tr("Icon and number", "Simge ve sayı"), tr("Number only", "Yalnız sayı"), tr("Hidden", "Gizli"))

/** A full-width row: icon, title, a short line of what it does, and the value or a switch at the end. */
@Composable
private fun SetLine(icon: String?, title: String, desc: String?, value: String?, onClick: () -> Unit, end: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { PIcon(icon, T.sub, 20.dp); Spacer(Modifier.width(12.dp)) } else Spacer(Modifier.width(32.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = T.text, fontSize = 15.sp)
            if (!desc.isNullOrEmpty()) Text(desc, color = T.sub, fontSize = 12.sp)
        }
        if (value != null) Text(value, color = T.accent, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
        if (end != null) { Spacer(Modifier.width(8.dp)); end() }
    }
}

/** A radio list in a dialog drawn with the look's own panel and radios. */
@Composable
private fun ChoiceDialog(title: String, names: List<String>, sel: Int, pick: (Int) -> Unit, close: () -> Unit) {
    Dialog(onDismissRequest = close) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(T.radius)).background(T.panel).padding(vertical = 12.dp).animateContentSize()) {
            Text(title, color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp))
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                names.forEachIndexed { i, n ->
                    Row(Modifier.fillMaxWidth().clickable { pick(i); close() }.padding(horizontal = 14.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        PRadio(i == sel, { pick(i); close() })
                        Spacer(Modifier.width(8.dp))
                        Text(n, color = T.text, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}


/** A thin scroll bar on the right of a list: where the list is and how much of it is shown. */
private fun Modifier.scrollBar(state: androidx.compose.foundation.lazy.LazyListState, color: androidx.compose.ui.graphics.Color): Modifier = drawWithContent {
    drawContent()
    val info = state.layoutInfo
    val total = info.totalItemsCount
    val seen = info.visibleItemsInfo.size
    if (total <= 0 || seen >= total) return@drawWithContent
    val h = size.height
    val thumb = (h * seen / total).coerceAtLeast(24.dp.toPx())
    val top = (h - thumb) * (state.firstVisibleItemIndex.toFloat() / (total - seen).coerceAtLeast(1)).coerceIn(0f, 1f)
    drawRoundRect(color.copy(alpha = .7f), topLeft = androidx.compose.ui.geometry.Offset(size.width - 4.dp.toPx(), top),
        size = androidx.compose.ui.geometry.Size(3.dp.toPx(), thumb), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
}


/** Widgets on the lock screen: on/off, the widgets (each removable), where the card sits and how it comes up. */
@Composable
private fun LockWidgetRows() {
    val ctx = LocalContext.current
    var rev by remember { mutableIntStateOf(0) }
    var on by remember { mutableStateOf(com.umutk.pulse.features.LockWidgets.on(ctx)) }
    var picking by remember { mutableStateOf(false) }
    var askAnim by remember { mutableStateOf(false) }
    var askTop by remember { mutableStateOf(false) }
    val add = com.umutk.pulse.extras.launcher.rememberWidgetAdd(onSave = { id, _ -> com.umutk.pulse.features.LockWidgets.add(ctx, id) }) { rev++ }
    val anims = listOf("rise" to tr("Rise", "Yüksel"), "fade" to tr("Fade", "Belir"), "scale" to tr("Pop", "Büyü"), "none" to tr("None", "Yok"))
    val tops = listOf(.18f to tr("Top", "Üst"), .3f to tr("Under the clock", "Saatin altı"), .42f to tr("Middle", "Orta"), .58f to tr("Low", "Alt"))
    Column {
        SetLine("widgets", tr("Lock screen widgets", "Kilit ekranı widget'ları"), tr("Any app's widgets over the lock screen (accessibility: Pulse Cover).", "Herhangi bir uygulamanın widget'ları kilit ekranında (erişilebilirlik: Pulse Cover)."), null,
            { on = !on; com.umutk.pulse.features.LockWidgets.setOn(ctx, on) }) { PSwitch(on, { on = it; com.umutk.pulse.features.LockWidgets.setOn(ctx, it) }) }
        if (on) {
            val ids = remember(rev) { com.umutk.pulse.features.LockWidgets.ids(ctx) }
            val mgr = remember { android.appwidget.AppWidgetManager.getInstance(ctx) }
            ids.forEach { id ->
                val info = remember(id) { mgr.getAppWidgetInfo(id) }
                val name = remember(id) { info?.loadLabel(ctx.packageManager) ?: "#$id" }
                SetLine(null, name, info?.provider?.packageName, null, {}) {
                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).clickable { com.umutk.pulse.features.LockWidgets.remove(ctx, id); rev++ }, contentAlignment = Alignment.Center) { PIcon("delete", T.sub, 20.dp) }
                }
            }
            SetLine("add", tr("Add widget", "Widget ekle"), null, null, { picking = true })
            SetLine("speed", tr("Opening", "Açılış"), null, anims.firstOrNull { it.first == com.umutk.pulse.features.LockWidgets.anim(ctx) }?.second, { askAnim = true })
            SetLine("height", tr("Place", "Yer"), null, tops.minByOrNull { kotlin.math.abs(it.first - com.umutk.pulse.features.LockWidgets.top(ctx)) }?.second, { askTop = true })
        }
    }
    if (picking) com.umutk.pulse.extras.launcher.WidgetPickDialog(onPick = { picking = false; add(it) }, onDismiss = { picking = false })
    if (askAnim) ChoiceDialog(tr("Opening", "Açılış"), anims.map { it.second }, anims.indexOfFirst { it.first == com.umutk.pulse.features.LockWidgets.anim(ctx) }, { com.umutk.pulse.features.LockWidgets.setAnim(ctx, anims[it].first); rev++ }, { askAnim = false })
    if (askTop) ChoiceDialog(tr("Place", "Yer"), tops.map { it.second }, tops.indexOfFirst { it.first == com.umutk.pulse.features.LockWidgets.top(ctx) }, { com.umutk.pulse.features.LockWidgets.setTop(ctx, tops[it].first); rev++ }, { askTop = false })
}


/** A page of SetEdit as a row: its icon, name, what is in it and how many settings; a tap opens it as a page of its own. */
@Composable
private fun PageRow(g: String, name: String, n: Int, open: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { open() }.padding(vertical = 12.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(T.accent.copy(alpha = .14f)), contentAlignment = Alignment.Center) { PIcon(groupIcon(g), T.accent, 20.dp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(groupDesc(g), color = T.sub, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Text("$n", color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 6.dp))
        PIcon("chevron", T.sub, 18.dp, Modifier.graphicsLayer { rotationZ = -90f })
    }
}

/** How many settings a page holds, the pages inside it included. */
private fun pageCount(g: String): Int = SysSet.CATALOG.count { it.group == g } + (if (g == SysSet.G_DISPLAY) 1 else 0) + (if (g == SysSet.G_BAR) SysSet.ICONS.size else 0) +
    (if (g == SysSet.G_LOCK) 1 else 0) + SUBS[g].orEmpty().sumOf { pageCount(it) }

/** One SIM of the phone: its subscription number (what the data, call and SMS keys hold), slot and names. */
internal class Sim(val id: String, val slot: Int, val name: String, val carrier: String, val number: String)

/** The SIMs: from the phone's own list when Pulse may read it, else from the SIM table with root or Shizuku. Empty when neither works. */
internal fun readSims(c: Context): List<Sim> {
    val own = runCatching {
        val sm = c.getSystemService(android.telephony.SubscriptionManager::class.java)
        @Suppress("MissingPermission") sm?.activeSubscriptionInfoList.orEmpty().map {
            @Suppress("DEPRECATION") Sim(it.subscriptionId.toString(), it.simSlotIndex, it.displayName?.toString().orEmpty(), it.carrierName?.toString().orEmpty(), runCatching { it.number }.getOrNull().orEmpty())
        }
    }.getOrDefault(emptyList())
    if (own.isNotEmpty()) return own
    if (Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() }
    if (Privilege.mode == Privilege.Mode.None) return emptyList()
    // content query prints one "Row: n _id=1, sim_id=0, display_name=..., carrier_name=..., number=..." line per SIM ever seen; sim_id -1 is not in the phone now
    val out = runCatching { Privilege.run("content query --uri content://telephony/siminfo --projection _id:sim_id:display_name:carrier_name:number").text }.getOrDefault("")
    return out.lines().filter { it.startsWith("Row:") }.mapNotNull { line ->
        fun f(k: String) = Regex("(?:^|, |\\d )$k=([^,]*)").find(line)?.groupValues?.get(1)?.trim()?.takeIf { it != "NULL" }.orEmpty()
        val slot = f("sim_id").toIntOrNull() ?: -1
        if (slot < 0) null else Sim(f("_id"), slot, f("display_name"), f("carrier_name"), f("number"))
    }.sortedBy { it.slot }
}

/** The data, call and SMS SIM keys as a pick of the phone's SIMs (a typed number when the SIMs cannot be read). */
private fun simPick(k: SysSet.Key, sims: List<Sim>): SysSet.Key {
    if (k.group != SysSet.G_SIM || k.kind != SysSet.Kind.Text || sims.isEmpty()) return k
    val choices = sims.map { it.id to "SIM ${it.slot + 1}: " + it.name.ifEmpty { it.carrier }.ifEmpty { "#" + it.id } } +
        (if (k.key == "multi_sim_data_call") emptyList() else listOf("-1" to tr("Ask every time", "Her seferinde sor")))
    return SysSet.Key(k.hive, k.key, k.en, k.trn, k.descEn, k.descTr, SysSet.Kind.Choice, k.group, choices)
}

/** The SIMs in the phone, one card each, and the phone's own SIM screen for what a key cannot change (turning a SIM off, its name). */
@Composable
private fun SimCards(sims: List<Sim>) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (sims.isEmpty()) Text(tr("Pulse cannot read the SIMs: with root or Shizuku they are listed here. The keys below still work with their numbers.",
            "Pulse SIM'leri okuyamıyor: root ya da Shizuku ile burada listelenir. Aşağıdaki anahtarlar numaralarıyla yine çalışır."), color = T.sub, fontSize = 13.sp)
        sims.forEach { s ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(T.panel).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(T.accent.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                    Text("${s.slot + 1}", color = T.accent, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.name.ifEmpty { s.carrier }.ifEmpty { "SIM ${s.slot + 1}" }, color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(listOf(s.carrier, s.number).filter { it.isNotEmpty() }.joinToString(" · ").ifEmpty { tr("Subscription", "Abonelik") + " #" + s.id }, color = T.sub, fontSize = 12.sp)
                }
            }
        }
        SetLine("settings", tr("Phone's SIM settings", "Telefonun SIM ayarları"), tr("Turn a SIM off, rename it, eSIMs.", "SIM'i kapatma, adını değiştirme, eSIM'ler."), null, {
            val tries = listOf("android.settings.MANAGE_ALL_SIM_PROFILES_SETTINGS", Settings.ACTION_NETWORK_OPERATOR_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
            tries.firstOrNull { a -> runCatching { ctx.startActivity(android.content.Intent(a).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess }
        })
    }
}
