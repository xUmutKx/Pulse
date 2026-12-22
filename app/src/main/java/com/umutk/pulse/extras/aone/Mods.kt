@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.umutk.pulse.extras.aone

import androidx.compose.material3.Text
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Whether LSPosed has loaded Pulse's module (Pulse is the module; A only adds its own hooks to it). */
object HookState {
    fun active(): Boolean = runCatching { com.umutk.pulse.extras.blackout.Status.isActive() }.getOrDefault(false)
}

/** The switches the hooks read. World-readable so XSharedPreferences can open the file in the hooked apps; LSPosed allows it for its modules, anywhere else the file stays private. */
@Suppress("DEPRECATION")
fun Context.hookPrefs(): SharedPreferences = try {
    getSharedPreferences("aone_hooks", Context.MODE_WORLD_READABLE)
} catch (_: SecurityException) {
    getSharedPreferences("aone_hooks", Context.MODE_PRIVATE)
}

data class HookItem(val key: String, val title: String, val sub: String?, val icon: String)

data class HookField(val key: String, val label: String, val def: String, val single: Boolean = true)

val HOOK_INPUTS: Map<String, List<HookField>> = mapOf(
    "sui_sb_pad" to listOf(HookField("sb_pad_l", "Sol boşluk (dp)", "10"), HookField("sb_pad_r", "Sağ boşluk (dp)", "10")),
    "sui_batt_scale" to listOf(HookField("batt_sx", "Genişlik %", "100"), HookField("batt_sy", "Yükseklik %", "100")),
    "sui_clock_scale" to listOf(HookField("clock_scale", "Boyut %", "100")),
    "sui_clock_fmt" to listOf(HookField("clock_fmt", "Kalıp (örn. HH:mm:ss)", "HH:mm")),
    "sui_notif_max" to listOf(HookField("notif_max", "Simge sayısı", "20")),
    "sui_ongoing_media" to listOf(HookField("ongoing_pkgs", "Paket adları (virgülle)", "", false)),
    "app_nfc_filter" to listOf(HookField("nfc_mode", "Mod: 1=listedekini engelle, 2=sadece listedekine izin", "1"), HookField("nfc_cards", "Kart UID'leri (HEX, virgülle)", "", false)),
    "app_br_country" to listOf(HookField("br_country", "Ülke kodu", "US")),
    "lau_dock" to listOf(HookField("lau_dock_dp", "Alt boşluk (dp)", "20")),
    "app_watch_region" to listOf(HookField("watch_mode", "Wear OS: 0=normal, 1=Çin, 2=Global", "0")),
)

val HOOK_GROUPS = listOf(
    "Sistem" to listOf(
        HookItem("no_72h_pin", "72 saatte bir PIN sorma", "Güçlü kimlik doğrulama zamanlayıcısını kapatır", "Pin"),
        HookItem("keep_open_max", "“Açık tut” uygulama sınırı", "Sınır aşağıdan ayarlanır", "PushPin"),
        HookItem("no_wake_unplug", "Şarjdan çıkınca ekranı açma", null, "PowerOff"),
        HookItem("fcm_unlimit", "FCM ağ sınırını kaldır", "Çin/HK yazılımlarında bildirim gecikmesi", "Notifications"),
        HookItem("flag_secure", "Ekran görüntüsü kısıtını kaldır", "FLAG_SECURE uygulamalarda da görüntü/kayıt", "Screenshot"),
        HookItem("notif_blockable", "Tüm sistem bildirim kategorilerini kapatılabilir yap", null, "NotificationsOff"),
        HookItem("app_jump_block", "Uygulama yönlendirme engelleme", "Uygulamaların seni başka uygulamaya atmasını engelleme seçeneğini açar (One UI 7+)", "Block"),
        HookItem("rotation_all", "Tüm döndürme açılarına izin ver", "180° dahil", "ScreenRotation"),
    ),
    "SystemUI" to listOf(
        HookItem("sui_no_emergency", "Kilit ekranında acil arama butonunu gizle", null, "LocalHospital"),
        HookItem("sui_no_shot_sound", "Ekran görüntüsü sesini kapat", null, "VolumeOff"),
        HookItem("sui_no_grouping", "Bildirim gruplamayı kapat", "Tüm uygulamalarda. Tek tek seçmek için “Bildirim grupları” modülü", "ViewAgenda"),
        HookItem("sui_expand_notif", "Bildirimleri hep genişletilmiş göster", null, "UnfoldMore"),
        HookItem("sui_hide_devctl", "Hızlı ayarlarda Cihaz kontrolü kutucuğunu gizle", null, "Devices"),
        HookItem("sui_hide_smartview", "Hızlı ayarlarda Smart View kutucuğunu gizle", null, "Cast"),
        HookItem("sui_hide_datausage", "Hızlı ayarlarda veri kullanımı çubuğunu gizle", null, "DataUsage"),
        HookItem("sui_no_hbm_dialog", "Yüksek parlaklık uyarısını kapat", null, "BrightnessHigh"),
        HookItem("sui_dt2s", "Durum çubuğuna çift dokun: ekranı kapat", null, "TouchApp"),
        HookItem("sui_hide_lock_sb", "Kilit ekranında durum çubuğunu gizle", null, "VisibilityOff"),
        HookItem("sui_carrier", "Özel operatör adı", "Aşağıya yaz", "Edit"),
        HookItem("sui_aod_no_sb", "AOD'de durum çubuğunu gizle", null, "VisibilityOff"),
        HookItem("sui_aod_bright", "AOD parlaklık sınırını kaldır", null, "BrightnessHigh"),
        HookItem("sui_flashlight_low", "Düşük pilde feneri engelleme", null, "FlashlightOn"),
        HookItem("sui_sb_top", "Durum çubuğu içeriğini üste hizala", null, "VerticalAlignTop"),
        HookItem("sui_sb_pad", "Durum çubuğu yan boşlukları", null, "SpaceBar"),
        HookItem("sui_batt_scale", "Pil simgesi boyutu", null, "BatteryFull"),
        HookItem("sui_batt_nobolt", "Pilde şarj / güç tasarrufu işaretini gizle", "LSPosed gerekir; One UI yenile", "OfflineBolt"),
        HookItem("sui_batt_nosign", "Pil yüzdesinde % işaretini gizle", null, "Percent"),
        HookItem("sui_batt_text", "Pil seviyesini yazıyla ekle", null, "Numbers"),
        HookItem("sui_batt_text_nosign", "Pil yazısında % işaretini gizle", null, "Percent"),
        HookItem("sui_clock_sec", "Saati saniyeli göster", null, "Timer"),
        HookItem("sui_clock_scale", "Saat yazı boyutu", null, "FormatSize"),
        HookItem("sui_clock_fmt", "Saat biçimi (özel)", null, "Schedule"),
        HookItem("sui_hide_secfolder", "Güvenli Klasör simgesini gizle", null, "FolderOff"),
        HookItem("sui_bt_icon", "Bluetooth simgesini geri getir", null, "Bluetooth"),
        HookItem("sui_notif_max", "Durum çubuğu bildirim simgesi sayısı", null, "Notifications"),
        HookItem("sui_notif_color", "Renkli bildirim simgeleri", null, "Palette"),
        HookItem("sui_netspeed", "Ağ hızını gerçek zamanlı göster", null, "NetworkCheck"),
        HookItem("sui_qs_5g", "Hızlı ayarlarda 5G kutucuğu", null, "SignalCellular4Bar"),
        HookItem("sui_qs_chunk", "Kutucuk bölümünü hep açık tut", null, "UnfoldMore"),
        HookItem("sui_qs_eraser", "Ses silici bannerını gizle", null, "MusicOff"),
        HookItem("sui_aod_wall", "AOD: sadece duvar kâğıdı", null, "Wallpaper"),
        HookItem("sui_aod_charge", "AOD: şarj bilgisini gizle", null, "BatteryChargingFull"),
        HookItem("sui_aod_lunar", "AOD/Kilit: ay takvimi", null, "Event"),
        HookItem("sui_ongoing_media", "Medya devam eden etkinliğini gizle", null, "PlayDisabled"),
    ),
    "Ayarlar" to listOf(
        HookItem("set_peak_refresh", "Geliştirici: “En yüksek yenileme hızını zorla”", null, "Speed"),
        HookItem("set_any_font", "Her fontu kullanabil", null, "FontDownload"),
        HookItem("set_battery_info", "Daha fazla pil bilgisi", "Döngü sayısı, üretim tarihi", "BatteryStd"),
        HookItem("set_outdoor", "Dış mekan modunu aç", null, "WbSunny"),
        HookItem("set_wifi_speed", "Wi-Fi bağlantı hızını göster", null, "Wifi"),
        HookItem("set_official", "Telefon durumu: Resmi", "Root/özel yazılım uyarısını gizler", "VerifiedUser"),
    ),
    "Uygulamalar" to listOf(
        HookItem("call_rec", "Arama kaydını etkinleştir", "Telefon uygulamasında kayıt düğmesi. LSPosed kapsamında Telefon ve Arama uygulamalarını işaretle", "Mic"),
        HookItem("call_rec_menu", "Arama kaydı: düğme yerine menüde", null, "MoreVert"),
        HookItem("call_cn_style", "Telefon: Çin tarzı arama ekranı seçenekleri", null, "Phone"),
        HookItem("dex_call_geo", "Son aramalarda numara konumu", null, "LocationOn"),
        HookItem("dex_video_speed", "Video oynatıcı: 3x ve 4x hız", null, "Speed"),
        HookItem("dex_store_ads", "Galaxy Store: reklam ve açılır pencereleri engelle", null, "Block"),
        HookItem("dex_store_tabs", "Galaxy Store: Keşfet ve Avantajlar sekmelerini gizle", null, "VisibilityOff"),
        HookItem("dex_bixby_wake", "Bixby: özel uyandırma sözü", null, "RecordVoiceOver"),
        HookItem("dex_bixby_bypass", "Bixby: uyandırma sözü kısıtlarını kaldır", null, "LockOpen"),
        HookItem("bixby_offline", "Bixby: cihazda işlemeyi aç", null, "CloudOff"),
        HookItem("app_dual_all", "Dual Messenger: tüm uygulamalar", null, "ContentCopy"),
        HookItem("app_theme_trial", "Tema denemeleri hiç bitmesin", null, "Palette"),
        HookItem("app_notes_all", "Samsung Notes: tüm AI özellikleri", null, "EditNote"),
        HookItem("lau_badge", "Launcher: kısayol rozetini kaldır", null, "Badge"),
        HookItem("lau_closeall", "Launcher: “Tümünü kapat” düğmesini gizle", null, "ClearAll"),
        HookItem("lau_search", "Launcher: uygulama aramasını gizle", null, "SearchOff"),
        HookItem("lau_dock", "Launcher: dock alt boşluğu", null, "Dock"),
        HookItem("dex_cam_menus", "Kamera: gizli menüler", null, "CameraAlt"),
        HookItem("dex_cam_temp", "Kamera: sıcaklık kısıtını kapat", null, "DeviceThermostat"),
        HookItem("dex_healthmon", "Health Monitor: ülke kontrolünü atla", null, "MonitorHeart"),
        HookItem("dex_shealth_discover", "Samsung Health: Keşfet/promosyon gizle", null, "HealthAndSafety"),
        HookItem("dex_retouch_wm", "Fotoğraf düzenleme: AI filigranı kaldır", null, "AutoFixHigh"),
        HookItem("dex_smcn_official", "Smart Manager CN: Resmi durum", null, "VerifiedUser"),
        HookItem("app_msg_rcs", "Mesajlar: RCS’i aç", null, "Chat"),
        HookItem("app_msg_spam", "Mesajlar: spam/engelleme özellikleri", null, "Block"),
        HookItem("app_myfiles_update", "Dosyalarım: güncelleme yönlendirmesini düzelt", null, "FolderOpen"),
        HookItem("app_nfc_filter", "NFC: kart filtresi", null, "Nfc"),
        HookItem("app_weather_cn", "Hava durumu: Çin sağlayıcısı", null, "WbCloudy"),
        HookItem("app_calendar_holiday", "Takvim: yerel tatil gösterimi", null, "CalendarMonth"),
        HookItem("app_mdec_cn", "Diğer cihazlarda arama/SMS", null, "Devices"),
        HookItem("app_sketch_wm", "SketchBook: AI filigranı kaldır", null, "Brush"),
        HookItem("app_spen_google", "S Pen çeviri: Google", null, "Translate"),
        HookItem("app_gallery_all", "Galeri: tüm ayarlar", null, "PhotoLibrary"),
        HookItem("app_gallery_nostudio", "Galeri: Studio menüsünü gizle", null, "VideoLibrary"),
        HookItem("app_br_speed", "Tarayıcı: daha fazla oynatma hızı", null, "Speed"),
        HookItem("app_br_country", "Tarayıcı: ülke kodu", null, "Public"),
        HookItem("app_br_customtab", "Tarayıcı: özel sekmeyi normal aç", null, "OpenInBrowser"),
        HookItem("app_watch_region", "Watch: bölge kontrolünü atla", null, "Watch"),
        HookItem("app_watch_gms", "Watch: Çin Wear OS GMS paketi", null, "Download"),
    ),
)

@Composable
fun HookRow(h: HookItem, prefs: SharedPreferences, onToggle: (Boolean) -> Unit = {}) {
    var v by remember(h.key, UixSync.rev) { mutableStateOf(prefs.getBoolean(h.key, false)) }
    val uixOff = rememberUixOff()
    SwitchRow(h.title, h.sub, v, h.icon) { v = it; prefs.edit().putBoolean(h.key, it).apply(); uixOff(h.key); Restart.need(h.key); onToggle(it) }
    if (h.key == "sui_carrier" && v) {
        var cn by remember { mutableStateOf(prefs.getString("carrier_name", "") ?: "") }
        AField(cn, { cn = it; prefs.edit().putString("carrier_name", it).apply() }, Modifier.fillMaxWidth(), singleLine = true, hint = tl("Operatör adı"))
    }
    if (v) HOOK_INPUTS[h.key]?.forEach { f ->
        var t by remember(f.key) { mutableStateOf(prefs.getString(f.key, f.def) ?: f.def) }
        AField(t, { t = it; prefs.edit().putString(f.key, it).apply() }, Modifier.fillMaxWidth(), singleLine = f.single, hint = tl(f.label))
    }
    if (h.key == "keep_open_max" && v) {
        var n by remember { mutableStateOf(prefs.getString("keep_open_num", "10") ?: "10") }
        ChoiceRow("“Açık tut” uygulama sınırı", listOf("5", "10", "15", "20", "30").map { it to it }, n) { n = it; prefs.edit().putString("keep_open_num", it).apply() }
    }
}

private val APP_PREFIX = listOf(
    "call_" to "Telefon", "dex_call" to "Telefon", "lau_" to "Launcher", "dex_cam" to "Kamera", "dex_healthmon" to "Health Monitor",
    "dex_shealth" to "Samsung Health", "dex_retouch" to "Fotoğraf düzenleme", "dex_smcn" to "Smart Manager", "app_msg" to "Mesajlar",
    "app_myfiles" to "Dosyalarım", "app_nfc" to "NFC", "app_weather" to "Hava durumu", "app_calendar" to "Takvim", "app_mdec" to "Diğer cihazlar",
    "app_sketch" to "SketchBook", "app_spen" to "S Pen", "app_gallery" to "Galeri", "app_br" to "Tarayıcı", "app_watch" to "Watch",
    "dex_store" to "Galaxy Store", "dex_bixby" to "Bixby", "bixby_" to "Bixby", "dex_video" to "Video", "app_dual" to "Dual Messenger",
    "app_theme" to "Tema", "app_notes" to "Samsung Notes",
)
private fun appOf(key: String) = APP_PREFIX.firstOrNull { key.startsWith(it.first) }?.second ?: "Diğer"

/** Yalnızca saat ya da Çin yazılımı olanların işine yarayanlar: ayrı, kapalı bölümde. */
@Suppress("unused") private val NICHE = setOf("app_watch_region", "app_watch_gms", "app_weather_cn", "dex_smcn_official", "app_calendar_holiday", "app_mdec_cn", "fcm_unlimit")

@Composable
fun LsposedScreen() {
    val ctx = LocalContext.current
    val su = rememberSu()
    val prefs = remember { ctx.hookPrefs() }
    val active = remember { HookState.active() }
    var q by rememberSaveable { mutableStateOf("") }
    var onlyOn by rememberSaveable { mutableStateOf(false) }
    var rev by remember { mutableIntStateOf(0) }
    var niche by rememberSaveable { mutableStateOf(false) }
    val ask = rememberAsk()
    var askOff by remember { mutableStateOf(false) }
    val count = remember(rev) { HOOK_GROUPS.sumOf { g -> g.second.count { prefs.getBoolean(it.key, false) } } }
    AField(q, { q = it }, Modifier.fillMaxWidth().padding(top = 12.dp), hint = tl("Hook ara…"), singleLine = true, search = true, trailing = { if (q.isNotEmpty()) AIconButton({ q = "" }) { AIcon("Close", null) } })
    Row(Modifier.padding(top = 10.dp)) { Pill(tl("Açık olanlar") + " ($count)", onlyOn) { onlyOn = !onlyOn } }
    fun matches(h: HookItem) = (!onlyOn || prefs.getBoolean(h.key, false)) && (q.isBlank() || listOf(h.title, tl(h.title), h.sub ?: "", tl(h.sub ?: ""),
        INFO[h.title]?.tr ?: "", INFO[h.title]?.en ?: "").any { it.contains(q.trim(), ignoreCase = true) })
    Sec("Durum") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(if (active) OkText else BadText))
            Spacer(Modifier.width(10.dp))
            Text(tl(if (active) "LSPosed modülü aktif" else "LSPosed modülü aktif değil"), style = Ty.bodyLarge)
        }
        Hint("LSPosed → Modüller → Pulse. Kapsam: Sistem çerçevesi, Sistem UI, Ayarlar ve değiştirilecek uygulamalar. Değişiklikler ilgili uygulama yeniden başlayınca uygulanır.")
        ActRow {
            ActBtn("One UI yenile") { su(REFRESH_ONEUI) }
            ActBtn("SystemUI yenile") { su("pkill -f com.android.systemui") }
            ActBtn("Ayarları yeniden başlat") { su("am force-stop com.android.settings") }
            ActBtn("Hızlı yeniden başlat", danger = true) { ask("Hızlı yeniden başlat", "Açık uygulamalar kapanır, telefon yeniden başlar. Devam?") { su("setprop ctl.restart zygote") } }
            ActBtn("Tüm hook'ları kapat") { askOff = true }
        }
    }
    var found = 0
    var openApps by rememberSaveable { mutableStateOf("") }
    val sections = remember { HOOK_GROUPS.flatMap { (g, l) -> l.map { (if (g == "Uygulamalar") appOf(it.key) else g) to it } }.groupBy({ it.first }, { it.second }) }
    Label("Uygulamaya göre")
    sections.forEach { (app, items) ->
        val shown = items.filter { matches(it) || (q.isNotBlank() && app.contains(q, true)) }
        if (shown.isNotEmpty()) {
            found += shown.size
            val open = q.isNotBlank() || onlyOn || app in openApps.split('|')
            val onCount = remember(rev, UixSync.rev, openApps) { items.count { prefs.getBoolean(it.key, false) } }
            NCard {
                SettingRow(app, "$onCount / ${items.size}", "Apps", onClick = {
                    val l = openApps.split('|').filter { it.isNotEmpty() }
                    openApps = (if (app in l) l - app else l + app).joinToString("|")
                }) { AIcon(if (open) "ExpandLess" else "ExpandMore", null) }
                if (open) shown.forEach { h -> key(h.key, rev) { HookRow(h, prefs) { rev++ } } }
            }
            if (open && app == "Telefon") CallRecCard()
            Spacer(Modifier.height(8.dp))
        }
    }
    if (found == 0) Hint("Sonuç yok")
    if (askOff) Confirm("Tüm hook'ları kapat", "Bütün LSPosed anahtarları kapatılacak ve One UI yenilenecek. Devam?", onYes = {
        val e = prefs.edit()
        HOOK_GROUPS.forEach { g -> g.second.forEach { e.putBoolean(it.key, false) } }
        e.putBoolean("pm_custom", false).putBoolean("icon_order_on", false).putString("ungroup_pkgs", "").apply()
        rev++; su(REFRESH_ONEUI)
    }, onDismiss = { askOff = false })
}

// ───────────────────────── YEDEK / GERİ DÖNÜŞ ─────────────────────────

private const val SNAP = "/sdcard/A/snapshots"

/** A snapshot of settings system/secure/global and of A's own preference files (only those: the other files of Pulse can hold keys). */
fun snapshotCmd(name: String): String {
    val d = "$SNAP/$name"
    return "mkdir -p $d && for n in system secure global; do settings list \$n > $d/\$n.txt; done; " +
        "mkdir -p $d/a_prefs; cp /data/data/$PKG/shared_prefs/aone*.xml $d/a_prefs/ 2>/dev/null; echo ok"
}

/** Anlık görüntüye dön: değeri değişmiş anahtarları geri yazar. */
fun restoreCmd(name: String): String {
    val d = "$SNAP/$name"
    return """
        for n in system secure global; do
          [ -f $d/${'$'}n.txt ] || continue
          settings list ${'$'}n > /data/local/tmp/a_cur.txt
          while IFS= read -r line; do
            k=${'$'}{line%%=*}; v=${'$'}{line#*=}
            c=${'$'}(grep -m1 "^${'$'}k=" /data/local/tmp/a_cur.txt | cut -d= -f2-)
            [ "${'$'}c" = "${'$'}v" ] || settings put ${'$'}n "${'$'}k" "${'$'}v" >/dev/null 2>&1
          done < $d/${'$'}n.txt
        done
        rm -f /data/local/tmp/a_cur.txt; echo ok
    """.trimIndent()
}

@Composable
fun BackupScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<String>>(emptyList()) }
    var ask by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val ask2 = rememberAsk()
    val su = rememberSu()
    fun refresh() = scope.launch { list = Root.exec("ls -1 $SNAP 2>/dev/null").out.lines().filter { it.isNotBlank() }.sortedDescending() }
    LaunchedEffect(Unit) {
        // ilk açılışta temel yedek (hiçbir şey değişmeden önceki hal)
        if (!Rules.flag(ctx, "baseline_done")) { Root.exec("[ -d $SNAP/0-ilk-durum ] || { ${snapshotCmd("0-ilk-durum")}; }"); Rules.setFlag(ctx, "baseline_done", true) }
        refresh()
    }
    Sec("Yedek al") {
        Hint(tl("Tüm sistem ayarlarının (system / secure / global) ve A'nın kendi ayarlarının anlık görüntüsü. Bir şey bozulursa seçtiğin ana tek dokunuşla dönersin."))
        NButton(if (busy) "…" else tl("Şimdi yedek al"), Modifier.fillMaxWidth()) {
            busy = true
            scope.launch { Root.exec(snapshotCmd(SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date()))); busy = false; refresh() }
        }
        Spacer(Modifier.height(6.dp))
        NOutlined(tl("Good Lock yedeği → Samsung uygulamalarına geri yükle"), Modifier.fillMaxWidth()) {
            ask2("Samsung yedeği", "Samsung uygulamalarının şu anki ayarları yedektekilerle değiştirilir. Devam?") { su(SAMSUNG_RESTORE) }
        }
    }
    Sec("Geri dönüş noktaları") {
        if (list.isEmpty()) Hint(tl("Henüz yedek yok."))
        list.forEach { n ->
            SettingRow(if (n == "0-ilk-durum") tl("İlk durum (A kurulmadan önce)") else n, "$SNAP/$n", "Restore", onClick = { ask = n })
        }
    }
    ask?.let { n ->
        Confirm(tl("Geri dön"), tl("Sistem ayarları bu yedekteki hale döndürülecek. Devam?"), onYes = {
            scope.launch { busy = true; Root.exec(restoreCmd(n)); busy = false }
        }, onDismiss = { ask = null })
    }
}
